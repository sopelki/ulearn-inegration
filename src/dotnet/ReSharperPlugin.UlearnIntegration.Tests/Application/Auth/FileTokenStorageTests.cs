using System;
using System.IO;
using System.Text;
using System.Threading.Tasks;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Auth;
using ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Auth;

// Хранилище работает с настоящими файлами, но во временной папке, а не в %APPDATA% пользователя
[TestFixture]
public class FileTokenStorageTests
{
    private TempDirectory dir = null!;
    private string TokenFile => Path.Combine(dir.Path, "auth_token.dat");

    [SetUp]
    public void SetUp() => dir = new TempDirectory();

    [TearDown]
    public void TearDown() => dir.Dispose();

    [Test]
    public async Task NoFile_ReturnsNull()
    {
        var storage = new FileTokenStorage(dir.Path);

        Assert.That(await storage.GetTokenAsync(), Is.Null);
    }

    [Test]
    public async Task Save_ThenGet_ReturnsSameToken()
    {
        var storage = new FileTokenStorage(dir.Path);

        await storage.SaveTokenAsync("secret-token");

        Assert.That(await storage.GetTokenAsync(), Is.EqualTo("secret-token"));
    }

    [Test]
    public async Task Save_OverwritesPreviousToken()
    {
        var storage = new FileTokenStorage(dir.Path);

        await storage.SaveTokenAsync("first");
        await storage.SaveTokenAsync("second");

        Assert.That(await storage.GetTokenAsync(), Is.EqualTo("second"));
    }

    [Test]
    public async Task Clear_RemovesToken()
    {
        var storage = new FileTokenStorage(dir.Path);
        await storage.SaveTokenAsync("secret-token");

        await storage.ClearTokenAsync();

        Assert.That(await storage.GetTokenAsync(), Is.Null);
        Assert.That(File.Exists(TokenFile), Is.False);
    }

    [Test]
    public async Task Clear_WithoutFile_DoesNotThrow()
    {
        var storage = new FileTokenStorage(dir.Path);

        await storage.ClearTokenAsync();

        Assert.Pass();
    }

    [TestCase(null)]
    [TestCase("")]
    public void Save_EmptyToken_Throws(string token)
    {
        var storage = new FileTokenStorage(dir.Path);

        Assert.ThrowsAsync<ArgumentException>(() => storage.SaveTokenAsync(token));
    }

    [Test]
    public async Task TokenIsSharedBetweenInstances()
    {
        // Как два окна Rider: у каждого свой экземпляр, файл один
        var first = new FileTokenStorage(dir.Path);
        var second = new FileTokenStorage(dir.Path);
        Assert.That(await second.GetTokenAsync(), Is.Null);   // второй успел закэшировать «нет токена»

        await first.SaveTokenAsync("from-first");

        Assert.That(await second.GetTokenAsync(), Is.EqualTo("from-first"));
    }

    [Test]
    public async Task OnWindows_TokenIsNotStoredAsPlainText()
    {
        if (Environment.OSVersion.Platform != PlatformID.Win32NT)
            Assert.Ignore("Шифрование DPAPI есть только на Windows");

        var storage = new FileTokenStorage(dir.Path);
        await storage.SaveTokenAsync("secret-token");

        var raw = Encoding.UTF8.GetString(File.ReadAllBytes(TokenFile));
        Assert.That(raw, Does.Not.Contain("secret-token"));
    }

    [Test]
    public async Task CorruptedFile_ReturnsNull()
    {
        if (Environment.OSVersion.Platform != PlatformID.Win32NT)
            Assert.Ignore("Без шифрования любой текст в файле считается токеном");

        File.WriteAllBytes(TokenFile, [1, 2, 3, 4, 5]);
        var storage = new FileTokenStorage(dir.Path);

        Assert.That(await storage.GetTokenAsync(), Is.Null);
    }
}
