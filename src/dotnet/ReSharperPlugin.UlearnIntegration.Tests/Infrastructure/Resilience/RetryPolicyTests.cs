using System;
using System.Net.Http;
using System.Threading;
using System.Threading.Tasks;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;

namespace ReSharperPlugin.UlearnIntegration.Tests.Infrastructure.Resilience;

[TestFixture]
public class RetryPolicyTests
{
    [Test]
    public async Task Success_FirstTime_CallsActionOnce()
    {
        var calls = 0;

        var result = await RetryPolicy.ExecuteAsync(
            _ =>
            {
                calls++;
                return Task.FromResult(42);
            },
            CancellationToken.None,
            baseDelaySeconds: 0);

        Assert.That(result, Is.EqualTo(42));
        Assert.That(calls, Is.EqualTo(1));
    }

    [Test]
    public async Task Failure_ThenSuccess_Retries()
    {
        var calls = 0;

        var result = await RetryPolicy.ExecuteAsync(
            _ =>
            {
                calls++;

                if (calls < 3)
                    throw new HttpRequestException("временная ошибка");

                return Task.FromResult("ok");
            },
            CancellationToken.None,
            maxRetries: 3,
            baseDelaySeconds: 0);


        Assert.That(result, Is.EqualTo("ok"));
        Assert.That(calls, Is.EqualTo(3));
    }

    [Test]
    public void AlwaysFails_ThrowsAfterMaxRetries()
    {
        var calls = 0;

        Assert.ThrowsAsync<HttpRequestException>(() =>
            RetryPolicy.ExecuteAsync<int>(
                _ =>
                {
                    calls++;
                    throw new HttpRequestException("временная ошибка");
                },
                CancellationToken.None,
                maxRetries: 2,
                baseDelaySeconds: 0));

        Assert.That(calls, Is.EqualTo(3));
    }

    [Test]
    public void CancelledToken_DoesNotRetry()
    {
        using var cts = new CancellationTokenSource();
        cts.Cancel();
        var calls = 0;

        Assert.ThrowsAsync<OperationCanceledException>(() =>
            RetryPolicy.ExecuteAsync<int>(
                _ =>
                {
                    calls++;
                    return Task.FromResult(42);
                },
                cts.Token,
                maxRetries: 3,
                baseDelaySeconds: 0));

        Assert.That(calls, Is.EqualTo(0));
    }
}
