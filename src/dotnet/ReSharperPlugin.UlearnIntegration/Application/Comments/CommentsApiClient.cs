using System;
using System.Linq;
using System.Net.Http;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Comments;

public class CommentsApiClient(ApiClient apiClient) : ICommentsApiClient
{
    public async Task<CommentsPageDto> GetCommentsAsync(
        string courseId, string slideId, int offset, int count, CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new InvalidOperationException($"Идентификатор слайда '{slideId}' в файле .ulearn не является GUID.");

        try
        {
            // GET /comments?courseId=..&slideId=..&offset=..&count=..
            var response = await RetryPolicy.ExecuteAsync(() =>
                apiClient.Comments.GetAsync(config =>
                {
                    config.QueryParameters.CourseId = courseId;
                    config.QueryParameters.SlideId = slideGuid;
                    config.QueryParameters.Offset = offset;
                    config.QueryParameters.Count = count;
                }, ct));

            if (response == null)
                throw new InvalidOperationException("Сервер Ulearn не вернул комментарии.");

            var comments = (response.TopLevelComments ?? []).Select(ToDto).ToList();
            return new CommentsPageDto(comments, response.Pagination?.TotalCount ?? comments.Count);
        }
        catch (ApiException ex)
        {
            throw new InvalidOperationException($"Сервер Ulearn вернул ошибку {ex.ResponseStatusCode}.", ex);
        }
        catch (HttpRequestException ex)
        {
            throw new InvalidOperationException("Не удалось связаться с сервером Ulearn.", ex);
        }
    }

    private static CommentDto ToDto(CommentResponse comment) =>
        new(comment.Id ?? 0,
            comment.Author?.VisibleName ?? "Пользователь",
            comment.RenderedText ?? "",
            comment.PublishTime,
            comment.LikesCount ?? 0,
            comment.IsPinnedToTop == true,
            (comment.Replies ?? []).Select(ToDto).ToList());
}
