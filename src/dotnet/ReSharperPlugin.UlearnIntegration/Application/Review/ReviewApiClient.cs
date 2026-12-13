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
        // POST /reviews/{reviewId}/comments { "text": ".." }
        // Без RetryPolicy: при повторе после обрыва связи ответ мог бы опубликоваться дважды
        await ApiErrors.TranslateAsync(() =>
            apiClient.Reviews[reviewId].Comments.PostAsync(
                new ReviewCreateCommentParameters { Text = text }, cancellationToken: ct));
    }

    public async Task<IReadOnlyList<SubmissionReviewsDto>> GetSubmissionsAsync(
        string courseId, string slideId, string userId, CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new UlearnException($"Идентификатор слайда '{slideId}' в файле .ulearn не является GUID.");

        // GET /submissions?userId=..&courseId=..&slideId=..
        // В swagger модели SubmissionInfo и ReviewInfo пустые, поэтому Kiota только собирает запрос,
        // а JSON читаем сами (как в UserProgressApiClient).
        using var stream = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(() =>
            {
                var requestInfo = apiClient.Submissions.ToGetRequestInformation(config =>
                {
                    config.QueryParameters.UserId = userId;
                    config.QueryParameters.CourseId = courseId;
                    config.QueryParameters.SlideId = slideGuid;
                });
                return requestAdapter.SendPrimitiveAsync<Stream>(requestInfo, cancellationToken: ct);
            }, ct: ct));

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
        // Замечания встречаются в automaticChecking.reviews (там и бот, и преподаватель),
        // на всякий случай смотрим и manualChecking.reviews. Повторы убираем по id.
        var reviews = ParseReviews(JsonParser.Find(submission, "automaticChecking"))
            .Concat(ParseReviews(JsonParser.Find(submission, "manualChecking")))
            .GroupBy(r => r.Id)
            .Select(g => g.First())
            .ToList();

        return new SubmissionReviewsDto(
            GetLong(submission, "id"),
            ServerTime.Parse(JsonParser.GetString(submission, "timestamp")),
            JsonParser.GetString(submission, "code") ?? "",
            reviews);
    }

    private static IEnumerable<ReviewDto> ParseReviews(JsonElement? checking)
    {
        if (checking is not { ValueKind: JsonValueKind.Object } obj
            || JsonParser.Find(obj, "reviews") is not { ValueKind: JsonValueKind.Array } reviews)
            return [];

        return reviews.EnumerateArray()
            .Where(r => r.ValueKind == JsonValueKind.Object)
            .Select(ParseReview);
    }

    private static ReviewDto ParseReview(JsonElement review)
    {
        var replies = JsonParser.Find(review, "comments") is { ValueKind: JsonValueKind.Array } comments
            ? comments.EnumerateArray().Where(c => c.ValueKind == JsonValueKind.Object).Select(ParseReply).ToList()
            : [];

        return new ReviewDto(
            JsonParser.GetInt(review, "id"),
            ParseAuthor(JsonParser.Find(review, "author")),
            JsonParser.GetInt(review, "startLine"),
            JsonParser.GetInt(review, "startPosition"),
            JsonParser.GetInt(review, "finishLine"),
            JsonParser.GetInt(review, "finishPosition"),
            JsonParser.GetString(review, "renderedComment") ?? JsonParser.GetString(review, "comment") ?? "",
            ServerTime.Parse(JsonParser.GetString(review, "addingTime")),
            replies);
    }

    private static ReviewReplyDto ParseReply(JsonElement reply) =>
        new(JsonParser.GetInt(reply, "id"),
            ParseAuthor(JsonParser.Find(reply, "author")) ?? unknownAuthor,
            JsonParser.GetString(reply, "text") ?? "",
            JsonParser.GetString(reply, "renderedText") ?? "",
            ServerTime.Parse(JsonParser.GetString(reply, "publishTime")));

    // null: автора нет (замечание автоматической проверки)
    private static ReviewAuthorDto ParseAuthor(JsonElement? author)
    {
        if (author is not { ValueKind: JsonValueKind.Object } obj)
            return null;

        return new ReviewAuthorDto(
            JsonParser.GetString(obj, "firstName") ?? "",
            JsonParser.GetString(obj, "lastName") ?? "",
            JsonParser.GetString(obj, "visibleName") ?? "Пользователь",
            JsonParser.GetString(obj, "avatarUrl"));
    }

    private static readonly ReviewAuthorDto unknownAuthor = new("", "", "Пользователь", null);

    private static long GetLong(JsonElement obj, string name) =>
        JsonParser.Find(obj, name) is { ValueKind: JsonValueKind.Number } number && number.TryGetInt64(out var value)
            ? value
            : 0;
}
