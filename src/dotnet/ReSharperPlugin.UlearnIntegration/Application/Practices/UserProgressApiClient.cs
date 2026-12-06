using System;
using System.IO;
using System.Text.Json;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using UlearnApi.Client;
using UlearnApi.Client.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.ApiClients;

public class UserProgressApiClient(ApiClient apiClient, IRequestAdapter requestAdapter) : IUserProgressApiClient
{
    public async Task<SlideProgressDto> GetSlideProgressAsync(
        string courseId, string slideId, CancellationToken ct = default)
    {
        using var stream = await RetryPolicy.ExecuteAsync(() =>
        {
            var requestInfo = apiClient.UserProgress[courseId]
                .ToPostRequestInformation(new UserProgressParameters());
            return requestAdapter.SendPrimitiveAsync<Stream>(requestInfo, cancellationToken: ct);
        });

        if (stream == null)
            return null;

        using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);

        if (Find(doc.RootElement, "userProgress") is not { ValueKind: JsonValueKind.Object } users)
            return null;

        // Без userIds сервер отдаёт прогресс текущего пользователя: одна запись. Если их несколько, не угадываем.
        JsonElement? user = null;
        foreach (var property in users.EnumerateObject())
        {
            if (user != null)
                return null;
            user = property.Value;
        }

        if (user == null || Find(user.Value, "visitedSlides") is not { ValueKind: JsonValueKind.Object } slides)
            return null;

        foreach (var slide in slides.EnumerateObject())
        {
            if (!string.Equals(slide.Name, slideId, StringComparison.OrdinalIgnoreCase))
                continue;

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

    // Поиск свойства без учёта регистра.
    private static JsonElement? Find(JsonElement obj, string name)
    {
        if (obj.ValueKind != JsonValueKind.Object)
            return null;

        foreach (var property in obj.EnumerateObject())
        {
            if (string.Equals(property.Name, name, StringComparison.OrdinalIgnoreCase))
                return property.Value;
        }

        return null;
    }
}