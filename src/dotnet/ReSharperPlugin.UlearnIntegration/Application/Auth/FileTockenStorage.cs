using System;
using System.IO;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;

namespace ReSharperPlugin.UlearnIntegration.Application.Auth;

[ShellComponent]
public class FileTokenStorage : ITokenStorage
{
    public FileTokenStorage()
    {
        var appData = Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData);
        tokenDirectory = Path.Combine(appData, "UlearnIntegrationRider");
        tokenFilePath = Path.Combine(tokenDirectory, "auth_token.dat");
    }

    private DateTime? cachedStamp;
    private string cachedToken;

    private readonly object sync = new();
    private readonly string tokenDirectory;
    private readonly string tokenFilePath;

    private static bool IsWindows => RuntimeInformation.IsOSPlatform(OSPlatform.Windows);

    public Task ClearTokenAsync(CancellationToken ct = default)
    {
        lock (sync)
        {
            File.Delete(tokenFilePath);
            cachedToken = null;
            cachedStamp = null;
        }

        return Task.CompletedTask;
    }

    public Task<string> GetTokenAsync(CancellationToken ct = default) => Task.FromResult(GetToken());

    public Task SaveTokenAsync(string token, CancellationToken ct = default)
    {
        ArgumentException.ThrowIfNullOrEmpty(token);

        lock (sync)
        {
            WriteTokenToFile(token);
            cachedToken = null;
            cachedStamp = null;
        }

        return Task.CompletedTask;
    }

    [DllImport("libc", EntryPoint = "chmod", SetLastError = true)]
    private static extern int Chmod(string path, uint mode);

    private static string Decode(byte[] raw)
    {
        if (raw.Length == 0)
            return null;

        try
        {
            var bytes = IsWindows
                ? ProtectedData.Unprotect(raw, null, DataProtectionScope.CurrentUser)
                : raw;

            var token = Encoding.UTF8.GetString(bytes).Trim();
            return token.Length == 0 ? null : token;
        }
        catch (CryptographicException)
        {
            return null;
        }
    }

    private static byte[] Encode(string token)
    {
        var bytes = Encoding.UTF8.GetBytes(token);
        return IsWindows
            ? ProtectedData.Protect(bytes, null, DataProtectionScope.CurrentUser)
            : bytes;
    }

    private string GetToken()
    {
        lock (sync)
        {
            try
            {
                if (!File.Exists(tokenFilePath))
                {
                    cachedToken = null;
                    cachedStamp = null;
                    return null;
                }

                var stamp = File.GetLastWriteTimeUtc(tokenFilePath);
                if (stamp == cachedStamp)
                    return cachedToken;

                cachedToken = Decode(File.ReadAllBytes(tokenFilePath));
                cachedStamp = stamp;
                return cachedToken;
            }
            catch (IOException)
            {
                return cachedToken;
            }
            catch (UnauthorizedAccessException)
            {
                return cachedToken;
            }
        }
    }

    private static void RestrictToOwner(string path)
    {
        const uint ownerReadWrite = 0x180;

        if (Chmod(path, ownerReadWrite) != 0)
        {
            throw new IOException(
                $"Не удалось выставить права 600 на файл токена (errno {Marshal.GetLastWin32Error()}).");
        }
    }

    private void WriteTokenToFile(string token)
    {
        Directory.CreateDirectory(tokenDirectory);

        var data = Encode(token);
        using var fs = new FileStream(tokenFilePath, FileMode.Create, FileAccess.Write, FileShare.None);

        if (!IsWindows)
            RestrictToOwner(tokenFilePath);

        fs.Write(data, 0, data.Length);
    }
}