using System.Collections.Generic;
using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Review;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface IReviewApiClient
{
    /// <summary>Посылки пользователя по слайду вместе с комментариями ревью. Нужен вход.</summary>
    Task<IReadOnlyList<SubmissionReviewsDto>> GetSubmissionsAsync(
        string courseId, string slideId, string userId, CancellationToken ct = default);

    /// <summary>Ответ на замечание ревью от имени текущего пользователя. Нужен вход.</summary>
    Task ReplyAsync(int reviewId, string text, CancellationToken ct = default);
}
