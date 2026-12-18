using System;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application.Parts;
using JetBrains.Diagnostics;
using JetBrains.ProjectModel;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadUnsafe)]
public class PracticeService(
    IPracticeContextProvider contextProvider,
    IPracticeApiClient apiClient,
    IUserProgressApiClient progressApiClient)
{
    private static readonly ILog log = Log.GetLog<PracticeService>();
    private volatile CacheEntry cache;

    public async Task<Practice> GetPracticeAsync(CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext();
        if (context == null) return null;

        var entry = cache;
        if (entry != null
            && entry.Context.CourseId == context.CourseId
            && entry.Context.SlideId == context.SlideId)
            return entry.Practice;

        return await LoadAsync(context, ct);
    }

    public Task<Practice> RefreshPracticeAsync(CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext();
        return context == null ? Task.FromResult<Practice>(null) : LoadAsync(context, ct);
    }

    private async Task<Practice> LoadAsync(PracticeContext context, CancellationToken ct)
    {
        var slideTask = apiClient.GetSlideDetailsAsync(context.CourseId, context.SlideId, ct);
        var progressTask = TryGetProgressAsync(context, ct);

        await Task.WhenAll(slideTask, progressTask);

        var slide = await slideTask;
        var progress = await progressTask;

        var practice = new Practice(id: slide.Id,
            title: slide.Title,
            courseId: context.CourseId,
            htmlContent: slide.Html,
            hints: slide.Hints,
            solutionFileName: slide.SolutionFileName,
            score: progress?.Score,
            maxScore: slide.MaxScore);

        cache = new CacheEntry(context, practice);
        return practice;
    }

    private async Task<SlideProgressDto> TryGetProgressAsync(PracticeContext context, CancellationToken ct)
    {
        try
        {
            return await progressApiClient.GetSlideProgressAsync(context.CourseId, context.SlideId, ct);
        }
        catch (OperationCanceledException)
        {
            throw;
        }
        catch (Exception ex)
        {
            log.Warn(ex, $"Не удалось получить прогресс по курсу '{context.CourseId}', слайду '{context.SlideId}'. " +
                         "Практика будет загружена без данных о баллах.");
            return null;
        }
    }

    private sealed class CacheEntry(PracticeContext context, Practice practice)
    {
        public PracticeContext Context { get; } = context;
        public Practice Practice { get; } = practice;
    }
}