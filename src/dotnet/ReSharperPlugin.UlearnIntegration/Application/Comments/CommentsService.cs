using System;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Comments;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadUnsafe)]
public class CommentsService(IPracticeContextProvider contextProvider, ICommentsApiClient apiClient)
{
    /// <summary>
    /// Комментарии под практикой, выбранной в этом solution (файл .ulearn).
    /// null: практика не выбрана.
    /// </summary>
    public async Task<CommentsPage> GetCommentsAsync(int offset, int count, CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext();
        if (context == null) return null;

        var page = await apiClient.GetCommentsAsync(context.CourseId, context.SlideId, offset, count, ct);
        return new CommentsPage([.. page.Comments.Select(ToComment)], page.TotalCount);
    }

    /// <summary>
    /// Отвечает на комментарий под практикой из файла .ulearn. Пустой текст не отправляем.
    /// </summary>
    public Task ReplyAsync(int parentCommentId, string text, CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext()
                      ?? throw new InvalidOperationException("В этом solution нет файла .ulearn с выбранной практикой.");
        var trimmed = text?.Trim();
        if (string.IsNullOrEmpty(trimmed))
            throw new ArgumentException("Ответ пустой.");
        return apiClient.ReplyAsync(context.CourseId, context.SlideId, parentCommentId, trimmed, ct);
    }

    private static Comment ToComment(CommentDto dto) =>
        new(dto.Id, dto.AuthorName, dto.AuthorAvatarUrl, dto.Html, dto.PublishTime, dto.LikesCount, dto.IsPinned,
            [.. dto.Replies.Select(ToComment)]);
}
