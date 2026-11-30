namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

public record SubmissionDto(string Message, int Score, bool WaitingForManualChecking)
{
    public string Message { get; } = Message;
    public int Score { get; } = Score;
    public bool WaitingForManualChecking { get; } = WaitingForManualChecking;
}