namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ISolutionFileProvider
{
    string ReadSolutionFile(string fileName);

    string FindSolutionFile(string fileName);

    string ReadSolutionFileByPath(string solutionFilePath);
}