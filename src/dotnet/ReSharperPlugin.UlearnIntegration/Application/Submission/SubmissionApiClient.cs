using System;
using System.Net.Http;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

public class SubmissionApiClient(ApiClient apiClient) : ISubmissionApiClient
{
    public async Task<SubmissionDto> SubmitAsync(string courseId, string slideId, string solution,
        CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new InvalidOperationException("wrong slideId");

        try
        {
            var response = await apiClient.Slides[courseId][slideGuid].Exercise.Submit
                .PostAsync(new RunSolutionParameters { Solution = solution },
                    requestConfiguration => { requestConfiguration.QueryParameters.Language = 1; },
                    ct);
            
            if (response == null)
                throw new InvalidOperationException("Сервер Ulearn не вернул результат проверки.");
            
            var checking = response.Submission?.AutomaticChecking;

            var score = response.Score;
            return new SubmissionDto(response.Message ?? "", score ?? 0,
                response.WaitingForManualChecking == true, checking?.Result, checking?.Output);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 401)
        {
            throw new InvalidOperationException("Требуется вход в аккаунт Ulearn.", ex);
        }
        catch (ApiException ex) when (ex.ResponseStatusCode == 400)
        {
            throw new InvalidOperationException("Ulearn отклонил решение: неверные параметры запроса (400).", ex);
        }
        catch (ApiException ex)
        {
            throw new InvalidOperationException($"Сервер Ulearn вернул ошибку {ex.ResponseStatusCode}.", ex);
        }
        catch (HttpRequestException ex)
        {
            throw new InvalidOperationException("Не удалось связаться с сервером Ulearn. Решение не отправлено.", ex);
        }
        catch (TaskCanceledException ex) when (ex.InnerException is TimeoutException)
        {
            throw new InvalidOperationException(
                "Сервер Ulearn не ответил вовремя. Проверьте на сайте, дошло ли решение.", ex);
        }
    }
}