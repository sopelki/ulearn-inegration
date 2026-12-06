namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

public record SubmissionDto(string Message, int Score, bool WaitingForManualChecking, string Result, string Output)
{
    public string Message { get; } = Message;
    public int Score { get; } = Score;
    public bool WaitingForManualChecking { get; } = WaitingForManualChecking;
    public string Result { get; } = Result;
    public string Output { get; } = Output;
}