using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using NSubstitute;
using NSubstitute.ExceptionExtensions;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Auth;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Application.Review;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Review;

[TestFixture]
public class ReviewServiceTests
{
    private IPracticeContextProvider context = null!;
    private IAuthApiClient auth = null!;
    private IReviewApiClient reviews = null!;
    private IPracticeApiClient slides = null!;
    private ISolutionFileProvider files = null!;
    private BotReviewStore botReviews = null!;
    private ReviewService service = null!;

    private const string Code = "class A\n{\n    int x = 1;\n}";

    [SetUp]
    public void SetUp()
    {
        context = Substitute.For<IPracticeContextProvider>();
        auth = Substitute.For<IAuthApiClient>();
        reviews = Substitute.For<IReviewApiClient>();
        slides = Substitute.For<IPracticeApiClient>();
        files = Substitute.For<ISolutionFileProvider>();
        var practices = new PracticeService(context, slides, Substitute.For<IUserProgressApiClient>());
        botReviews = new BotReviewStore();
        service = new ReviewService(context, auth, reviews, practices, files, botReviews);

        context.GetSelectedPracticeContext().Returns(new PracticeContext("course-1", "slide-1"));
        auth.GetAccountInfoAsync(Arg.Any<CancellationToken>()).Returns(new AccountDto("user-1", "login", "Имя", null!));
        slides.GetSlideDetailsAsync(null!, null!, CancellationToken.None)
            .ReturnsForAnyArgs(new SlideDto("slide-1", "Практика", "", [], "Program.cs", 20));
        files.FindSolutionFile("Program.cs").Returns(@"C:\solution\Program.cs");
    }

    private void ServerReturns(params SubmissionReviewsDto[] submissions) =>
        reviews.GetSubmissionsAsync(null!, null!, null!, CancellationToken.None).ReturnsForAnyArgs(submissions);

    private static ReviewDto Review(int id, int startLine, int startPos, int finishLine, int finishPos,
        ReviewAuthorDto? author = null, IReadOnlyList<ReviewReplyDto>? replies = null, string text = "замечание") =>
        new(id, author!, startLine, startPos, finishLine, finishPos, $"<p>{text}</p>", text, null, replies ?? []);

    private static SubmissionReviewsDto Submission(long id, DateTimeOffset? time, params ReviewDto[] items) =>
        new(id, time, Code, items);

    private async Task<CodeReview> SingleReview(ReviewDto review)
    {
        ServerReturns(Submission(1, DateTimeOffset.Now, review));
        var history = await service.GetHistoryAsync();
        return history!.Submissions[0].Reviews[0];
    }

    [Test]
    public async Task NoUlearnFile_ReturnsNull()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.That(await service.GetHistoryAsync(), Is.Null);
        await reviews.DidNotReceiveWithAnyArgs().GetSubmissionsAsync(null!, null!, null!, CancellationToken.None);
    }

    [Test]
    public async Task RequestsSubmissionsOfCurrentUser()
    {
        ServerReturns();

        await service.GetHistoryAsync();

        await reviews.Received(1).GetSubmissionsAsync("course-1", "slide-1", "user-1", Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task Submissions_AreOrderedFromNewestToOldest()
    {
        var day = new DateTimeOffset(2025, 10, 1, 12, 0, 0, TimeSpan.Zero);
        ServerReturns(Submission(1, day), Submission(3, day.AddDays(2)), Submission(2, day.AddDays(1)));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.Submissions.Select(s => s.Id), Is.EqualTo(new long[] { 3, 2, 1 }));
    }

    [Test]
    public async Task Reviews_AreOrderedByPositionInCode()
    {
        ServerReturns(Submission(1, DateTimeOffset.Now,
            Review(10, 2, 8, 2, 9), Review(11, 0, 0, 0, 5), Review(12, 2, 4, 2, 7)));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.Submissions[0].Reviews.Select(r => r.Id), Is.EqualTo(new[] { 11, 12, 10 }));
    }

    [Test]
    public async Task Fragment_SingleLine()
    {
        var review = await SingleReview(Review(1, 2, 4, 2, 7));

        Assert.That(review.CodeFragment, Is.EqualTo("int"));
    }

    [Test]
    public async Task Fragment_SeveralLines()
    {
        var review = await SingleReview(Review(1, 0, 6, 1, 1));

        Assert.That(review.CodeFragment, Is.EqualTo("A\n{"));
    }

    [Test]
    public async Task Fragment_WindowsLineEndings_AreHandled()
    {
        ServerReturns(new SubmissionReviewsDto(1, DateTimeOffset.Now, Code.Replace("\n", "\r\n"), [Review(1, 0, 6, 1, 1)]));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.Submissions[0].Reviews[0].CodeFragment, Is.EqualTo("A\n{"));
    }

    [Test]
    public async Task Fragment_PositionBeyondLineEnd_IsClipped()
    {
        var review = await SingleReview(Review(1, 0, 0, 0, 500));

        Assert.That(review.CodeFragment, Is.EqualTo("class A"));
    }

    [TestCase(10, 0, 10, 5)]
    [TestCase(2, 0, 1, 0)]
    [TestCase(-1, 0, 0, 3)]
    public async Task Fragment_InvalidRange_IsEmpty(int startLine, int startPos, int finishLine, int finishPos)
    {
        var review = await SingleReview(Review(1, startLine, startPos, finishLine, finishPos));

        Assert.That(review.CodeFragment, Is.EqualTo(""));
    }

    [Test]
    public async Task BotReview_HasNoAuthor()
    {
        var review = await SingleReview(Review(1, 0, 0, 0, 1, author: null));

        Assert.That(review.Author, Is.Null);
    }

    [Test]
    public async Task ReviewWithReplies_MapsAuthorsAndTexts()
    {
        var teacher = new ReviewAuthorDto("Евгений", "Рогачев", "Рогачев Евгений", "https://t.png");
        var student = new ReviewAuthorDto("Иван", "Иванов", "Иванов Иван", null!);
        var reply = new ReviewReplyDto(5, student, "исправлю", "<p>исправлю</p>", null);

        var review = await SingleReview(Review(1, 0, 0, 0, 1, teacher, [reply]));

        Assert.That(review.Author!.VisibleName, Is.EqualTo("Рогачев Евгений"));
        Assert.That(review.Author.AvatarUrl, Is.EqualTo("https://t.png"));
        Assert.That(review.Replies, Has.Count.EqualTo(1));
        Assert.That(review.Replies[0].Author.VisibleName, Is.EqualTo("Иванов Иван"));
        Assert.That(review.Replies[0].RenderedText, Is.EqualTo("<p>исправлю</p>"));
    }

    [Test]
    public async Task BotReviewsFromSubmit_AreAddedToTheirVersion()
    {
        botReviews.Remember(2, [Review(50, 0, 0, 0, 5, text: "бот")]);
        ServerReturns(Submission(1, DateTimeOffset.Now), Submission(2, DateTimeOffset.Now.AddDays(1)));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.Submissions[0].Id, Is.EqualTo(2));
        Assert.That(history.Submissions[0].Reviews.Select(r => r.Text), Is.EqualTo(new[] { "бот" }));
        Assert.That(history.Submissions[1].Reviews, Is.Empty);
    }

    [Test]
    public async Task BotReviewsAlreadyReturnedByServer_AreNotDuplicated()
    {
        botReviews.Remember(1, [Review(50, 0, 0, 0, 5)]);
        ServerReturns(Submission(1, DateTimeOffset.Now, Review(50, 0, 0, 0, 5)));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.Submissions[0].Reviews, Has.Count.EqualTo(1));
    }

    [Test]
    public async Task BotReviewsWithoutId_AreComparedByPlaceAndText()
    {
        botReviews.Remember(1, [Review(0, 0, 0, 0, 5, text: "а"), Review(0, 2, 4, 2, 7, text: "б")]);
        ServerReturns(Submission(1, DateTimeOffset.Now, Review(0, 0, 0, 0, 5, text: "а")));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.Submissions[0].Reviews.Select(r => r.Text), Is.EqualTo(new[] { "а", "б" }));
    }

    [Test]
    public async Task SolutionFilePath_IsFound()
    {
        ServerReturns();

        var history = await service.GetHistoryAsync();

        Assert.That(history!.SolutionFilePath, Is.EqualTo(@"C:\solution\Program.cs"));
    }

    [Test]
    public async Task SolutionFileNotFound_ReviewsAreStillReturned()
    {
        ServerReturns(Submission(1, DateTimeOffset.Now));
        files.FindSolutionFile(Arg.Any<string>()).Throws(new InvalidOperationException("не найден"));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.SolutionFilePath, Is.Null);
        Assert.That(history.Submissions, Has.Count.EqualTo(1));
    }

    [Test]
    public async Task SlideWithoutSolutionFile_PathIsNull()
    {
        ServerReturns();
        slides.GetSlideDetailsAsync(null!, null!, CancellationToken.None)
            .ReturnsForAnyArgs(new SlideDto("slide-1", "Практика", "", [], null!, 20));

        var history = await service.GetHistoryAsync();

        Assert.That(history!.SolutionFilePath, Is.Null);
        files.DidNotReceiveWithAnyArgs().FindSolutionFile(null!);
    }

    [Test]
    public async Task Reply_TrimsText()
    {
        await service.ReplyAsync(77, "  поправил  ");

        await reviews.Received(1).ReplyAsync(77, "поправил", Arg.Any<CancellationToken>());
    }

    [TestCase(null)]
    [TestCase("")]
    [TestCase(" \n ")]
    public void Reply_EmptyText_Throws(string text)
    {
        Assert.Throws<ArgumentException>(() => service.ReplyAsync(77, text));
        reviews.DidNotReceiveWithAnyArgs().ReplyAsync(0, null!, CancellationToken.None);
    }
}
