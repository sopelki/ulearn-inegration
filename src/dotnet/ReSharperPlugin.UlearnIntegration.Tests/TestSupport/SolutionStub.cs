using JetBrains.ProjectModel;
using JetBrains.Util;
using NSubstitute;

namespace ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

/// <summary>
/// Подделка ISolution (интерфейс решения ReSharper), у которой задана только папка решения.
/// Нашим классам больше ничего от решения не нужно, поэтому поднимать настоящий ReSharper не требуется.
/// </summary>
public static class SolutionStub
{
    public static ISolution WithDirectory(string directory)
    {
        var solution = Substitute.For<ISolution>();
        solution.SolutionDirectory.Returns(VirtualFileSystemPath.Parse(directory, InteractionContext.SolutionContext));
        return solution;
    }
}
