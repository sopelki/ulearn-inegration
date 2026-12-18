using System.Collections.Concurrent;
using System.Collections.Generic;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

/// <summary>
/// Замечания бота Ulearn, пришедшие в ответе на отправку решения.
/// Список версий (/submissions) их может не содержать, поэтому храним их здесь по номеру версии,
/// пока открыт solution, и добавляем к ревью этой версии.
/// </summary>
[SolutionComponent(Instantiation.ContainerAsyncAnyThreadUnsafe)]
public class BotReviewStore
{
    private readonly ConcurrentDictionary<long, IReadOnlyList<ReviewDto>> reviewsBySubmission = new();

    public void Remember(long submissionId, IReadOnlyList<ReviewDto> reviews)
    {
        if (submissionId == 0 || reviews == null || reviews.Count == 0)
            return;
        reviewsBySubmission[submissionId] = reviews;
    }

    public IReadOnlyList<ReviewDto> Get(long submissionId) =>
        reviewsBySubmission.TryGetValue(submissionId, out var reviews) ? reviews : [];
}
