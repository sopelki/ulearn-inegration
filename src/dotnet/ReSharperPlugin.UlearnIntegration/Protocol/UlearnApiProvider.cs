using JetBrains.Lifetimes;
using System.Net.Http;
using JetBrains.Application;
using Microsoft.Kiota.Abstractions;
using Microsoft.Kiota.Abstractions.Authentication;
using Microsoft.Kiota.Http.HttpClientLibrary;
using ReSharperPlugin.UlearnIntegration.Application.Auth;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using UlearnApi.Client;

namespace ReSharperPlugin.UlearnIntegration.Protocol;

[ShellComponent]
public class UlearnApiProvider
{
    private const string UserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    
    public ApiClient Client { get; }
    public IRequestAdapter RequestAdapter { get; }
    
    public UlearnApiProvider(Lifetime lifetime, ITokenStorage tokenStorage)
    {
        var authProvider = new BaseBearerTokenAuthenticationProvider(new StoredTokenProvider(tokenStorage));

        var httpClient = new HttpClient();
        lifetime.AddDispose(httpClient);
        httpClient.DefaultRequestHeaders.UserAgent.ParseAdd(UserAgent);

        RequestAdapter = new HttpClientRequestAdapter(authProvider, httpClient: httpClient);
        Client = new ApiClient(RequestAdapter);
    }
}