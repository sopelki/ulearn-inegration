using System;
using System.Threading;
using System.Threading.Tasks;
using NSubstitute;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Auth;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Auth;

// Токен должен уходить только на серверы Ulearn, а не на любой адрес, к которому обратится клиент
[TestFixture]
public class StoredTokenProviderTests
{
    private ITokenStorage storage = null!;
    private StoredTokenProvider provider = null!;

    [SetUp]
    public void SetUp()
    {
        storage = Substitute.For<ITokenStorage>();
        storage.GetTokenAsync(Arg.Any<CancellationToken>()).Returns("token-1");
        provider = new StoredTokenProvider(storage);
    }

    [TestCase("https://api.ulearn.me/courses")]
    [TestCase("https://ulearn.me/account")]
    public async Task UlearnHost_ReturnsToken(string url)
    {
        var token = await provider.GetAuthorizationTokenAsync(new Uri(url));

        Assert.That(token, Is.EqualTo("token-1"));
    }

    [Test]
    public void OtherHost_Throws()
    {
        Assert.ThrowsAsync<ArgumentException>(() => provider.GetAuthorizationTokenAsync(new Uri("https://evil.example.com/")));
        storage.DidNotReceiveWithAnyArgs().GetTokenAsync(default);
    }
}
