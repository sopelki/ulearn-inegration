using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Auth;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface IAuthApiClient
{
    Task<AccountDto> GetAccountInfoAsync(CancellationToken ct);
    Task<string> LoginAsync(string login, string password, CancellationToken ct);
}