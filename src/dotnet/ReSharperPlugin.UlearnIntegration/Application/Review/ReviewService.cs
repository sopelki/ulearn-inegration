using System;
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

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadSafe)]
public class ReviewService(
    IPracticeContextProvider contextProvider,
    IAuthApiClient authApiClient,
    IReviewApiClient reviewApiClient,
    PracticeService practiceService,
    ISolutionFileProvider solutionFileProvider)
{
    /// <summary>
    /// Все посылки (версии решения) по практике из файла .ulearn, от новых к старым, с кодом и ревью,
    /// и путь к файлу решения в solution. null: практика не выбрана. Пустой список посылок: их ещё нет.
    /// </summary>
    // ReSharper disable once UnusedMember.Global
    public async Task<ReviewHistory> GetHistoryAsync(CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext();
        if (context == null) return null;

        // Сервер отдаёт посылки по userId: берём id текущего пользователя (без входа будет ошибка доступа)
        var account = await authApiClient.GetAccountInfoAsync(ct);
        var submissions = await reviewApiClient.GetSubmissionsAsync(context.CourseId, context.SlideId, account.Id, ct);

        var result = submissions
            .OrderByDescending(s => s.Timestamp)
            .Select(ToSubmission)
            .ToList();

        return new ReviewHistory(result, await FindSolutionFileAsync(ct));
    }

    /// <summary>
    /// Путь к файлу, в котором студент пишет решение (его имя знает слайд практики).
    /// Без него ревью всё равно показываем, просто не рядом с решением, поэтому ошибки здесь не роняют запрос.
    /// </summary>
    private async Task<string> FindSolutionFileAsync(CancellationToken ct)
    {
        try
        {
            // Практика обычно уже в кэше PracticeService (её загрузила вкладка с текстом задания)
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

    /// <summary>
    /// Отвечает на замечание ревью. Пустой текст не отправляем: сервер всё равно его отклонит.
    /// </summary>
    public Task ReplyAsync(int reviewId, string text, CancellationToken ct = default)
    {
        var trimmed = text?.Trim();
        if (string.IsNullOrEmpty(trimmed))
            throw new ArgumentException("Ответ пустой.");
        return reviewApiClient.ReplyAsync(reviewId, trimmed, ct);
    }

    private static SubmissionReviews ToSubmission(SubmissionReviewsDto dto)
    {
        var reviews = dto.Reviews
            .OrderBy(r => r.StartLine)
            .ThenBy(r => r.StartPosition)
            .Select(r => ToCodeReview(r, dto.Code))
            .ToList();

        return new SubmissionReviews(dto.Id, dto.Timestamp, dto.Code, reviews);
    }

    private static CodeReview ToCodeReview(ReviewDto dto, string code) =>
        new(dto.Id,
            ToAuthor(dto.Author),
            dto.StartLine,
            dto.StartPosition,
            dto.FinishLine,
            dto.FinishPosition,
            ExtractFragment(code, dto.StartLine, dto.StartPosition, dto.FinishLine, dto.FinishPosition),
            dto.RenderedComment,
            dto.AddingTime,
            [
                .. dto.Comments.Select(c =>
                    new ReviewReply(c.Id, ToAuthor(c.Author), c.Text, c.RenderedText, c.PublishTime))
            ]);

    private static ReviewAuthor ToAuthor(ReviewAuthorDto dto) =>
        dto == null ? null : new ReviewAuthor(dto.FirstName, dto.LastName, dto.VisibleName, dto.AvatarUrl);

    /// <summary>
    /// Участок кода посылки, к которому относится замечание. Строки считаются с нуля.
    /// Если координаты выходят за пределы кода, возвращает пустую строку.
    /// </summary>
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
