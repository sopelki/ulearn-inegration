using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class CommentsPage(IReadOnlyList<Comment> comments, int totalCount)
{
    public IReadOnlyList<Comment> Comments { get; } = comments;
    public int TotalCount { get; } = totalCount;
}
