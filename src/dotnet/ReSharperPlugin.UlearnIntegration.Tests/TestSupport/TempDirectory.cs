using System;
using System.IO;

namespace ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

/// <summary>
/// Временная папка для теста: создаётся в %TEMP% и удаляется вместе со всем содержимым в Dispose.
/// Использование: using var dir = new TempDirectory();
/// </summary>
public sealed class TempDirectory : IDisposable
{
    public TempDirectory()
    {
        Path = System.IO.Path.Combine(System.IO.Path.GetTempPath(), "UlearnTests_" + Guid.NewGuid().ToString("N"));
        Directory.CreateDirectory(Path);
    }

    public string Path { get; }

    /// <summary>Создаёт файл по относительному пути (с подпапками) и возвращает полный путь.</summary>
    public string CreateFile(string relativePath, string content)
    {
        var fullPath = System.IO.Path.Combine(Path, relativePath);
        Directory.CreateDirectory(System.IO.Path.GetDirectoryName(fullPath)!);
        File.WriteAllText(fullPath, content);
        return fullPath;
    }

    public void Dispose()
    {
        try
        {
            Directory.Delete(Path, recursive: true);
        }
        catch (IOException)
        {
            // Папка во %TEMP%: если что-то держит файл, её потом уберёт система
        }
        catch (UnauthorizedAccessException)
        {
        }
    }
}
