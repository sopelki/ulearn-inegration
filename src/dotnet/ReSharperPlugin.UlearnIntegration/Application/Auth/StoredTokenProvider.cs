using System;
using System.Collections.Generic;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions.Authentication;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;

namespace ReSharperPlugin.UlearnIntegration.Application.Auth;

public class StoredTokenProvider(ITokenStorage storage) : IAccessTokenProvider
{
    public AllowedHostsValidator AllowedHostsValidator { get; } =
        new(["ulearn.me", "api.ulearn.me"]);

    public Task<string> GetAuthorizationTokenAsync(Uri uri,
        Dictionary<string, object> additionalAuthenticationContext = null,
        CancellationToken cancellationToken = new()) =>
        !AllowedHostsValidator.IsUrlHostValid(uri)
            ? throw new ArgumentException($"The uri {uri} is not valid.")
            : storage.GetTokenAsync(cancellationToken);
}