using System.Collections.Generic;
using ReSharperPlugin.UlearnIntegration.Application.Review;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

public record SubmissionDto(
    string Message,
    int Score,
    bool WaitingForManualChecking,
    string Result,
    string Output,
    long SubmissionId,
    IReadOnlyList<ReviewDto> BotReviews)
{
    public string Message { get; } = Message;
    public int Score { get; } = Score;
    public bool WaitingForManualChecking { get; } = WaitingForManualChecking;
    public string Result { get; } = Result;
    public string Output { get; } = Output;
    public long SubmissionId { get; } = SubmissionId;
    public IReadOnlyList<ReviewDto> BotReviews { get; } = BotReviews;
}
