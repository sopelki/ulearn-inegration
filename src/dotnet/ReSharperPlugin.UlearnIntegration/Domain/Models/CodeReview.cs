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

public class ReviewReply(int id, ReviewAuthor author, string text, string renderedText, DateTimeOffset? publishTime)
{
    // ReSharper disable once UnusedMember.Global
    public int Id { get; } = id;
    public ReviewAuthor Author { get; } = author;
    public string Text { get; } = text;
    public string RenderedText { get; } = renderedText;
    public DateTimeOffset? PublishTime { get; } = publishTime;
}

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

public class ReviewHistory(IReadOnlyList<SubmissionReviews> submissions, string solutionFilePath)
{
    public IReadOnlyList<SubmissionReviews> Submissions { get; } = submissions;
    public string SolutionFilePath { get; } = solutionFilePath;
}

public class SubmissionReviews(long id, DateTimeOffset? submissionTime, string code, IReadOnlyList<CodeReview> reviews)
{
    public long Id { get; } = id;
    public DateTimeOffset? SubmissionTime { get; } = submissionTime;
    public string Code { get; } = code;
    public IReadOnlyList<CodeReview> Reviews { get; } = reviews;
}
