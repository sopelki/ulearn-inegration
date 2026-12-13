using System;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Domain.Models;
using ReSharperPlugin.UlearnIntegration.Protocol;

namespace ReSharperPlugin.UlearnIntegration.Tests.Protocol;

// ProtocolMapper - internal, тестам он виден через InternalsVisibleTo
[TestFixture]
public class ProtocolMapperTests
{
    private static readonly DateTimeOffset someTime = new(2025, 9, 30, 9, 45, 0, TimeSpan.FromHours(5));

    private static CodeReview Review(int id, ReviewAuthor? author = null, params ReviewReply[] replies) =>
        new(id, author!, 1, 2, 3, 4, "фрагмент", "<p>замечание</p>", someTime, replies);

    private static SubmissionReviews Submission(long id, DateTimeOffset? time, int reviewCount)
    {
        var reviews = new CodeReview[reviewCount];
        for (var i = 0; i < reviewCount; i++) reviews[i] = Review(i);
        return new SubmissionReviews(id, time, "код", reviews);
    }

    private static string TitleOf(SubmissionReviews submission) =>
        new ReviewHistory([submission], null!).ToReviewsResponse().Submissions[0].Title;

    [Test]
    public void ToUserInfo_CopiesIdNameAndAvatar()
    {
        var info = new UserProfile("42", "login", "Иван", "https://a.png").ToUserInfo();

        Assert.That(info.Id, Is.EqualTo("42"));
        Assert.That(info.VisibleName, Is.EqualTo("Иван"));
        Assert.That(info.AvatarUrl, Is.EqualTo("https://a.png"));
    }

    [Test]
    public void ToPracticeInfo_CopiesAllFields()
    {
        var practice = new Practice("slide", "Робот", "course", "<p/>", ["h1", "h2"], "Robot.cs", 15, 20);

        var info = practice.ToPracticeInfo();

        Assert.That(info.Id, Is.EqualTo("slide"));
        Assert.That(info.Title, Is.EqualTo("Робот"));
        Assert.That(info.CourseId, Is.EqualTo("course"));
        Assert.That(info.Html, Is.EqualTo("<p/>"));
        Assert.That(info.Hints, Is.EqualTo(new[] { "h1", "h2" }));
        Assert.That(info.SolutionFileName, Is.EqualTo("Robot.cs"));
        Assert.That(info.Score, Is.EqualTo(15));
        Assert.That(info.MaxScore, Is.EqualTo(20));
    }

    [Test]
    public void ToSubmissionInfo_CopiesAllFields()
    {
        var info = new SubmissionResult("ok", 20, true, false, "вывод", "WrongAnswer").ToSubmissionInfo();

        Assert.That(info.Message, Is.EqualTo("ok"));
        Assert.That(info.Score, Is.EqualTo(20));
        Assert.That(info.WaitingForManualChecking, Is.True);
        Assert.That(info.IsRightAnswer, Is.False);
        Assert.That(info.Output, Is.EqualTo("вывод"));
        Assert.That(info.CheckingResult, Is.EqualTo("WrongAnswer"));
    }

    [Test]
    public void ToCommentInfo_FormatsTimeAndMapsReplies()
    {
        var reply = new Comment(2, "Илья", null!, "<p>ответ</p>", null, 0, false, []);
        var comment = new Comment(1, "Анна", "https://a.png", "<p>вопрос</p>", someTime, 3, true, [reply]);

        var info = comment.ToCommentInfo();

        Assert.That(info.AuthorName, Is.EqualTo("Анна"));
        Assert.That(info.AuthorAvatarUrl, Is.EqualTo("https://a.png"));
        Assert.That(info.PublishTime, Is.EqualTo("30.09.2025 09:45"));
        Assert.That(info.LikesCount, Is.EqualTo(3));
        Assert.That(info.IsPinned, Is.True);
        Assert.That(info.Replies, Has.Length.EqualTo(1));
        Assert.That(info.Replies[0].Id, Is.EqualTo(2));
        Assert.That(info.Replies[0].PublishTime, Is.EqualTo(""));   // время неизвестно
    }

    [Test]
    public void ToReviewsResponse_IsSuccessAndKeepsSolutionPath()
    {
        var response = new ReviewHistory([], @"C:\s\Program.cs").ToReviewsResponse();

        Assert.That(response.IsSuccess, Is.True);
        Assert.That(response.Submissions, Is.Empty);
        Assert.That(response.SolutionFilePath, Is.EqualTo(@"C:\s\Program.cs"));
    }

    [Test]
    public void ToReviewsResponse_MapsReviewsAndReplies()
    {
        var teacher = new ReviewAuthor("Евгений", "Рогачев", "Рогачев Евгений", "https://t.png");
        var reply = new ReviewReply(5, teacher, "текст", "<p>текст</p>", someTime);
        var submission = new SubmissionReviews(7, someTime, "код", [Review(1, teacher, reply), Review(2)]);

        var version = new ReviewHistory([submission], null!).ToReviewsResponse().Submissions[0];

        Assert.That(version.Id, Is.EqualTo(7));
        Assert.That(version.Code, Is.EqualTo("код"));
        var first = version.Reviews[0];
        Assert.That(first.Author!.VisibleName, Is.EqualTo("Рогачев Евгений"));
        Assert.That(first.StartLine, Is.EqualTo(1));
        Assert.That(first.FinishPosition, Is.EqualTo(4));
        Assert.That(first.CodeFragment, Is.EqualTo("фрагмент"));
        Assert.That(first.AddingTime, Is.EqualTo("30.09.2025 09:45"));
        Assert.That(first.Comments[0].RenderedText, Is.EqualTo("<p>текст</p>"));
        Assert.That(first.Comments[0].Author.AvatarUrl, Is.EqualTo("https://t.png"));
        Assert.That(version.Reviews[1].Author, Is.Null);   // замечание автоматической проверки
    }

    [Test]
    public void VersionTitle_WithoutReviews_IsJustDate()
    {
        Assert.That(TitleOf(Submission(1, someTime, 0)), Is.EqualTo(ServerTimeLong(someTime)));
    }

    [Test]
    public void VersionTitle_WithoutTime_UsesId()
    {
        Assert.That(TitleOf(Submission(123, null, 0)), Is.EqualTo("Версия 123"));
    }

    [TestCase(1, "1 замечание")]
    [TestCase(2, "2 замечания")]
    [TestCase(4, "4 замечания")]
    [TestCase(5, "5 замечаний")]
    [TestCase(11, "11 замечаний")]
    [TestCase(12, "12 замечаний")]
    [TestCase(14, "14 замечаний")]
    [TestCase(21, "21 замечание")]
    [TestCase(22, "22 замечания")]
    [TestCase(111, "111 замечаний")]
    public void VersionTitle_RemarksCountHasCorrectPlural(int count, string expected)
    {
        Assert.That(TitleOf(Submission(1, null, count)), Is.EqualTo($"Версия 1, {expected}"));
    }

    private static string ServerTimeLong(DateTimeOffset time) =>
        UlearnIntegration.Infrastructure.Parsing.ServerTime.FormatLong(time);
}
