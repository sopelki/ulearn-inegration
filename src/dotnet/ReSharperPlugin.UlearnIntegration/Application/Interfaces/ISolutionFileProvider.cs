namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ISolutionFileProvider
{
    string ReadSolutionFile(string fileName);
}