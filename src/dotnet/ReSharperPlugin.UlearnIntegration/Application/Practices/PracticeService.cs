using System;
using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

public class PracticeService(IPracticeContextProvider contextProvider, IPracticeApiClient apiClient, IUserProgressApiClient progressApiClient)
{
    private PracticeContext cachedContext;
    private Practice cachedPractice;

    public async Task<Practice> GetPracticeAsync(CancellationToken ct = default)
    {
        var context = contextProvider.GetSelectedPracticeContext();
        if (context == null) return null;

        if (cachedPractice != null
            && cachedContext != null
            && cachedContext.CourseId == context.CourseId
            && cachedContext.SlideId == context.SlideId)
            return cachedPractice;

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

        
        cachedContext = context;
        cachedPractice = new Practice(
            slide.Id,
            slide.Title,
            context.CourseId,
            slide.Html,
            slide.Hints,
            slide.SolutionFileName,
            slide.MaxScore,
            progress?.Score ?? 0);
        
        return cachedPractice;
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
        catch (Exception)
        {
            return null;
        }
    }
}