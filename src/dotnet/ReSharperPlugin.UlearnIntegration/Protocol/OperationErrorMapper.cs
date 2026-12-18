using System;
using JetBrains.Rider.Model;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;

namespace ReSharperPlugin.UlearnIntegration.Protocol;

internal static class OperationErrorMapper
{
    public static OperationError ToOperationError(Exception exception)
    {
        if (exception is SolutionFileException solutionFile)
        {
            return new OperationError(
                solutionFile.Code,
                UserMessageFor(solutionFile.Code, solutionFile));
        }
        
        if (exception is UlearnUnauthorizedException unauthorized)
        {
            return new OperationError(
                UlearnErrorCode.Unauthorized,
                UserMessageFor(UlearnErrorCode.Unauthorized, unauthorized));
        }

        if (exception is UlearnException ulearn)
        {
            return new OperationError(
                ulearn.Code,
                UserMessageFor(ulearn.Code, ulearn));
        }

        return new OperationError(
            UlearnErrorCode.Unknown,
            "Произошла внутренняя ошибка. Подробности записаны в лог.");
    }

    private static string UserMessageFor(string code, Exception exception)
    {
        return code switch
        {
            UlearnErrorCode.Unauthorized =>
                "Не удалось выполнить запрос: войдите в аккаунт Ulearn заново.",

            UlearnErrorCode.InvalidCredentials =>
                "Не удалось войти. Проверьте логин и пароль.",

            UlearnErrorCode.NetworkUnavailable =>
                "Не удалось связаться с Ulearn. Проверьте подключение к интернету.",

            UlearnErrorCode.Timeout =>
                "Ulearn не ответил вовремя. Попробуйте ещё раз.",

            UlearnErrorCode.InvalidContext =>
                "Не удалось определить выбранную практику. Проверьте файл .ulearn.",

            UlearnErrorCode.InvalidApiResponse =>
                "Ulearn вернул неполный или некорректный ответ. Попробуйте позже.",

            UlearnErrorCode.ServerError =>
                "На сервере Ulearn произошла ошибка. Попробуйте позже.",
            
            UlearnErrorCode.RateLimited =>
                "Ulearn получил слишком много запросов. Подождите немного и попробуйте ещё раз.",
            
            UlearnErrorCode.SolutionFileReadFailed => 
                exception.Message,

            UlearnErrorCode.SolutionFileNotFound =>
                exception.Message,

            UlearnErrorCode.SolutionFileAmbiguous =>
                exception.Message,

            UlearnErrorCode.SolutionFileEmpty =>
                exception.Message,

            UlearnErrorCode.InvalidRequest =>
                exception.Message,

            _ =>
                "Не удалось выполнить операцию. Подробности записаны в лог."
        };
    }
}