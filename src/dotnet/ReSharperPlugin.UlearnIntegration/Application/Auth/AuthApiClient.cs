using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using ReSharperPlugin.UlearnIntegration.Protocol;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Auth;

[ShellComponent]
public class AuthApiClient(UlearnApiProvider api) : IAuthApiClient
{
    private readonly ApiClient apiClient = api.Client;
    public async Task<AccountDto> GetAccountInfoAsync(
        CancellationToken ct)
    {
        var account = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(
                retryCt => apiClient.Account.GetAsync(cancellationToken: retryCt),
                ct: ct));

        return account?.User == null
            ? throw new UlearnException(
                UlearnErrorCode.InvalidApiResponse,
                "Пришёл пустой ответ.")
            : new AccountDto(account.User.Id, account.User.Login, account.User.VisibleName, account.User.AvatarUrl);
    }

    public async Task<string> LoginAsync(string login, string password, CancellationToken ct)
    {
        var loginData = new LoginPasswordParameters { Login = login, Password = password };
        
        var response = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(
                retryCt => apiClient.Account.Login.PostAsync(
                    loginData,
                    cancellationToken: retryCt),
                ct: ct));

        return string.IsNullOrEmpty(response?.Token)
            ? throw new UlearnException(
                UlearnErrorCode.InvalidApiResponse,
                "Ответ не содержит токен.")
            : response.Token;
    }
}