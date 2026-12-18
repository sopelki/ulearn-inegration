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
            throw new UlearnException(
                UlearnErrorCode.InvalidContext,
                $"Идентификатор слайда '{slideId}' не является GUID.");

        
        var requestInfo = apiClient.Slides[courseId][slideGuid].Exercise.Submit
            .ToPostRequestInformation(new RunSolutionParameters { Solution = solution },
                requestConfiguration => { requestConfiguration.QueryParameters.Language = 1; });

        using var stream = await ApiErrors.TranslateAsync(() =>
            requestAdapter.SendPrimitiveAsync<Stream>(
                requestInfo,
                cancellationToken: ct));
        
        if (stream == null)
            throw new UlearnException(
                UlearnErrorCode.InvalidApiResponse,
                "Сервер Ulearn не вернул результат проверки.");

        try
        {
            using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);
            return Parse(doc.RootElement);
        }
        catch (JsonException ex)
        {
            throw new UlearnException(
                UlearnErrorCode.InvalidApiResponse,
                "Не удалось разобрать ответ Ulearn. Проверьте результат на сайте.",
                ex);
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
