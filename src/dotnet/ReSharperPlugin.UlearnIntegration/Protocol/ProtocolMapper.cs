using System;
using System.Linq;
using JetBrains.Rider.Model;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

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
        new(result.Message, result.Score, result.WaitingForManualChecking, result.IsRightAnswer, result.Output);
    
    public static SlideCommentInfo ToCommentInfo(this Comment comment) =>
        new(comment.Id,
            comment.AuthorName,
            comment.Html,
            FormatTime(comment.PublishTime),
            comment.LikesCount,
            comment.IsPinned,
            [.. comment.Replies.Select(ToReplyInfo)]);

    private static SlideCommentReplyInfo ToReplyInfo(Comment reply) =>
        new(reply.Id, reply.AuthorName, reply.Html, FormatTime(reply.PublishTime), reply.LikesCount);
    
    public static ReviewsResponse ToReviewsResponse(this SubmissionReviews reviews) =>
        new(true, "", FormatTime(reviews.SubmissionTime), [.. reviews.Reviews.Select(ToReviewComment)]);

    private static ReviewComment ToReviewComment(CodeReview review) =>
        new(review.Author?.ToAuthorInfo(),
            review.StartLine,
            review.StartPosition,
            review.FinishLine,
            review.FinishPosition,
            review.CodeFragment,
            review.RenderedComment,
            FormatTime(review.AddingTime),
            [.. review.Replies.Select(ToResponseComment)]);

    private static ResponseComment ToResponseComment(ReviewReply reply) =>
        new(reply.Text, reply.RenderedText, FormatTime(reply.PublishTime), reply.Author.ToAuthorInfo());

    private static AuthorInfo ToAuthorInfo(this ReviewAuthor author) =>
        new(author.FirstName, author.LastName, author.VisibleName, author.AvatarUrl);

    private static string FormatTime(DateTimeOffset? time) =>
        time?.ToString("dd.MM.yyyy HH:mm") ?? "";
}