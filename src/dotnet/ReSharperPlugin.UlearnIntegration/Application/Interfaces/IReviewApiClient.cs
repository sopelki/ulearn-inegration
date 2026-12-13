using System.Collections.Generic;
using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Review;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface IReviewApiClient
{
    Task<IReadOnlyList<SubmissionReviewsDto>> GetSubmissionsAsync(
        string courseId, string slideId, string userId, CancellationToken ct = default);

    Task ReplyAsync(int reviewId, string text, CancellationToken ct = default);
}
