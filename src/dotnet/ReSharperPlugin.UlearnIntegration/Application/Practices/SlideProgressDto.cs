namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

public sealed record SlideProgressDto(int Score, bool WaitingForManualChecking)
{
    public bool WaitingForManualChecking { get; } = WaitingForManualChecking;
    public int Score { get; } = Score;
}