using System;
using System.IO;
using System.Linq;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadSafe)]
public class LocalSolutionFileProvider(ISolution solution) : ISolutionFileProvider
{
    private static readonly string[] ignoredDirectories = ["bin", "obj", ".git", ".idea", ".vs"];

    public string ReadSolutionFile(string fileName)
    {
        var path = FindSolutionFile(fileName);
        var code = ReadFile(path, fileName);
        return string.IsNullOrWhiteSpace(code)
            ? throw new SolutionFileException(
                UlearnErrorCode.SolutionFileEmpty,
                $"Файл {fileName} пустой.")
            : code;
    }

    public string FindSolutionFile(string fileName)
    {
        var root = solution.SolutionDirectory.FullPath;

        var matches = Directory
            .EnumerateFiles(root, fileName, SearchOption.AllDirectories)
            .Where(path => !IsInIgnoredDirectory(root, path))
            .Take(2)
            .ToList();

        switch (matches.Count)
        {
            case 0: throw new SolutionFileException(
                UlearnErrorCode.SolutionFileNotFound,
                $"В solution не найден файл {fileName}.");
            case > 1:
                throw new SolutionFileException(
                    UlearnErrorCode.SolutionFileAmbiguous,
                    $"В solution найдено несколько файлов {fileName}: " +
                    $"{GetRelativePath(root, matches[0])}, " +
                    $"{GetRelativePath(root, matches[1])}. Оставьте один.");
        }

        return matches[0];
    }

    private static string GetRelativePath(string root, string path)
    {
        var normalizedRoot = root.TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar)
                             + Path.DirectorySeparatorChar;
        return path.StartsWith(normalizedRoot, StringComparison.OrdinalIgnoreCase)
            // ReSharper disable once ReplaceSubstringWithRangeIndexer
            ? path.Substring(normalizedRoot.Length)
            : path;
    }

    private static bool IsInIgnoredDirectory(string root, string path) =>
        (Path.GetDirectoryName(GetRelativePath(root, path)) ?? "")
        .Split(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar)
        .Any(part => ignoredDirectories.Contains(part, StringComparer.OrdinalIgnoreCase));

    public string ReadSolutionFileByPath(string relativePath)
    {
        var root = Path.GetFullPath(solution.SolutionDirectory.FullPath);
        var full = Path.GetFullPath(Path.Combine(root, relativePath));
        var prefix = root.TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar)
                     + Path.DirectorySeparatorChar;

        if (!full.StartsWith(prefix, StringComparison.OrdinalIgnoreCase))
        {
            throw new SolutionFileException(
                UlearnErrorCode.InvalidRequest,
                "Файл для отправки должен находиться внутри solution.");
        }
        if (!File.Exists(full))
        {
            throw new SolutionFileException(
                UlearnErrorCode.SolutionFileNotFound,
                $"Файл {relativePath} не найден.");
        }

        var code = ReadFile(full, relativePath);

        if (string.IsNullOrWhiteSpace(code))
        {
            throw new SolutionFileException(
                UlearnErrorCode.SolutionFileEmpty,
                $"Файл {relativePath} пустой.");
        }

        return code;
    }
    
    private static string ReadFile(string path, string displayName)
    {
        try
        {
            return File.ReadAllText(path);
        }
        catch (FileNotFoundException ex)
        {
            throw new SolutionFileException(
                UlearnErrorCode.SolutionFileNotFound,
                $"Файл {displayName} не найден.",
                ex);
        }
        catch (DirectoryNotFoundException ex)
        {
            throw new SolutionFileException(
                UlearnErrorCode.SolutionFileNotFound,
                $"Файл {displayName} не найден.",
                ex);
        }
        catch (UnauthorizedAccessException ex)
        {
            throw new SolutionFileException(
                UlearnErrorCode.SolutionFileReadFailed,
                $"Нет доступа к файлу {displayName}.",
                ex);
        }
        catch (IOException ex)
        {
            throw new SolutionFileException(
                UlearnErrorCode.SolutionFileReadFailed,
                $"Не удалось прочитать файл {displayName}.",
                ex);
        }
    }
}