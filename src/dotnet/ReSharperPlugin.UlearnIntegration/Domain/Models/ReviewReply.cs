using System;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class ReviewReply(int id, ReviewAuthor author, string text, string renderedText, DateTimeOffset? publishTime)
{
    // ReSharper disable once UnusedMember.Global
    public int Id { get; } = id;
    public ReviewAuthor Author { get; } = author;
    public string Text { get; } = text;
    public string RenderedText { get; } = renderedText;
    public DateTimeOffset? PublishTime { get; } = publishTime;
}
