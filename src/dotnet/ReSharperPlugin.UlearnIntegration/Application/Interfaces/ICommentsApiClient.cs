using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Comments;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ICommentsApiClient
{
    /// <summary>
    /// Страница комментариев под слайдом. offset и count считают только комментарии верхнего уровня,
    /// ответы приходят внутри них.
    /// </summary>
    Task<CommentsPageDto> GetCommentsAsync(
        string courseId, string slideId, int offset, int count, CancellationToken ct = default);

    /// <summary>Ответ на комментарий [parentCommentId] под слайдом от имени текущего пользователя. Нужен вход.</summary>
    Task ReplyAsync(string courseId, string slideId, int parentCommentId, string text, CancellationToken ct = default);
}
