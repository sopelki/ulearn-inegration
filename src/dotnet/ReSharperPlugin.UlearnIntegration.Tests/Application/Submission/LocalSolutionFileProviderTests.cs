using System;
using System.IO;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Submission;
using ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Submission;

// Поиск и чтение файла решения в папке solution. Решение подделано, файлы настоящие во временной папке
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
        var expected = dir.CreateFile(@"Robot\Program.cs", "код");

        Assert.That(provider.FindSolutionFile("Program.cs"), Is.EqualTo(expected).IgnoreCase);
    }

    [TestCase("bin")]
    [TestCase("obj")]
    [TestCase(".git")]
    [TestCase(".idea")]
    [TestCase(".vs")]
    public void Find_IgnoresServiceFolders(string folder)
    {
        var expected = dir.CreateFile(@"Robot\Program.cs", "код");
        dir.CreateFile($@"Robot\{folder}\Debug\Program.cs", "копия при сборке");

        Assert.That(provider.FindSolutionFile("Program.cs"), Is.EqualTo(expected).IgnoreCase);
    }

    [Test]
    public void Find_NoFile_Throws()
    {
        var ex = Assert.Throws<InvalidOperationException>(() => provider.FindSolutionFile("Program.cs"));

        Assert.That(ex!.Message, Does.Contain("не найден"));
    }

    [Test]
    public void Find_TwoFiles_ThrowsAndNamesBoth()
    {
        dir.CreateFile(@"A\Program.cs", "1");
        dir.CreateFile(@"B\Program.cs", "2");

        var ex = Assert.Throws<InvalidOperationException>(() => provider.FindSolutionFile("Program.cs"));

        Assert.That(ex!.Message, Does.Contain(@"A\Program.cs").And.Contain(@"B\Program.cs"));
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

        var ex = Assert.Throws<InvalidOperationException>(() => provider.ReadSolutionFile("Program.cs"));
        Assert.That(ex!.Message, Does.Contain("пустой"));
    }

    [Test]
    public void ReadByPath_FileInsideSolution_ReturnsContent()
    {
        dir.CreateFile(@"Robot\Solution.cs", "код решения");

        Assert.That(provider.ReadSolutionFileByPath(@"Robot\Solution.cs"), Is.EqualTo("код решения"));
    }

    [Test]
    public void ReadByPath_FileOutsideSolution_Throws()
    {
        // Ручной выбор не должен позволять отправить произвольный файл с диска
        using var other = new TempDirectory();
        var outside = other.CreateFile("secret.txt", "чужое");
        var relative = Path.Combine("..", Path.GetFileName(other.Path), "secret.txt");

        Assert.That(File.Exists(outside));
        var ex = Assert.Throws<InvalidOperationException>(() => provider.ReadSolutionFileByPath(relative));
        Assert.That(ex!.Message, Does.Contain("внутри solution"));
    }

    [Test]
    public void ReadByPath_MissingFile_Throws()
    {
        Assert.Throws<InvalidOperationException>(() => provider.ReadSolutionFileByPath("Нет.cs"));
    }

    [Test]
    public void ReadByPath_EmptyFile_Throws()
    {
        dir.CreateFile("Solution.cs", "");

        Assert.Throws<InvalidOperationException>(() => provider.ReadSolutionFileByPath("Solution.cs"));
    }
}
