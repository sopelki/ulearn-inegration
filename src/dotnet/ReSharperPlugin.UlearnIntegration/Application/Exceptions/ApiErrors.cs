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
                "Ulearn отказал в доступе.",
                ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 400)
        {
            throw new UlearnException(
                UlearnErrorCode.InvalidRequest,
                "Ulearn отклонил запрос: неверные параметры (400).",
                ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode >= 500)
        {
            throw new UlearnException(
                UlearnErrorCode.ServerError,
                $"Ulearn вернул ошибку сервера {ex.ResponseStatusCode}.",
                ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 408)
        {
            throw new UlearnException(
                UlearnErrorCode.Timeout,
                "Сервер Ulearn не ответил вовремя. Попробуйте ещё раз.",
                ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 429)
        {
            throw new UlearnException(
                UlearnErrorCode.RateLimited,
                "Ulearn получил слишком много запросов. Подождите немного и попробуйте ещё раз.",
                ex);
        }
        catch (ApiException ex)
        {
            throw new UlearnException(
                UlearnErrorCode.Unknown,
                $"Сервер Ulearn вернул ошибку {ex.ResponseStatusCode}.",
                ex);
        }
        catch (HttpRequestException ex)
        {
            throw new UlearnException(
                UlearnErrorCode.NetworkUnavailable,
                "Не удалось связаться с сервером Ulearn.",
                ex);
        }
        catch (TaskCanceledException ex) when (ex.InnerException is TimeoutException)
        {
            throw new UlearnException(
                UlearnErrorCode.Timeout,
                "Сервер Ulearn не ответил вовремя.",
                ex);
        }
    }
}