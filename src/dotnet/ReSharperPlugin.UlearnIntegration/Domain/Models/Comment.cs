using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

// Комментарий под слайдом. У ответов список Replies пустой: на Ulearn всего два уровня.
public class Comment(
    int id,
    string authorName,
    string authorAvatarUrl,
    string html,
    DateTimeOffset? publishTime,
    int likesCount,
    bool isPinned,
    IReadOnlyList<Comment> replies)
{
    public int Id { get; } = id;
    public string AuthorName { get; } = authorName;
    public string AuthorAvatarUrl { get; } = authorAvatarUrl;   // null, если аватарки нет
    public string Html { get; } = html;
    public DateTimeOffset? PublishTime { get; } = publishTime;
    public int LikesCount { get; } = likesCount;
    public bool IsPinned { get; } = isPinned;
    public IReadOnlyList<Comment> Replies { get; } = replies;
}

// Порция комментариев верхнего уровня и их общее число под слайдом.
public class CommentsPage(IReadOnlyList<Comment> comments, int totalCount)
{
    public IReadOnlyList<Comment> Comments { get; } = comments;
    public int TotalCount { get; } = totalCount;
}
