using System;
using System.Globalization;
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
    
    private static string FormatTime(DateTimeOffset? time) =>
        time?.ToString("dd.MM.yyyy HH:mm", CultureInfo.InvariantCulture) ?? "";
}