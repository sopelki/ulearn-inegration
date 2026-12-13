namespace ReSharperPlugin.UlearnIntegration.Domain.Models;

public class UserProfile(string id, string login, string name, string avatarUrl)
{
    public string Id { get; } = id;
    // ReSharper disable once UnusedMember.Global
    public string Login { get; } = login;
    public string Name { get; } = name;
    public string AvatarUrl { get; } = avatarUrl;
}