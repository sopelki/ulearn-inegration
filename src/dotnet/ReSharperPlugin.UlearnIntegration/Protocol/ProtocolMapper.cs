using System.Linq;
using JetBrains.Rider.Model;
using ReSharperPlugin.UlearnIntegration.Domain.Models;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

namespace ReSharperPlugin.UlearnIntegration.Protocol;

internal static class ProtocolMapper
{
    public static UserInfo ToUserInfo(this UserProfile profile) =>
        new(profile.Id, profile.Name, profile.AvatarUrl);
    
    public static PracticeInfo ToPracticeInfo(this Practice practice) =>
        new(practice.Id,
            practice.Title,
            practice.CourseId,
            practice.HtmlContent,
            [.. practice.Hints],
            practice.SolutionFileName,
            maxScore: practice.MaxScore,
            score: practice.Score);
    
    public static SubmissionInfo ToSubmissionInfo(this SubmissionResult result) =>
        new(result.Message, result.Score, result.WaitingForManualChecking, result.IsRightAnswer, result.Output, result.CheckResult);
    
    public static SlideCommentInfo ToCommentInfo(this Comment comment) =>
        new(comment.Id,
            comment.AuthorName,
            comment.AuthorAvatarUrl,
            comment.Html,
            ServerTime.Format(comment.PublishTime),
            comment.LikesCount,
            comment.IsPinned,
            [.. comment.Replies.Select(ToReplyInfo)]);

    private static SlideCommentReplyInfo ToReplyInfo(Comment reply) =>
        new(reply.Id, reply.AuthorName, reply.AuthorAvatarUrl, reply.Html, ServerTime.Format(reply.PublishTime), reply.LikesCount);
    
    // ReSharper disable once UnusedMember.Global
    public static ReviewsResponse ToReviewsResponse(this ReviewHistory history) =>
        new(true, "", [.. history.Submissions.Select(ToSubmissionVersion)], history.SolutionFilePath);

    private static SubmissionVersion ToSubmissionVersion(SubmissionReviews submission) =>
        new(submission.Id,
            FormatVersionTitle(submission),
            submission.Code,
            [.. submission.Reviews.Select(ToReviewComment)]);

    // Как в списке версий на сайте: "30 сентября 2025 в 09:45", плюс число замечаний, если они есть.
    private static string FormatVersionTitle(SubmissionReviews submission)
    {
        var time = submission.SubmissionTime is { } submissionTime
            ? ServerTime.FormatLong(submissionTime)
            : $"Версия {submission.Id}";
        var count = submission.Reviews.Count;
        return count == 0 ? time : $"{time}, {count} {RemarksWord(count)}";
    }

    // 1 замечание, 2 замечания, 5 замечаний, 11 замечаний, 21 замечание
    private static string RemarksWord(int count)
    {
        var lastTwo = count % 100;
        var last = count % 10;
        if (lastTwo is >= 11 and <= 14) return "замечаний";
        return last switch
        {
            1 => "замечание",
            >= 2 and <= 4 => "замечания",
            _ => "замечаний"
        };
    }

    private static ReviewComment ToReviewComment(CodeReview review) =>
        new(review.Id,
            review.Author?.ToAuthorInfo(),
            review.StartLine,
            review.StartPosition,
            review.FinishLine,
            review.FinishPosition,
            review.CodeFragment,
            review.RenderedComment,
            ServerTime.Format(review.AddingTime),
            [.. review.Replies.Select(ToResponseComment)]);

    private static ResponseComment ToResponseComment(ReviewReply reply) =>
        new(reply.Text, reply.RenderedText, ServerTime.Format(reply.PublishTime), reply.Author.ToAuthorInfo());

    private static AuthorInfo ToAuthorInfo(this ReviewAuthor author) =>
        new(author.FirstName, author.LastName, author.VisibleName, author.AvatarUrl);
}