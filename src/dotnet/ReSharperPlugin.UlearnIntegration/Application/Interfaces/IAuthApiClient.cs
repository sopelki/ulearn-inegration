using System.Threading;
using System.Threading.Tasks;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface IAuthApiClient
{
    Task<AccountDto> GetAccountInfoAsync(CancellationToken ct);
    Task<string> LoginAsync(string login, string password, CancellationToken ct);
}