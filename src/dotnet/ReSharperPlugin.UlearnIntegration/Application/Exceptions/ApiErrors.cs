using System;
using System.Net.Http;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public static class ApiErrors
{
    public static async Task<T> TranslateAsync<T>(Func<Task<T>> action)
    {
        try
        {
            return await action();
        }
        catch (ApiException ex) when (ex.ResponseStatusCode is 401 or 403)
        {
            throw new UlearnUnauthorizedException(
                "Ulearn отказал в доступе. Войдите в аккаунт заново и попробуйте ещё раз.", ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 400)
        {
            throw new UlearnException("Ulearn отклонил запрос: неверные параметры (400).", ex);
        }
        catch (ApiException ex)
        {
            throw new UlearnException($"Сервер Ulearn вернул ошибку {ex.ResponseStatusCode}.", ex);
        }
        catch (HttpRequestException ex)
        {
            throw new UlearnException("Не удалось связаться с сервером Ulearn.", ex);
        }
        catch (TaskCanceledException ex) when (ex.InnerException is TimeoutException)
        {
            throw new UlearnException("Сервер Ulearn не ответил вовремя.", ex);
        }
    }
}