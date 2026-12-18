using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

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
