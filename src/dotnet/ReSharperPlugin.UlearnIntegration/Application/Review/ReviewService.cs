using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Review;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadUnsafe)]
public class ReviewService(
    IPracticeContextProvider contextProvider,
    IAuthApiClient authApiClient,
    IReviewApiClient reviewApiClient,
    PracticeService practiceService,
    ISolutionFileProvider solutionFileProvider,
    BotReviewStore botReviewStore)
{
    // ReSharper disable once UnusedMember.Global
    public async Task<ReviewHistory> GetHistoryAsync(CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext();
        if (context == null) return null;

        var account = await authApiClient.GetAccountInfoAsync(ct);
        var submissions = await reviewApiClient.GetSubmissionsAsync(context.CourseId, context.SlideId, account.Id, ct);

        var result = submissions
            .OrderByDescending(s => s.Timestamp)
            .Select(ToSubmission)
            .ToList();

        return new ReviewHistory(result, await FindSolutionFileAsync(ct));
    }

    private async Task<string> FindSolutionFileAsync(CancellationToken ct)
    {
        try
        {
            var practice = await practiceService.GetPracticeAsync(ct);
            return string.IsNullOrEmpty(practice?.SolutionFileName)
                ? null
                : solutionFileProvider.FindSolutionFile(practice.SolutionFileName);
        }
        catch (OperationCanceledException)
        {
            throw;
        }
        catch (Exception)
        {
            return null;
        }
    }

    public Task ReplyAsync(int reviewId, string text, CancellationToken ct = default)
    {
        var trimmed = text?.Trim();
        return string.IsNullOrEmpty(trimmed)
            ? throw new ArgumentException("Ответ пустой.")
            : reviewApiClient.ReplyAsync(reviewId, trimmed, ct);
    }

    private SubmissionReviews ToSubmission(SubmissionReviewsDto dto)
    {
        var reviews = WithBotReviews(dto)
            .OrderBy(r => r.StartLine)
            .ThenBy(r => r.StartPosition)
            .Select(r => ToCodeReview(r, dto.Code))
            .ToList();

        return new SubmissionReviews(dto.Id, dto.Timestamp, dto.Code, reviews);
    }

    // Добавляет замечания бота из ответа на отправку, если сервер не вернул их в списке версий
    private IEnumerable<ReviewDto> WithBotReviews(SubmissionReviewsDto dto)
    {
        var known = dto.Reviews.Select(ReviewKey).ToHashSet();
        var missing = botReviewStore.Get(dto.Id).Where(r => !known.Contains(ReviewKey(r)));
        return dto.Reviews.Concat(missing);
    }

    // У замечания без номера (Id = 0) сравниваем место в коде и текст
    private static object ReviewKey(ReviewDto review) =>
        review.Id != 0
            ? review.Id
            : (review.StartLine, review.StartPosition, review.FinishLine, review.FinishPosition, review.Text);

    private static CodeReview ToCodeReview(ReviewDto dto, string code) =>
        new(dto.Id,
            ToAuthor(dto.Author),
            dto.StartLine,
            dto.StartPosition,
            dto.FinishLine,
            dto.FinishPosition,
            ExtractFragment(code, dto.StartLine, dto.StartPosition, dto.FinishLine, dto.FinishPosition),
            dto.RenderedComment,
            dto.Text,
            dto.AddingTime,
            [
                .. dto.Comments.Select(c =>
                    new ReviewReply(c.Id, ToAuthor(c.Author), c.Text, c.RenderedText, c.PublishTime))
            ]);

    private static ReviewAuthor ToAuthor(ReviewAuthorDto dto) =>
        dto == null ? null : new ReviewAuthor(dto.FirstName, dto.LastName, dto.VisibleName, dto.AvatarUrl);

    private static string ExtractFragment(string code, int startLine, int startPosition, int finishLine,
        int finishPosition)
    {
        if (string.IsNullOrEmpty(code)) return "";

        var lines = code.Replace("\r\n", "\n").Split('\n');
        if (startLine < 0 || startLine > finishLine || finishLine >= lines.Length) return "";

        var fragment = new StringBuilder();
        for (var i = startLine; i <= finishLine; i++)
        {
            var line = lines[i];
            var from = i == startLine ? Math.Min(Math.Max(startPosition, 0), line.Length) : 0;
            var to = i == finishLine ? Math.Min(Math.Max(finishPosition, from), line.Length) : line.Length;

            if (i > startLine) fragment.Append('\n');
            fragment.Append(line, from, to - from);
        }

        return fragment.ToString();
    }
}