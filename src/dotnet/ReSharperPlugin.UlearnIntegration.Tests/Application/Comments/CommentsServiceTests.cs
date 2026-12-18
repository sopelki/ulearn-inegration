using System;
using System.Threading;
using System.Threading.Tasks;
using NSubstitute;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Comments;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Comments;

[TestFixture]
public class CommentsServiceTests
{
    private IPracticeContextProvider context = null!;
    private ICommentsApiClient api = null!;
    private CommentsService service = null!;

    [SetUp]
    public void SetUp()
    {
        context = Substitute.For<IPracticeContextProvider>();
        api = Substitute.For<ICommentsApiClient>();
        service = new CommentsService(context, api);
        context.GetSelectedPracticeContext().Returns(new PracticeContext("course-1", "slide-1"));
    }

    [Test]
    public async Task NoUlearnFile_ReturnsNull()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.That(await service.GetCommentsAsync(0, 20), Is.Null);
        await api.DidNotReceiveWithAnyArgs().GetCommentsAsync(default!, default!, default, default, default);
    }

    [Test]
    public async Task Get_PassesPracticeAndPaging()
    {
        api.GetCommentsAsync(default!, default!, default, default, default)
            .ReturnsForAnyArgs(new CommentsPageDto([], 0));

        await service.GetCommentsAsync(offset: 40, count: 20);

        await api.Received(1).GetCommentsAsync("course-1", "slide-1", 40, 20, Arg.Any<CancellationToken>());
    }

    [Test]
    public async Task Get_MapsCommentsWithReplies()
    {
        var time = new DateTimeOffset(2025, 4, 12, 10, 20, 0, TimeSpan.FromHours(3));
        var reply = new CommentDto(2, "Илья", null!, "<p>Ответ</p>", time, 1, false, []);
        var comment = new CommentDto(1, "Анна", "https://a.png", "<p>Вопрос</p>", time, 4, true, [reply]);
        api.GetCommentsAsync(default!, default!, default, default, default)
            .ReturnsForAnyArgs(new CommentsPageDto([comment], 115));

        var page = await service.GetCommentsAsync(0, 20);

        Assert.That(page!.TotalCount, Is.EqualTo(115));
        var mapped = page.Comments[0];
        Assert.That(mapped.Id, Is.EqualTo(1));
        Assert.That(mapped.AuthorName, Is.EqualTo("Анна"));
        Assert.That(mapped.AuthorAvatarUrl, Is.EqualTo("https://a.png"));
        Assert.That(mapped.Html, Is.EqualTo("<p>Вопрос</p>"));
        Assert.That(mapped.PublishTime, Is.EqualTo(time));
        Assert.That(mapped.LikesCount, Is.EqualTo(4));
        Assert.That(mapped.IsPinned, Is.True);
        Assert.That(mapped.Replies, Has.Count.EqualTo(1));
        Assert.That(mapped.Replies[0].AuthorName, Is.EqualTo("Илья"));
        Assert.That(mapped.Replies[0].AuthorAvatarUrl, Is.Null);
    }

    [Test]
    public async Task Reply_TrimsTextAndSendsToPractice()
    {
        await service.ReplyAsync(7, "  Спасибо!  ");

        await api.Received(1).ReplyAsync("course-1", "slide-1", 7, "Спасибо!", Arg.Any<CancellationToken>());
    }

    [TestCase(null)]
    [TestCase("")]
    [TestCase("   ")]
    public void Reply_EmptyText_Throws(string text)
    {
        Assert.Throws<ArgumentException>(() => service.ReplyAsync(7, text));
        api.DidNotReceiveWithAnyArgs().ReplyAsync(default!, default!, default, default!, default);
    }

    [Test]
    public void Reply_NoUlearnFile_Throws()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.Throws<InvalidOperationException>(() => service.ReplyAsync(7, "текст"));
    }

    [Test]
    public async Task Add_TrimsTextAndSendsToPractice()
    {
        await service.AddAsync("  Вопрос по задаче  ");

        await api.Received(1).AddAsync("course-1", "slide-1", "Вопрос по задаче", Arg.Any<CancellationToken>());
    }

    [TestCase(null)]
    [TestCase("")]
    [TestCase("   ")]
    public void Add_EmptyText_Throws(string text)
    {
        Assert.Throws<ArgumentException>(() => service.AddAsync(text));
        api.DidNotReceiveWithAnyArgs().AddAsync(default!, default!, default!, default);
    }

    [Test]
    public void Add_NoUlearnFile_Throws()
    {
        context.GetSelectedPracticeContext().Returns((PracticeContext?)null);

        Assert.Throws<InvalidOperationException>(() => service.AddAsync("текст"));
    }
}
