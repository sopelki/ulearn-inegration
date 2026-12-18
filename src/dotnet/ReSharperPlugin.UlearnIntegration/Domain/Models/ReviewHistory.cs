using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class ReviewHistory(IReadOnlyList<SubmissionReviews> submissions, string solutionFilePath)
{
    public IReadOnlyList<SubmissionReviews> Submissions { get; } = submissions;
    public string SolutionFilePath { get; } = solutionFilePath;
}
