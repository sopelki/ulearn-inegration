using System;
using System.IO;
using System.Linq;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadSafe)]
public class LocalSolutionFileProvider(ISolution solution) : ISolutionFileProvider
{
    private static readonly string[] ignoredDirectories = ["bin", "obj", ".git", ".idea", ".vs"];

    public string ReadSolutionFile(string fileName)
    {
        var code = File.ReadAllText(FindSolutionFile(fileName));
        return string.IsNullOrWhiteSpace(code) ? throw new InvalidOperationException($"Файл {fileName} пустой.") : code;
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
            case 0: throw new InvalidOperationException($"В solution не найден файл {fileName}.");
            case > 1:
                throw new InvalidOperationException(
                    $"В solution несколько файлов {fileName}: {GetRelativePath(root, matches[0])}, " +
                    $"{GetRelativePath(root, matches[1])}. Оставьте один.");
        }

        return matches[0];
    }

    private static string GetRelativePath(string root, string path)
    {
        var normalizedRoot = root.TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar)
                             + Path.DirectorySeparatorChar;
        return path.StartsWith(normalizedRoot, StringComparison.OrdinalIgnoreCase)
            ? path.Substring(normalizedRoot.Length)
            : path;
    }

    private static bool IsInIgnoredDirectory(string root, string path) =>
        (Path.GetDirectoryName(GetRelativePath(root, path)) ?? "")
        .Split(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar)
        .Any(part => ignoredDirectories.Contains(part, StringComparer.OrdinalIgnoreCase));
}