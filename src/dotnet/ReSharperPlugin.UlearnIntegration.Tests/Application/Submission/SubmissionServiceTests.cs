using System.Threading;
using System.Threading.Tasks;
using NSubstitute;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Application.Submission;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Submission;

[TestFixture]
public class SubmissionServiceTests
{
    private IPracticeContextProvider context = null!;
    private IPracticeApiClient slides = null!;
    private ISolutionFileProvider files = null!;
    private ISubmissionApiClient api = null!;
    private SubmissionService service = null!;

    [SetUp]
    public void SetUp()
    {
        context = Substitute.For<IPracticeContextProvider>();
        slides = Substitute.For<IPracticeApiClient>();
        files = Substitute.For<ISolutionFileProvider>();
        api = Substitute.For<ISubmissionApiClient>();
        var practices = new PracticeService(context, slides, Substitute.For<IUserProgressApiClient>());
        service = new SubmissionService(practices, files, api);

        context.GetSelectedPracticeContext().Returns(new PracticeContext("course-1", "slide-1"));
        SlideHasSolutionFile("Program.cs");
        files.ReadSolutionFile("Program.cs").Returns("код из Program.cs");
        ServerAnswers("RightAnswer");
    }

    private void SlideHasSolutionFile(string? fileName) =>
        slides.GetSlideDetailsAsync(default!, default!, default)
            .ReturnsForAnyArgs(new SlideDto("slide-1", "Практика", "", [], fileName!, 20));

    private void ServerAnswers(string? result, string output = "вывод программы") =>
        api.SubmitAsync(default!, default!, default!, default)
            .ReturnsForAnyArgs(new SubmissionDto("сообщение", 20, false, result!, output));

    [Test]
    public async Task Submit_SendsFileFoundByName()
    {
        await service.SubmitAsync("course-1", "slide-1");

        await api.Received(1).SubmitAsync("course-1", "slide-1", "код из Program.cs", Arg.Any<CancellationToken>());
        files.DidNotReceiveWithAnyArgs().ReadSolutionFileByPath(default!);
    }

    [Test]
    public async Task Submit_ManualFile_IsUsedInsteadOfAutomatic()
    {
        files.ReadSolutionFileByPath(@"Robot\Solution.cs").Returns("выбранный вручную");

        await service.SubmitAsync("course-1", "slide-1", @"Robot\Solution.cs");

        await api.Received(1).SubmitAsync("course-1", "slide-1", "выбранный вручную", Arg.Any<CancellationToken>());
        files.DidNotReceiveWithAnyArgs().ReadSolutionFile(default!);
    }

    [Test]
    public async Task SlideIdComparison_IgnoresCase()
    {
        await service.SubmitAsync("course-1", "SLIDE-1");

        await api.ReceivedWithAnyArgs(1).SubmitAsync(default!, default!, default!, default);
    }

    [Test]
    public void NoUlearnFile_Throws()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.ThrowsAsync<UlearnException>(() => service.SubmitAsync("course-1", "slide-1"));
    }

    [TestCase("other-course", "slide-1")]
    [TestCase("course-1", "other-slide")]
    public void PracticeChangedSinceTabWasShown_Throws(string courseId, string slideId)
    {
        var ex = Assert.ThrowsAsync<UlearnException>(() => service.SubmitAsync(courseId, slideId));

        Assert.That(ex!.Message, Does.Contain("изменилась"));
        api.DidNotReceiveWithAnyArgs().SubmitAsync(default!, default!, default!, default);
    }

    [Test]
    public void SlideWithoutSolutionFile_Throws()
    {
        SlideHasSolutionFile(null);

        Assert.ThrowsAsync<UlearnException>(() => service.SubmitAsync("course-1", "slide-1"));
    }

    [Test]
    public async Task SlideWithoutSolutionFile_ManualFileStillWorks()
    {
        SlideHasSolutionFile(null);
        files.ReadSolutionFileByPath("Solution.cs").Returns("код");

        await service.SubmitAsync("course-1", "slide-1", "Solution.cs");

        await api.Received(1).SubmitAsync("course-1", "slide-1", "код", Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task RightAnswer_IsRightAndOutputIsHidden()
    {
        ServerAnswers("RightAnswer");

        var result = await service.SubmitAsync("course-1", "slide-1");

        Assert.That(result.IsRightAnswer, Is.True);
        Assert.That(result.Output, Is.Null);
        Assert.That(result.CheckResult, Is.EqualTo("RightAnswer"));
        Assert.That(result.Score, Is.EqualTo(20));
        Assert.That(result.Message, Is.EqualTo("сообщение"));
    }

    [Test]
    public async Task WrongAnswer_ShowsOutput()
    {
        ServerAnswers("WrongAnswer", output: "Ожидалось 5, получено 4");

        var result = await service.SubmitAsync("course-1", "slide-1");

        Assert.That(result.IsRightAnswer, Is.False);
        Assert.That(result.Output, Is.EqualTo("Ожидалось 5, получено 4"));
    }

    [TestCase(null)]
    [TestCase("")]
    [TestCase("  ")]
    public async Task NoVerdict_IsUnknown(string? verdict)
    {
        ServerAnswers(verdict);

        var result = await service.SubmitAsync("course-1", "slide-1");

        Assert.That(result.IsRightAnswer, Is.Null);
        Assert.That(result.CheckResult, Is.Null);
        Assert.That(result.Output, Is.Null);
    }

    [Test]
    public async Task SecondSubmitWhileFirstIsRunning_Throws()
    {
        // Первая отправка «зависает» на сервере, пока мы не завершим её сами
        var serverAnswer = new TaskCompletionSource<SubmissionDto>();
        api.SubmitAsync(default!, default!, default!, default).ReturnsForAnyArgs(serverAnswer.Task);

        var first = service.SubmitAsync("course-1", "slide-1");
        var ex = Assert.ThrowsAsync<UlearnException>(() => service.SubmitAsync("course-1", "slide-1"));
        Assert.That(ex!.Message, Does.Contain("ещё выполняется"));

        serverAnswer.SetResult(new SubmissionDto("ok", 20, false, "RightAnswer", ""));
        await first;
    }

    [Test]
    public async Task AfterFailedSubmit_NextSubmitIsAllowed()
    {
        // Первый вызов бросает ошибку, второй возвращает код
        files.ReadSolutionFile("Program.cs").Returns(
            _ => throw new System.InvalidOperationException("файл пустой"),
            _ => "теперь есть код");
        Assert.ThrowsAsync<System.InvalidOperationException>(() => service.SubmitAsync("course-1", "slide-1"));

        var result = await service.SubmitAsync("course-1", "slide-1");

        Assert.That(result.IsRightAnswer, Is.True);
    }
}
