using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class ReviewAuthor(string firstName, string lastName, string visibleName, string avatarUrl)
{
    public string FirstName { get; } = firstName;
    public string LastName { get; } = lastName;
    public string VisibleName { get; } = visibleName;
    public string AvatarUrl { get; } = avatarUrl;
}

// Ответ на комментарий ревью.
public class ReviewReply(int id, ReviewAuthor author, string text, string renderedText, DateTimeOffset? publishTime)
{
    public int Id { get; } = id;
    public ReviewAuthor Author { get; } = author;
    public string Text { get; } = text;
    public string RenderedText { get; } = renderedText;
    public DateTimeOffset? PublishTime { get; } = publishTime;
}

// Комментарий ревью к участку кода посылки. Author == null: замечание автоматической проверки.
// Строки и позиции как на сервере (считаются с нуля).
public class CodeReview(
    int id,
    ReviewAuthor author,
    int startLine,
    int startPosition,
    int finishLine,
    int finishPosition,
    string codeFragment,
    string renderedComment,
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
    public DateTimeOffset? AddingTime { get; } = addingTime;
    public IReadOnlyList<ReviewReply> Replies { get; } = replies;
}

// Одна посылка (версия решения) с её кодом и ревью. Reviews пустой: ревью к этой версии нет.
public class SubmissionReviews(long id, DateTimeOffset? submissionTime, string code, IReadOnlyList<CodeReview> reviews)
{
    public long Id { get; } = id;
    public DateTimeOffset? SubmissionTime { get; } = submissionTime;
    public string Code { get; } = code;
    public IReadOnlyList<CodeReview> Reviews { get; } = reviews;
}
