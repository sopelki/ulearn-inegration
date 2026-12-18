using System;
using System.IO;
using System.Net.Http;
using System.Text.Json;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Review;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;
using ReSharperPlugin.UlearnIntegration.Protocol;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

[ShellComponent]
public class SubmissionApiClient(UlearnApiProvider api) : ISubmissionApiClient
{
    private readonly ApiClient apiClient = api.Client;
    private readonly IRequestAdapter requestAdapter = api.RequestAdapter;

    public async Task<SubmissionDto> SubmitAsync(string courseId, string slideId, string solution,
        CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new UlearnException($"Идентификатор слайда '{slideId}' не является GUID.");

        try
        {
            // Ответ читаем как сырой JSON: в модели Kiota поле automaticChecking.reviews пустое,
            // и замечания бота, которые приходят сразу после отправки, иначе теряются
            var requestInfo = apiClient.Slides[courseId][slideGuid].Exercise.Submit
                .ToPostRequestInformation(new RunSolutionParameters { Solution = solution },
                    requestConfiguration => { requestConfiguration.QueryParameters.Language = 1; });

            using var stream = await requestAdapter.SendPrimitiveAsync<Stream>(requestInfo, cancellationToken: ct);
            if (stream == null)
                throw new UlearnException("Сервер Ulearn не вернул результат проверки.");

            using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);
            return Parse(doc.RootElement);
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
        catch (JsonException ex)
        {
            throw new UlearnException(
                "Не удалось разобрать ответ Ulearn. Проверьте результат на сайте.", ex);
        }
    }

    internal static SubmissionDto Parse(JsonElement response)
    {
        var submission = JsonParser.Find(response, "submission");
        var checking = submission is { } s ? JsonParser.Find(s, "automaticChecking") : null;

        return new SubmissionDto(
            JsonParser.GetString(response, "message") ?? "",
            JsonParser.GetInt(response, "score"),
            JsonParser.GetBool(response, "waitingForManualChecking"),
            checking is { } c ? JsonParser.GetString(c, "result") : null,
            checking is { } o ? JsonParser.GetString(o, "output") : null,
            submission is { } id ? JsonParser.GetLong(id, "id") : 0,
            [.. ReviewJsonParser.ParseReviews(checking)]);
    }
}
