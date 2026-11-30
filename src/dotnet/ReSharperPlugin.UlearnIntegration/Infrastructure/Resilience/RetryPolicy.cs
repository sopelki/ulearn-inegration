using System;
using System.Net.Http;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;


//TODO: норм ли что тут kiota и http и что делать с 403
public static class RetryPolicy
{
    private const int DefaultMaxRetries = 3;
    private const int DefaultBaseDelaySeconds = 2;
    private const int ExponentialStep = 3;
    
    public static async Task<T> ExecuteAsync<T>(
        Func<Task<T>> action, 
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
            catch (Exception ex) when (attempt < maxRetries) // && IsTransient(ex))
            {
                attempt++;
                var delay = TimeSpan.FromSeconds(Math.Pow(ExponentialStep, attempt - 1) * baseDelaySeconds);
                await Task.Delay(delay);
            }
        }
    }

    private static bool IsTransient(Exception ex) => ex switch
    {
        ApiException api => api.ResponseStatusCode is >= 500 or 408 or 429 or 403,
        HttpRequestException => true,
        TaskCanceledException { InnerException: TimeoutException } => true,
        _ => false
    };
}