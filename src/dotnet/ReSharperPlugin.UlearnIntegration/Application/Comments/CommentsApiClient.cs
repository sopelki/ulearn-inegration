using System;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using ReSharperPlugin.UlearnIntegration.Protocol;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Comments;

[ShellComponent]
public class CommentsApiClient(UlearnApiProvider api) : ICommentsApiClient
{
    private readonly ApiClient apiClient = api.Client;
    public async Task<CommentsPageDto> GetCommentsAsync(
        string courseId, string slideId, int offset, int count, CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new UlearnException($"Идентификатор слайда '{slideId}' в файле .ulearn не является GUID.");
        
        // GET /comments?courseId=..&slideId=..&offset=..&count=..
        var response = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(() =>
                apiClient.Comments.GetAsync(config =>
                {
                    config.QueryParameters.CourseId = courseId;
                    config.QueryParameters.SlideId = slideGuid;
                    config.QueryParameters.Offset = offset;
                    config.QueryParameters.Count = count;
                }, ct), ct: ct));

        if (response == null)
            throw new UlearnException("Сервер Ulearn не вернул комментарии.");

        var comments = (response.TopLevelComments ?? []).Select(ToDto).ToList();
        return new CommentsPageDto(comments, response.Pagination?.TotalCount ?? comments.Count);
        
    }

    public async Task ReplyAsync(
        string courseId, string slideId, int parentCommentId, string text, CancellationToken ct = default)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
            throw new UlearnException($"Идентификатор слайда '{slideId}' в файле .ulearn не является GUID.");

        // POST /comments?courseId=.. { slideId, parentCommentId, text, forInstructors: false }
        // Без RetryPolicy: при повторе после обрыва связи ответ мог бы опубликоваться дважды
        await ApiErrors.TranslateAsync(() =>
            apiClient.Comments.PostAsync(
                new CreateCommentParameters
                {
                    SlideId = slideGuid,
                    ParentCommentId = parentCommentId,
                    Text = text,
                    ForInstructors = false,
                },
                config => config.QueryParameters.CourseId = courseId,
                ct));
    }

    private static CommentDto ToDto(CommentResponse comment) =>
        new(comment.Id ?? 0,
            comment.Author?.VisibleName ?? "Пользователь",
            comment.Author?.AvatarUrl,
            comment.RenderedText ?? "",
            ServerTime.FromKiota(comment.PublishTime),   // Kiota считает время без пояса местным, а оно московское
            comment.LikesCount ?? 0,
            comment.IsPinnedToTop == true,
            [.. (comment.Replies ?? []).Select(ToDto)]);
}
