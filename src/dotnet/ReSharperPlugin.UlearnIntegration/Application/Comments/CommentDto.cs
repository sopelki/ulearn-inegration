using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Application.Comments;

public sealed record CommentDto(
    int Id,
    string AuthorName,
    string AuthorAvatarUrl,
    string Html,
    DateTimeOffset? PublishTime,
    int LikesCount,
    bool IsPinned,
    IReadOnlyList<CommentDto> Replies)
{
    public int Id { get; } = Id;
    public string AuthorName { get; } = AuthorName;
    public string AuthorAvatarUrl { get; } = AuthorAvatarUrl;   // null, если аватарки нет
    public string Html { get; } = Html;
    public DateTimeOffset? PublishTime { get; } = PublishTime;
    public int LikesCount { get; } = LikesCount;
    public bool IsPinned { get; } = IsPinned;
    public IReadOnlyList<CommentDto> Replies { get; } = Replies;
}

public sealed record CommentsPageDto(IReadOnlyList<CommentDto> Comments, int TotalCount)
{
    public IReadOnlyList<CommentDto> Comments { get; } = Comments;
    public int TotalCount { get; } = TotalCount;
}
