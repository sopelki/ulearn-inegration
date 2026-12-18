using System.Text.Json;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Application.Submission;

namespace ReSharperPlugin.UlearnIntegration.Tests.Application.Submission;

[TestFixture]
public class SubmissionApiClientParseTests
{
    private static SubmissionDto Parse(string json)
    {
        using var doc = JsonDocument.Parse(json);
        return SubmissionApiClient.Parse(doc.RootElement);
    }

    [Test]
    public void FullResponse_IsParsed()
    {
        var dto = Parse("""
            {
              "message": "ok",
              "score": 5,
              "waitingForManualChecking": true,
              "submission": {
                "id": 123456789012,
                "automaticChecking": {
                  "result": "RightAnswer",
                  "output": "вывод",
                  "reviews": [
                    { "id": 10, "author": null, "startLine": 3, "startPosition": 4, "finishLine": 3,
                      "finishPosition": 9, "comment": "Лишний пробел", "renderedComment": "<p>Лишний пробел</p>" }
                  ]
                }
              }
            }
            """);

        Assert.That(dto.Message, Is.EqualTo("ok"));
        Assert.That(dto.Score, Is.EqualTo(5));
        Assert.That(dto.WaitingForManualChecking, Is.True);
        Assert.That(dto.Result, Is.EqualTo("RightAnswer"));
        Assert.That(dto.Output, Is.EqualTo("вывод"));
        Assert.That(dto.SubmissionId, Is.EqualTo(123456789012));
        Assert.That(dto.BotReviews, Has.Count.EqualTo(1));
        var review = dto.BotReviews[0];
        Assert.That(review.Id, Is.EqualTo(10));
        Assert.That(review.Author, Is.Null);
        Assert.That(review.StartLine, Is.EqualTo(3));
        Assert.That(review.FinishPosition, Is.EqualTo(9));
        Assert.That(review.Text, Is.EqualTo("Лишний пробел"));
        Assert.That(review.RenderedComment, Is.EqualTo("<p>Лишний пробел</p>"));
    }

    [Test]
    public void ReviewWithoutRenderedComment_UsesPlainText()
    {
        var dto = Parse("""
            { "submission": { "id": 1, "automaticChecking": { "reviews": [ { "id": 1, "comment": "текст" } ] } } }
            """);

        Assert.That(dto.BotReviews[0].RenderedComment, Is.EqualTo("текст"));
    }

    [Test]
    public void ResponseWithoutSubmission_HasNoReviews()
    {
        var dto = Parse("""{ "message": "Ошибка компиляции" }""");

        Assert.That(dto.Message, Is.EqualTo("Ошибка компиляции"));
        Assert.That(dto.SubmissionId, Is.EqualTo(0));
        Assert.That(dto.Result, Is.Null);
        Assert.That(dto.BotReviews, Is.Empty);
    }
}
