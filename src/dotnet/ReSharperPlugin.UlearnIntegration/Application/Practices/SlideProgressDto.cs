namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

public sealed record SlideProgressDto(int Score, bool WaitingForManualChecking)
{
    // ReSharper disable once UnusedMember.Global
    public bool WaitingForManualChecking { get; } = WaitingForManualChecking;
    public int Score { get; } = Score;
}