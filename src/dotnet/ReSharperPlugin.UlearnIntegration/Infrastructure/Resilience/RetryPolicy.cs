using System;
using System.Net.Http;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;

//TODO: что делать с 403 (её юлёрн выдаёт и при неправильном пароле и просто как кайф), + чуть уменьшила шаг
// стоит ли просто не повторять логин через retrypolicy, а просто писать проверьте логин/пароль и попробуйте ещё раз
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
            catch (Exception ex) when (attempt < maxRetries && !ct.IsCancellationRequested) // && IsTransient(ex))
            {
                attempt++;
                var delay = TimeSpan.FromSeconds(Math.Pow(ExponentialStep, attempt - 1) * baseDelaySeconds);
                await Task.Delay(delay, ct);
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