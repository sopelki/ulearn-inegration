using System;
using System.IO;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;

namespace ReSharperPlugin.UlearnIntegration.Application.Auth;

[ShellComponent]
public class FileTokenStorage : ITokenStorage
{
    public FileTokenStorage()
        : this(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "UlearnIntegrationRider"))
    {
    }

    // Для тестов: хранить токен во временной папке, а не в настоящем %APPDATA% пользователя
    internal FileTokenStorage(string tokenDirectory)
    {
        this.tokenDirectory = tokenDirectory;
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
        // ArgumentException.ThrowIfNullOrEmpty есть только в .NET 7+, а плагин собирается под .NET Framework 4.7.2
        if (string.IsNullOrEmpty(token))
            throw new ArgumentException("Токен не может быть пустым.", nameof(token));

        lock (sync)
        {
            try
            {
                WriteTokenToFile(token);
            }
            catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
            {
                throw new UlearnException("Не удалось сохранить токен входа на диск.", ex);
            }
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

        int result;
        try
        {
            result = Chmod(path, ownerReadWrite);
        }
        catch (Exception ex) when (ex is DllNotFoundException or EntryPointNotFoundException)
        {
            throw new IOException(
                "Не удалось выставить права 600 на файл токена: системная функция chmod недоступна.", ex);
        }

        if (result != 0)
        {
            throw new IOException(
                $"Не удалось выставить права 600 на файл токена (errno {Marshal.GetLastWin32Error()}).");
        }
    }
    
    private void WriteTokenToFile(string token)
    {
        Directory.CreateDirectory(tokenDirectory);

        var data = Encode(token);
        var tempPath = tokenFilePath + ".tmp";

        try
        {
            using (var fs = new FileStream(tempPath, FileMode.Create, FileAccess.Write, FileShare.None))
            {
                if (!IsWindows)
                    RestrictToOwner(tempPath);

                fs.Write(data, 0, data.Length);
            }
            
            if (File.Exists(tokenFilePath))
                File.Replace(tempPath, tokenFilePath, null);
            else
                File.Move(tempPath, tokenFilePath);
        }
        catch
        {
            TryDelete(tempPath);
            throw;
        }
    }

    private static void TryDelete(string path)
    {
        try
        {
            File.Delete(path);
        }
        catch (IOException)
        {
        }
        catch (UnauthorizedAccessException)
        {
        }
    }
}