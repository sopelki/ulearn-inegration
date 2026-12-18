namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public record SubmissionResult(
    string Message,
    int Score,
    bool WaitingForManualChecking,
    bool? IsRightAnswer,
    string Output,
    string CheckResult,
    int BotReviewsCount)
{
    public string Message { get; } = Message;
    public int Score { get; } = Score;
    public bool WaitingForManualChecking { get; } = WaitingForManualChecking;
    public bool? IsRightAnswer { get; } = IsRightAnswer;
    public string Output { get; } = Output;
    public string CheckResult { get; } = CheckResult;
    public int BotReviewsCount { get; } = BotReviewsCount;
}
