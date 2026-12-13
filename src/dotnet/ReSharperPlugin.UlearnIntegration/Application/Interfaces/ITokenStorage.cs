using System.Threading;
using System.Threading.Tasks;
// ReSharper disable UnusedParameter.Global

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ITokenStorage
{
    Task ClearTokenAsync(CancellationToken ct = default);
    Task<string> GetTokenAsync(CancellationToken ct = default);
    Task SaveTokenAsync(string token, CancellationToken ct = default);
}