using System;
using System.Threading;
using System.Threading.Tasks;
using NSubstitute;
using NSubstitute.ExceptionExtensions;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Auth;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Auth;

[TestFixture]
public class AuthServiceTests
{
    private IAuthApiClient api = null!;
    private ITokenStorage storage = null!;
    private AuthService service = null!;

    private static readonly AccountDto account = new("42", "student", "Иван Иванов", "https://ulearn.me/a.png");

    [SetUp]
    public void SetUp()
    {
        api = Substitute.For<IAuthApiClient>();
        storage = Substitute.For<ITokenStorage>();
        service = new AuthService(api, storage);
    }

    [Test]
    public async Task Login_SavesTokenAndReturnsProfile()
    {
        api.LoginAsync("student", "pass", Arg.Any<CancellationToken>()).Returns("token-1");
        api.GetAccountInfoAsync(Arg.Any<CancellationToken>()).Returns(account);

        var profile = await service.LoginAsync("student", "pass", CancellationToken.None);

        await storage.Received(1).SaveTokenAsync("token-1", Arg.Any<CancellationToken>());
        Assert.That(profile.Id, Is.EqualTo("42"));
        Assert.That(profile.Name, Is.EqualTo("Иван Иванов"));
        Assert.That(profile.AvatarUrl, Is.EqualTo("https://ulearn.me/a.png"));
    }

    [Test]
    public void Login_WrongPassword_DoesNotSaveToken()
    {
        api.LoginAsync(default!, default!, default).ReturnsForAnyArgs<string>(_ => throw new UlearnUnauthorizedException("нет"));

        Assert.ThrowsAsync<UlearnUnauthorizedException>(() => service.LoginAsync("a", "b", CancellationToken.None));
        storage.DidNotReceiveWithAnyArgs().SaveTokenAsync(default!, default);
    }

    [Test]
    public void Login_ProfileFails_ClearsSavedToken()
    {
        api.LoginAsync(default!, default!, default).ReturnsForAnyArgs("token-1");
        api.GetAccountInfoAsync(default).ThrowsAsyncForAnyArgs(new UlearnException("сеть"));

        Assert.ThrowsAsync<UlearnException>(() => service.LoginAsync("a", "b", CancellationToken.None));
        // Токен без профиля не нужен: иначе пользователь выглядел бы вошедшим при следующем запуске
        storage.Received(1).ClearTokenAsync(Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task Logout_ClearsToken()
    {
        await service.LogoutAsync(CancellationToken.None);

        await storage.Received(1).ClearTokenAsync(Arg.Any<CancellationToken>());
    }

    [TestCase(null)]
    [TestCase("")]
    public async Task TryRestore_NoToken_ReturnsNullWithoutRequest(string token)
    {
        storage.GetTokenAsync(Arg.Any<CancellationToken>()).Returns(token);

        var profile = await service.TryRestoreAsync(CancellationToken.None);

        Assert.That(profile, Is.Null);
        await api.DidNotReceiveWithAnyArgs().GetAccountInfoAsync(default);
    }

    [Test]
    public async Task TryRestore_ValidToken_ReturnsProfile()
    {
        storage.GetTokenAsync(Arg.Any<CancellationToken>()).Returns("token-1");
        api.GetAccountInfoAsync(Arg.Any<CancellationToken>()).Returns(account);

        var profile = await service.TryRestoreAsync(CancellationToken.None);

        Assert.That(profile?.Id, Is.EqualTo("42"));
    }

    [Test]
    public async Task TryRestore_ExpiredToken_ClearsItAndReturnsNull()
    {
        storage.GetTokenAsync(Arg.Any<CancellationToken>()).Returns("old");
        api.GetAccountInfoAsync(default).ThrowsAsyncForAnyArgs(new UlearnUnauthorizedException("401"));

        var profile = await service.TryRestoreAsync(CancellationToken.None);

        Assert.That(profile, Is.Null);
        await storage.Received(1).ClearTokenAsync(Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task TryRestore_NetworkError_KeepsToken()
    {
        storage.GetTokenAsync(Arg.Any<CancellationToken>()).Returns("token-1");
        api.GetAccountInfoAsync(default).ThrowsAsyncForAnyArgs(new UlearnException("нет сети"));

        var profile = await service.TryRestoreAsync(CancellationToken.None);

        Assert.That(profile, Is.Null);
        // Сеть могла пропасть ненадолго: токен остаётся, вход восстановится при следующей попытке
        await storage.DidNotReceiveWithAnyArgs().ClearTokenAsync(default);
    }

    [Test]
    public void TryRestore_UnexpectedError_IsNotSwallowed()
    {
        storage.GetTokenAsync(Arg.Any<CancellationToken>()).Returns("token-1");
        api.GetAccountInfoAsync(default).ThrowsAsyncForAnyArgs(new InvalidOperationException());

        Assert.ThrowsAsync<InvalidOperationException>(() => service.TryRestoreAsync(CancellationToken.None));
    }
}
