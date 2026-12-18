using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text.Json;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using ReSharperPlugin.UlearnIntegration.Protocol;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

[ShellComponent]
public class ReviewApiClient(UlearnApiProvider api) : IReviewApiClient
{
    private readonly ApiClient apiClient = api.Client;
    private readonly IRequestAdapter requestAdapter = api.RequestAdapter;

    public async Task ReplyAsync(int reviewId, string text, CancellationToken ct = default)
    {
        await ApiErrors.TranslateAsync(() =>
            apiClient.Reviews[reviewId].Comments.PostAsync(
                new ReviewCreateCommentParameters { Text = text }, cancellationToken: ct));
    }

    public async Task<IReadOnlyList<SubmissionReviewsDto>> GetSubmissionsAsync(
        string courseId, string slideId, string userId, CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new UlearnException($"Идентификатор слайда '{slideId}' в файле .ulearn не является GUID.");

        using var stream = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(
                retryCt =>
                {
                    var requestInfo = apiClient.Submissions.ToGetRequestInformation(config =>
                    {
                        config.QueryParameters.UserId = userId;
                        config.QueryParameters.CourseId = courseId;
                        config.QueryParameters.SlideId = slideGuid;
                    });

                    return requestAdapter.SendPrimitiveAsync<Stream>(
                        requestInfo,
                        cancellationToken: retryCt);
                },
                ct: ct));

        if (stream == null)
            return [];

        using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);

        if (JsonParser.Find(doc.RootElement, "submissions") is not { ValueKind: JsonValueKind.Array } submissions)
            return [];

        return
        [
            .. submissions.EnumerateArray()
                .Where(s => s.ValueKind == JsonValueKind.Object)
                .Select(ParseSubmission)
        ];
    }

    private static SubmissionReviewsDto ParseSubmission(JsonElement submission)
    {
        var reviews = ReviewJsonParser.ParseReviews(JsonParser.Find(submission, "automaticChecking"))
            .Concat(ReviewJsonParser.ParseReviews(JsonParser.Find(submission, "manualChecking")))
            .GroupBy(r => r.Id)
            .Select(g => g.First())
            .ToList();

        return new SubmissionReviewsDto(
            JsonParser.GetLong(submission, "id"),
            ServerTime.Parse(JsonParser.GetString(submission, "timestamp")),
            JsonParser.GetString(submission, "code") ?? "",
            reviews);
    }
}
