using System;
using System.IO;
using System.Linq;
using System.Text.Json;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using ReSharperPlugin.UlearnIntegration.Protocol;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

[ShellComponent]
public class UserProgressApiClient(UlearnApiProvider api) : IUserProgressApiClient
{
    private readonly ApiClient apiClient = api.Client;
    private readonly IRequestAdapter requestAdapter = api.RequestAdapter;

    public async Task<SlideProgressDto> GetSlideProgressAsync(
        string courseId, string slideId, CancellationToken ct = default)
    {
        using var stream = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(
                retryCt =>
                {
                    var requestInfo = apiClient.UserProgress[courseId]
                        .ToPostRequestInformation(new UserProgressParameters());

                    return requestAdapter.SendPrimitiveAsync<Stream>(
                        requestInfo,
                        cancellationToken: retryCt);
                },
                ct: ct));

        if (stream == null)
            return null;

        using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);

        if (Find(doc.RootElement, "userProgress") is not { ValueKind: JsonValueKind.Object } users)
            return null;

        JsonElement? user = null;
        foreach (var property in users.EnumerateObject())
        {
            if (user != null)
                return null;
            user = property.Value;
        }

        if (user == null || Find(user.Value, "visitedSlides") is not { ValueKind: JsonValueKind.Object } slides)
            return null;

        foreach (var slide in slides.EnumerateObject()
                     .Where(slide => string.Equals(slide.Name, slideId, StringComparison.OrdinalIgnoreCase)))
        {
            var score = Find(slide.Value, "score") is { ValueKind: JsonValueKind.Number } number
                ? ReadInt(number)
                : 0;
            var waiting = Find(slide.Value, "waitingForManualChecking") is { ValueKind: JsonValueKind.True };
            return new SlideProgressDto(score, waiting);
        }

        return null;
    }

    private static int ReadInt(JsonElement number) =>
        number.TryGetInt32(out var value) ? value : (int)Math.Round(number.GetDouble());

    private static JsonElement? Find(JsonElement obj, string name)
    {
        if (obj.ValueKind != JsonValueKind.Object)
            return null;

        foreach (var property in obj.EnumerateObject()
                     .Where(property => string.Equals(property.Name, name, StringComparison.OrdinalIgnoreCase)))
            return property.Value;

        return null;
    }
}