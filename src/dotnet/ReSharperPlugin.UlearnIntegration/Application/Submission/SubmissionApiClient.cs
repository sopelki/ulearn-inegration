using System;
using System.Net.Http;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Protocol;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

[ShellComponent]
public class SubmissionApiClient(UlearnApiProvider api) : ISubmissionApiClient
{
    private readonly ApiClient apiClient = api.Client;
    public async Task<SubmissionDto> SubmitAsync(string courseId, string slideId, string solution,
        CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new UlearnException($"Идентификатор слайда '{slideId}' не является GUID.");

        try
        {
            var response = await apiClient.Slides[courseId][slideGuid].Exercise.Submit
                .PostAsync(new RunSolutionParameters { Solution = solution },
                    requestConfiguration => { requestConfiguration.QueryParameters.Language = 1; },
                    ct);
            
            if (response == null)
                throw new UlearnException("Сервер Ulearn не вернул результат проверки.");
            
            var checking = response.Submission?.AutomaticChecking;
            return new SubmissionDto(response.Message ?? "", response.Score ?? 0,
                response.WaitingForManualChecking == true, checking?.Result, checking?.Output);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 401)
        {
            throw new UlearnException("Требуется вход в аккаунт Ulearn.", ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 400)
        {
            throw new UlearnException("Ulearn отклонил решение: неверные параметры запроса (400).", ex);
        }
        catch (ApiException ex)
        {
            throw new UlearnException($"Сервер Ulearn вернул ошибку {ex.ResponseStatusCode}.", ex);
        }
        catch (HttpRequestException ex)
        {
            throw new UlearnException("Не удалось связаться с сервером Ulearn. Решение не отправлено.", ex);
        }
        catch (TaskCanceledException ex) when (ex.InnerException is TimeoutException)
        {
            throw new UlearnException(
                "Сервер Ulearn не ответил вовремя. Проверьте на сайте, дошло ли решение.", ex);
        }
    }
}