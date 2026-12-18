using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Application.Comments;

public sealed record CommentsPageDto(IReadOnlyList<CommentDto> Comments, int TotalCount)
{
    public IReadOnlyList<CommentDto> Comments { get; } = Comments;
    public int TotalCount { get; } = TotalCount;
}
