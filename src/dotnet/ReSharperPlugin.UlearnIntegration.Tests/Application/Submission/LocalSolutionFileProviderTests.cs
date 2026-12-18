using System;
using System.IO;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Submission;
using ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Submission;

[TestFixture]
public class LocalSolutionFileProviderTests
{
    private TempDirectory dir = null!;
    private LocalSolutionFileProvider provider = null!;

    [SetUp]
    public void SetUp()
    {
        dir = new TempDirectory();
        provider = new LocalSolutionFileProvider(SolutionStub.WithDirectory(dir.Path));
    }

    [TearDown]
    public void TearDown() => dir.Dispose();

    [Test]
    public void Find_FileInSubfolder_ReturnsFullPath()
    {
        var expected = dir.CreateFile(Path.Combine("Robot", "Program.cs"), "код");

        Assert.That(provider.FindSolutionFile("Program.cs"), Is.EqualTo(expected).IgnoreCase);
    }

    [TestCase("bin")]
    [TestCase("obj")]
    [TestCase(".git")]
    [TestCase(".idea")]
    [TestCase(".vs")]
    public void Find_IgnoresServiceFolders(string folder)
    {
        var expected = dir.CreateFile(Path.Combine("Robot", "Program.cs"), "код");
        dir.CreateFile(Path.Combine("Robot", folder, "Debug", "Program.cs"), "копия при сборке");

        Assert.That(provider.FindSolutionFile("Program.cs"), Is.EqualTo(expected).IgnoreCase);
    }

    [Test]
    public void Find_NoFile_Throws()
    {
        var ex = Assert.Throws<SolutionFileException>(() => provider.FindSolutionFile("Program.cs"));

        Assert.That(ex!.Message, Does.Contain("не найден"));
    }

    [Test]
    public void Find_TwoFiles_ThrowsAndNamesBoth()
    {
        var fileA = Path.Combine("A", "Program.cs");
        var fileB = Path.Combine("B", "Program.cs");
        dir.CreateFile(fileA, "1");
        dir.CreateFile(fileB, "2");

        var ex = Assert.Throws<SolutionFileException>(() => provider.FindSolutionFile("Program.cs"));

        Assert.That(ex!.Message, Does.Contain(fileA).And.Contain(fileB));
    }

    [Test]
    public void Read_ReturnsContent()
    {
        dir.CreateFile("Program.cs", "class Program {}");

        Assert.That(provider.ReadSolutionFile("Program.cs"), Is.EqualTo("class Program {}"));
    }

    [Test]
    public void Read_EmptyFile_Throws()
    {
        dir.CreateFile("Program.cs", "   \n ");

        var ex = Assert.Throws<SolutionFileException>(() => provider.ReadSolutionFile("Program.cs"));
        Assert.That(ex!.Message, Does.Contain("пустой"));
    }

    [Test]
    public void ReadByPath_FileInsideSolution_ReturnsContent()
    {
        var relativePath = Path.Combine("Robot", "Solution.cs");
        dir.CreateFile(relativePath, "код решения");

        Assert.That(provider.ReadSolutionFileByPath(relativePath), Is.EqualTo("код решения"));
    }

    [Test]
    public void ReadByPath_FileOutsideSolution_Throws()
    {
        using var other = new TempDirectory();
        var outside = other.CreateFile("secret.txt", "чужое");
        var relative = Path.Combine("..", Path.GetFileName(other.Path), "secret.txt");

        Assert.That(File.Exists(outside));
        var ex = Assert.Throws<SolutionFileException>(() => provider.ReadSolutionFileByPath(relative));
        Assert.That(ex!.Message, Does.Contain("внутри solution"));
    }

    [Test]
    public void ReadByPath_MissingFile_Throws()
    {
        Assert.Throws<SolutionFileException>(() => provider.ReadSolutionFileByPath("Нет.cs"));
    }

    [Test]
    public void ReadByPath_EmptyFile_Throws()
    {
        dir.CreateFile("Solution.cs", "");

        Assert.Throws<SolutionFileException>(() => provider.ReadSolutionFileByPath("Solution.cs"));
    }
}