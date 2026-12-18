using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class SubmissionReviews(long id, DateTimeOffset? submissionTime, string code, IReadOnlyList<CodeReview> reviews)
{
    public long Id { get; } = id;
    public DateTimeOffset? SubmissionTime { get; } = submissionTime;
    public string Code { get; } = code;
    public IReadOnlyList<CodeReview> Reviews { get; } = reviews;
}
