using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Comments;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ICommentsApiClient
{
    Task<CommentsPageDto> GetCommentsAsync(
        string courseId, string slideId, int offset, int count, CancellationToken ct = default);

    Task ReplyAsync(string courseId, string slideId, int parentCommentId, string text, CancellationToken ct = default);

    Task AddAsync(string courseId, string slideId, string text, CancellationToken ct = default);
}
