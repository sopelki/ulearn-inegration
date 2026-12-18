namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class ReviewAuthor(string firstName, string lastName, string visibleName, string avatarUrl)
{
    public string FirstName { get; } = firstName;
    public string LastName { get; } = lastName;
    public string VisibleName { get; } = visibleName;
    public string AvatarUrl { get; } = avatarUrl;
}
