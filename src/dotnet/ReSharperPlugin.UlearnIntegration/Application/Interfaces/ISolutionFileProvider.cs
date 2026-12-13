namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ISolutionFileProvider
{
    string ReadSolutionFile(string fileName);

    /// <summary>
    /// Полный путь к файлу решения в solution. Ошибка, если файла нет или их несколько.
    /// </summary>
    string FindSolutionFile(string fileName);

    string ReadSolutionFileByPath(string solutionFilePath);
}