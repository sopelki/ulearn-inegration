namespace ReSharperPlugin.UlearnIntegration.Application.Review;

public sealed record ReviewAuthorDto(string FirstName, string LastName, string VisibleName, string AvatarUrl)
{
    public string FirstName { get; } = FirstName;
    public string LastName { get; } = LastName;
    public string VisibleName { get; } = VisibleName;
    public string AvatarUrl { get; } = AvatarUrl;
}
