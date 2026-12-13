using System;
using System.Threading;
using System.Threading.Tasks;
using NSubstitute;
using NSubstitute.ExceptionExtensions;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Practices;

[TestFixture]
public class PracticeServiceTests
{
    private IPracticeContextProvider context = null!;
    private IPracticeApiClient slides = null!;
    private IUserProgressApiClient progress = null!;
    private PracticeService service = null!;

    private static readonly SlideDto slide = new("slide-1", "Робот", "<p>Текст</p>", ["подсказка"], "Robot.cs", 20);

    [SetUp]
    public void SetUp()
    {
        context = Substitute.For<IPracticeContextProvider>();
        slides = Substitute.For<IPracticeApiClient>();
        progress = Substitute.For<IUserProgressApiClient>();
        service = new PracticeService(context, slides, progress);

        context.GetSelectedPracticeContext().Returns(new PracticeContext("course-1", "slide-1"));
        slides.GetSlideDetailsAsync("course-1", "slide-1", Arg.Any<CancellationToken>()).Returns(slide);
        progress.GetSlideProgressAsync("course-1", "slide-1", Arg.Any<CancellationToken>())
            .Returns(new SlideProgressDto(15, false));
    }

    [Test]
    public async Task NoUlearnFile_ReturnsNull()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.That(await service.GetPracticeAsync(), Is.Null);
        await slides.DidNotReceiveWithAnyArgs().GetSlideDetailsAsync(default!, default!, default);
    }

    [Test]
    public async Task Get_CombinesSlideAndProgress()
    {
        var practice = await service.GetPracticeAsync();

        Assert.That(practice, Is.Not.Null);
        Assert.That(practice!.Id, Is.EqualTo("slide-1"));
        Assert.That(practice.CourseId, Is.EqualTo("course-1"));
        Assert.That(practice.Title, Is.EqualTo("Робот"));
        Assert.That(practice.HtmlContent, Is.EqualTo("<p>Текст</p>"));
        Assert.That(practice.Hints, Is.EqualTo(new[] { "подсказка" }));
        Assert.That(practice.SolutionFileName, Is.EqualTo("Robot.cs"));
        Assert.That(practice.Score, Is.EqualTo(15));
        Assert.That(practice.MaxScore, Is.EqualTo(20));
    }

    [Test]
    public async Task Get_SecondCall_UsesCache()
    {
        await service.GetPracticeAsync();
        await service.GetPracticeAsync();

        await slides.Received(1).GetSlideDetailsAsync(Arg.Any<string>(), Arg.Any<string>(), Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task Get_AfterPracticeChanged_LoadsNewOne()
    {
        await service.GetPracticeAsync();
        context.GetSelectedPracticeContext().Returns(new PracticeContext("course-1", "slide-2"));
        slides.GetSlideDetailsAsync("course-1", "slide-2", Arg.Any<CancellationToken>())
            .Returns(new SlideDto("slide-2", "Другая", "", [], "Other.cs", 10));

        var practice = await service.GetPracticeAsync();

        Assert.That(practice!.Id, Is.EqualTo("slide-2"));
    }

    [Test]
    public async Task Refresh_AlwaysLoadsFromServer()
    {
        await service.GetPracticeAsync();
        await service.RefreshPracticeAsync();

        await slides.Received(2).GetSlideDetailsAsync(Arg.Any<string>(), Arg.Any<string>(), Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task Refresh_NoUlearnFile_ReturnsNull()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.That(await service.RefreshPracticeAsync(), Is.Null);
    }

    [Test]
    public async Task ProgressFails_ScoreIsZero()
    {
        // Без входа прогресс недоступен, но текст задания всё равно нужен
        progress.GetSlideProgressAsync(default!, default!, default).ThrowsAsyncForAnyArgs(new UlearnUnauthorizedException("401"));

        var practice = await service.GetPracticeAsync();

        Assert.That(practice!.Score, Is.EqualTo(0));
    }

    [Test]
    public void SlideFails_ErrorIsPassedOn()
    {
        slides.GetSlideDetailsAsync(default!, default!, default).ThrowsAsyncForAnyArgs(new UlearnException("нет сети"));

        Assert.ThrowsAsync<UlearnException>(() => service.GetPracticeAsync());
    }

    [Test]
    public void ProgressCancelled_CancellationIsPassedOn()
    {
        progress.GetSlideProgressAsync(default!, default!, default).ThrowsAsyncForAnyArgs(new OperationCanceledException());

        Assert.CatchAsync<OperationCanceledException>(() => service.GetPracticeAsync());
    }
}
