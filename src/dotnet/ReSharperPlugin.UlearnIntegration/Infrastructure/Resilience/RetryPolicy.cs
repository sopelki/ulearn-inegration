using System;
using System.Net.Http;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;

public static class RetryPolicy
{
    private const int DefaultBaseDelaySeconds = 2;
    private const int DefaultMaxRetries = 3;
    private const int ExponentialStep = 2;

    public static async Task<T> ExecuteAsync<T>(
        Func<CancellationToken, Task<T>> action,
        CancellationToken ct,
        int maxRetries = DefaultMaxRetries,
        int baseDelaySeconds = DefaultBaseDelaySeconds)
    {
        if (maxRetries < 0)
            throw new ArgumentOutOfRangeException(nameof(maxRetries));

        if (baseDelaySeconds < 0)
            throw new ArgumentOutOfRangeException(nameof(baseDelaySeconds));
        
        var attempt = 0;
        while (true)
        {
            ct.ThrowIfCancellationRequested();
            
            try
            {
                return await action(ct);
            }
            catch (Exception ex) when (attempt < maxRetries && !ct.IsCancellationRequested && IsTransient(ex))
            {
                attempt++;
                var delay = TimeSpan.FromSeconds(Math.Pow(ExponentialStep, attempt - 1) * baseDelaySeconds);
                await Task.Delay(delay, ct);
            }
        }
    }
    
    private static bool IsTransient(Exception ex) => ex switch
    {
        ApiException api => api.ResponseStatusCode is >= 500 or 408 or 429 or 403 or 401,
        HttpRequestException => true,
        TaskCanceledException { InnerException: TimeoutException } => true,
        _ => false
    };

}