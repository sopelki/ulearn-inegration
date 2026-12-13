using System;
using System.Net.Http;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Exceptions;

// ApiErrors переводит технические ошибки HTTP/Kiota в понятные пользователю UlearnException
[TestFixture]
public class ApiErrorsTests
{
    private static Task<int> Throw(Exception ex) => ApiErrors.TranslateAsync<int>(() => throw ex);

    [Test]
    public async Task Success_ReturnsResult()
    {
        var result = await ApiErrors.TranslateAsync(() => Task.FromResult("ok"));

        Assert.That(result, Is.EqualTo("ok"));
    }

    [TestCase(401)]
    [TestCase(403)]
    public void AccessDenied_BecomesUnauthorized(int status)
    {
        var ex = Assert.ThrowsAsync<UlearnUnauthorizedException>(() =>
            Throw(new ApiException("denied") { ResponseStatusCode = status }));

        Assert.That(ex!.InnerException, Is.InstanceOf<ApiException>());
    }

    [Test]
    public void BadRequest_BecomesUlearnException()
    {
        var ex = Assert.ThrowsAsync<UlearnException>(() =>
            Throw(new ApiException("bad") { ResponseStatusCode = 400 }));

        Assert.That(ex!.Message, Does.Contain("400"));
        Assert.That(ex, Is.Not.InstanceOf<UlearnUnauthorizedException>());
    }

    [Test]
    public void OtherStatus_MessageContainsCode()
    {
        var ex = Assert.ThrowsAsync<UlearnException>(() =>
            Throw(new ApiException("server") { ResponseStatusCode = 500 }));

        Assert.That(ex!.Message, Does.Contain("500"));
    }

    [Test]
    public void NetworkError_BecomesUlearnException()
    {
        var ex = Assert.ThrowsAsync<UlearnException>(() => Throw(new HttpRequestException("no network")));

        Assert.That(ex!.Message, Does.Contain("связаться"));
    }

    [Test]
    public void Timeout_BecomesUlearnException()
    {
        var ex = Assert.ThrowsAsync<UlearnException>(() =>
            Throw(new TaskCanceledException("timeout", new TimeoutException())));

        Assert.That(ex!.Message, Does.Contain("вовремя"));
    }

    [Test]
    public void UserCancellation_IsNotTranslated()
    {
        // Отмена пользователем (без TimeoutException внутри) должна дойти до вызывающего как отмена
        Assert.ThrowsAsync<TaskCanceledException>(() => Throw(new TaskCanceledException()));
    }

    [Test]
    public void OtherException_IsNotTranslated()
    {
        Assert.ThrowsAsync<InvalidOperationException>(() => Throw(new InvalidOperationException()));
    }
}
