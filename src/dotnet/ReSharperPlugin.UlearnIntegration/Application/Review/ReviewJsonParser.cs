using System.Collections.Generic;
using System.Linq;
using System.Text.Json;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

/// <summary>
/// Разбирает замечания из сырого JSON Ulearn. Нужен потому, что в клиенте Kiota
/// поле automaticChecking.reviews сгенерировано пустым и замечания бота в нём теряются.
/// Используется и для списка версий (/submissions), и для ответа на отправку решения.
/// </summary>
public static class ReviewJsonParser
{
    private static readonly ReviewAuthorDto unknownAuthor = new("", "", "Пользователь", null);

    /// <summary>Замечания из блока automaticChecking или manualChecking. Пустой список, если блока нет.</summary>
    public static IEnumerable<ReviewDto> ParseReviews(JsonElement? checking)
    {
        if (checking is not { ValueKind: JsonValueKind.Object } obj
            || JsonParser.Find(obj, "reviews") is not { ValueKind: JsonValueKind.Array } reviews)
            return [];

        return reviews.EnumerateArray()
            .Where(r => r.ValueKind == JsonValueKind.Object)
            .Select(ParseReview);
    }

    public static ReviewDto ParseReview(JsonElement review)
    {
        var replies = JsonParser.Find(review, "comments") is { ValueKind: JsonValueKind.Array } comments
            ? comments.EnumerateArray().Where(c => c.ValueKind == JsonValueKind.Object).Select(ParseReply).ToList()
            : [];

        var text = JsonParser.GetString(review, "comment") ?? "";
        return new ReviewDto(
            JsonParser.GetInt(review, "id"),
            ParseAuthor(JsonParser.Find(review, "author")),
            JsonParser.GetInt(review, "startLine"),
            JsonParser.GetInt(review, "startPosition"),
            JsonParser.GetInt(review, "finishLine"),
            JsonParser.GetInt(review, "finishPosition"),
            JsonParser.GetString(review, "renderedComment") ?? text,
            text,
            ServerTime.Parse(JsonParser.GetString(review, "addingTime")),
            replies);
    }

    private static ReviewReplyDto ParseReply(JsonElement reply) =>
        new(JsonParser.GetInt(reply, "id"),
            ParseAuthor(JsonParser.Find(reply, "author")) ?? unknownAuthor,
            JsonParser.GetString(reply, "text") ?? "",
            JsonParser.GetString(reply, "renderedText") ?? "",
            ServerTime.Parse(JsonParser.GetString(reply, "publishTime")));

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
}
