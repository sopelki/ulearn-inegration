using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class Practice(
    string id,
    string title,
    string courseId,
    string htmlContent,
    IReadOnlyList<string> hints,
    string solutionFileName,
    int? score,
    int maxScore)
{
    public string CourseId { get; } = courseId;
    public IReadOnlyList<string> Hints { get; } = hints;
    public string HtmlContent { get; } = htmlContent;
    public string Id { get; } = id;
    public string SolutionFileName { get; } = solutionFileName;
    public string Title { get; } = title;
    public int MaxScore { get; } = maxScore;
    public int? Score { get; } = score;
}