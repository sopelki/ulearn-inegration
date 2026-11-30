using System;
using System.Linq;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;
using Microsoft.IO;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadSafe)]
public class LocalSolutionFileProvider(ISolution solution) : ISolutionFileProvider
{
    private static readonly string[] IgnoredDirectories = ["bin", "obj", ".git", ".idea", ".vs"];
    
    public string ReadSolutionFile(string fileName)
    {
        var root = solution.SolutionDirectory.FullPath;

        var matches = Directory
            .EnumerateFiles(root, fileName, new EnumerationOptions { RecurseSubdirectories = true })
            .Where(path => !IsInIgnoredDirectory(root, path))
            .Take(2)
            .ToList();

        if (matches.Count == 0)
            throw new InvalidOperationException($"В solution не найден файл {fileName}.");

        if (matches.Count > 1)
            throw new InvalidOperationException(
                $"В solution несколько файлов {fileName}: {Path.GetRelativePath(root, matches[0])}, " +
                $"{Path.GetRelativePath(root, matches[1])}. Оставьте один.");

        var code = File.ReadAllText(matches[0]);
        if (string.IsNullOrWhiteSpace(code))
            throw new InvalidOperationException($"Файл {fileName} пустой.");

        return code;
    }
    
    private static bool IsInIgnoredDirectory(string root, string path) =>
        (Path.GetDirectoryName(Path.GetRelativePath(root, path)) ?? string.Empty)
        .Split(Path.DirectorySeparatorChar)
        .Any(part => IgnoredDirectories.Contains(part, StringComparer.OrdinalIgnoreCase));
}