using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Tests.TestSupport;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Practices;

// Чтение файла .ulearn из папки решения. Решение подделано (SolutionStub), файлы настоящие во временной папке
[TestFixture]
public class LocalPracticeContextProviderTests
{
    private TempDirectory dir = null!;
    private LocalPracticeContextProvider provider = null!;

    [SetUp]
    public void SetUp()
    {
        dir = new TempDirectory();
        provider = new LocalPracticeContextProvider(SolutionStub.WithDirectory(dir.Path));
    }

    [TearDown]
    public void TearDown() => dir.Dispose();

    [Test]
    public void NoFile_ReturnsNull()
    {
        Assert.That(provider.GetSelectedPracticeContext(), Is.Null);
    }

    [Test]
    public void ValidFile_ReturnsContext()
    {
        dir.CreateFile(".ulearn", """{ "version": 1, "courseId": "BasicProgramming", "slideId": "abc" }""");

        var context = provider.GetSelectedPracticeContext();

        Assert.That(context!.CourseId, Is.EqualTo("BasicProgramming"));
        Assert.That(context.SlideId, Is.EqualTo("abc"));
    }

    [Test]
    public void PropertyNamesInAnyCase_AreAccepted()
    {
        dir.CreateFile(".ulearn", """{ "Version": 1, "CourseId": "cs2", "SLIDEID": "xyz" }""");

        Assert.That(provider.GetSelectedPracticeContext()!.SlideId, Is.EqualTo("xyz"));
    }

    [Test]
    public void ExtraFields_AreIgnored()
    {
        // Kotlin-часть сохраняет посторонние поля при записи, C# не должен на них падать
        dir.CreateFile(".ulearn", """{ "version": 1, "courseId": "cs2", "slideId": "xyz", "note": "моё" }""");

        Assert.That(provider.GetSelectedPracticeContext(), Is.Not.Null);
    }

    [Test]
    public void BrokenJson_Throws()
    {
        dir.CreateFile(".ulearn", "{ это не json");

        Assert.Throws<UlearnException>(() => provider.GetSelectedPracticeContext());
    }

    [TestCase("""{ "version": 1, "slideId": "abc" }""")]
    [TestCase("""{ "version": 1, "courseId": "cs2" }""")]
    [TestCase("""{ "version": 1, "courseId": "", "slideId": "abc" }""")]
    [TestCase("null")]
    public void MissingFields_Throws(string json)
    {
        dir.CreateFile(".ulearn", json);

        Assert.Throws<UlearnException>(() => provider.GetSelectedPracticeContext());
    }

    [TestCase(0)]
    [TestCase(2)]
    public void UnsupportedVersion_Throws(int version)
    {
        dir.CreateFile(".ulearn", $$"""{ "version": {{version}}, "courseId": "cs2", "slideId": "abc" }""");

        var ex = Assert.Throws<UlearnException>(() => provider.GetSelectedPracticeContext());
        Assert.That(ex!.Message, Does.Contain(version.ToString()));
    }
}
