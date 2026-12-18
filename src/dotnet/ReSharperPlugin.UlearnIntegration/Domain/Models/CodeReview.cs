using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class CodeReview(
    int id,
    ReviewAuthor author,
    int startLine,
    int startPosition,
    int finishLine,
    int finishPosition,
    string codeFragment,
    string renderedComment,
    string text,
    DateTimeOffset? addingTime,
    IReadOnlyList<ReviewReply> replies)
{
    public int Id { get; } = id;
    public ReviewAuthor Author { get; } = author;
    public int StartLine { get; } = startLine;
    public int StartPosition { get; } = startPosition;
    public int FinishLine { get; } = finishLine;
    public int FinishPosition { get; } = finishPosition;
    public string CodeFragment { get; } = codeFragment;
    public string RenderedComment { get; } = renderedComment;
    public string Text { get; } = text;
    public DateTimeOffset? AddingTime { get; } = addingTime;
    public IReadOnlyList<ReviewReply> Replies { get; } = replies;
}
