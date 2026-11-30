using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class Practice(string id, string title, string courseId, string htmlContent, IReadOnlyList<string> hints, string solutionFileName)
{
    public string Id { get; } = id;
    public string Title { get; } = title;
    public string CourseId { get; } = courseId;
    public string HtmlContent { get; } = htmlContent;
    public IReadOnlyList<string> Hints { get; } = hints;
    public string SolutionFileName { get; } = solutionFileName;
}