namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class PracticeContext(string courseId, string slideId)
{
    public string CourseId { get; } = courseId;
    public string SlideId { get; } =  slideId;
}