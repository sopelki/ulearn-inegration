using System;
using System.Collections.Generic;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

public sealed record SubmissionReviewsDto(
    long Id,
    DateTimeOffset? Timestamp,
    string Code,
    IReadOnlyList<ReviewDto> Reviews)
{
    public long Id { get; } = Id;
    public DateTimeOffset? Timestamp { get; } = Timestamp;
    public string Code { get; } = Code;
    public IReadOnlyList<ReviewDto> Reviews { get; } = Reviews;
}
