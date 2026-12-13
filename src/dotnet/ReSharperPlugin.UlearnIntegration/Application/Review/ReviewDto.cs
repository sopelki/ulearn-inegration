using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

public sealed record ReviewAuthorDto(string FirstName, string LastName, string VisibleName, string AvatarUrl)
{
    public string FirstName { get; } = FirstName;
    public string LastName { get; } = LastName;
    public string VisibleName { get; } = VisibleName;
    public string AvatarUrl { get; } = AvatarUrl;
}

// Ответ на комментарий ревью (поле comments у ревью).
public sealed record ReviewReplyDto(
    int Id,
    ReviewAuthorDto Author,
    string Text,
    string RenderedText,
    DateTimeOffset? PublishTime)
{
    public int Id { get; } = Id;
    public ReviewAuthorDto Author { get; } = Author;
    public string Text { get; } = Text;
    public string RenderedText { get; } = RenderedText;
    public DateTimeOffset? PublishTime { get; } = PublishTime;
}

// Комментарий ревью к участку кода. Author == null: замечание автоматической проверки.
public sealed record ReviewDto(
    int Id,
    ReviewAuthorDto Author,
    int StartLine,
    int StartPosition,
    int FinishLine,
    int FinishPosition,
    string RenderedComment,
    DateTimeOffset? AddingTime,
    IReadOnlyList<ReviewReplyDto> Comments)
{
    public int Id { get; } = Id;
    public ReviewAuthorDto Author { get; } = Author;
    public int StartLine { get; } = StartLine;
    public int StartPosition { get; } = StartPosition;
    public int FinishLine { get; } = FinishLine;
    public int FinishPosition { get; } = FinishPosition;
    public string RenderedComment { get; } = RenderedComment;
    public DateTimeOffset? AddingTime { get; } = AddingTime;
    public IReadOnlyList<ReviewReplyDto> Comments { get; } = Comments;
}

// Посылка решения вместе с комментариями ревью к ней.
public sealed record SubmissionReviewsDto(
    long Id,
    DateTimeOffset? Timestamp,
    string Code,
    IReadOnlyList<ReviewDto> Reviews)
{
    public long Id { get; } = Id;
    public DateTimeOffset? Timestamp { get; } = Timestamp;
    public string Code { get; } = Code;
    public IReadOnlyList<ReviewDto> Reviews { get; } = Reviews;
}
