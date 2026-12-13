using JetBrains.ProjectModel;
using JetBrains.Util;
using NSubstitute;

namespace ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

public static class SolutionStub
{
    public static ISolution WithDirectory(string directory)
    {
        var solution = Substitute.For<ISolution>();
        solution.SolutionDirectory.Returns(VirtualFileSystemPath.Parse(directory, InteractionContext.SolutionContext));
        return solution;
    }
}
