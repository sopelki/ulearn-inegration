using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

[ShellComponent]
public class AuthService(IAuthApiClient authApiClient, ITokenStorage tokenStorage)
{
    public async Task<UserProfile> LoginAsync(string login, string password, CancellationToken ct)
    {
        string token;

        try
        {
            token = await authApiClient.LoginAsync(login, password, ct);
        }
        catch (UlearnUnauthorizedException ex)
        {
            throw new UlearnException(
                UlearnErrorCode.InvalidCredentials,
                "В запросе на логин было отказано.",
                ex);
        }
        
        await tokenStorage.SaveTokenAsync(token, ct);

        try
        {
            return await LoadProfileAsync(ct);
        }
        catch
        {
            await tokenStorage.ClearTokenAsync(CancellationToken.None);
            throw;
        }
    }
    
    public Task LogoutAsync(CancellationToken ct) => tokenStorage.ClearTokenAsync(ct);
    
    public async Task<UserProfile> TryRestoreAsync(CancellationToken ct)
    {
        var token = await tokenStorage.GetTokenAsync(ct);
        if (string.IsNullOrEmpty(token))
            return null;

        try
        {
            return await LoadProfileAsync(ct);
        }
        catch (UlearnUnauthorizedException)
        {
            await tokenStorage.ClearTokenAsync(ct);
            return null;
        }
        catch (UlearnException)
        {
            return null;
        }
    }

    private async Task<UserProfile> LoadProfileAsync(CancellationToken ct)
    {
        var account = await authApiClient.GetAccountInfoAsync(ct);
        return new UserProfile(account.Id, account.Login, account.Name, account.AvatarUrl);
    }
}