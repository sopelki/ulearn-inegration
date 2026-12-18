using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

public sealed record ReviewDto(
    int Id,
    ReviewAuthorDto Author,
    int StartLine,
    int StartPosition,
    int FinishLine,
    int FinishPosition,
    string RenderedComment,
    string Text,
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
    public string Text { get; } = Text;
    public DateTimeOffset? AddingTime { get; } = AddingTime;
    public IReadOnlyList<ReviewReplyDto> Comments { get; } = Comments;
}
