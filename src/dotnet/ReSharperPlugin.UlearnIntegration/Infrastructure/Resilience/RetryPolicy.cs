using System;
using System.Threading;
using System.Threading.Tasks;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;

public static class RetryPolicy
{
    private const int DefaultBaseDelaySeconds = 1;
    private const int DefaultMaxRetries = 3;
    private const int ExponentialStep = 2;

    public static async Task<T> ExecuteAsync<T>(
        Func<Task<T>> action,
        CancellationToken ct,
        int maxRetries = DefaultMaxRetries,
        int baseDelaySeconds = DefaultBaseDelaySeconds)
    {
        var attempt = 0;
        while (true)
        {
            try
            {
                return await action();
            }
            catch (Exception) when (attempt < maxRetries && !ct.IsCancellationRequested)
            {
                attempt++;
                var delay = TimeSpan.FromSeconds(Math.Pow(ExponentialStep, attempt - 1) * baseDelaySeconds);
                await Task.Delay(delay, ct);
            }
        }
    }

}