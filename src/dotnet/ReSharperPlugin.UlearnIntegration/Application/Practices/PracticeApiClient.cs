using System;
using System.Collections.Generic;
using System.IO;
using System.Net;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application;
using Microsoft.Kiota.Abstractions;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Resilience;
using ReSharperPlugin.UlearnIntegration.Protocol;
using static ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing.JsonParser;
using UlearnApi.Client;

namespace ReSharperPlugin.UlearnIntegration.Application.Practices;

[ShellComponent]
public class PracticeApiClient(UlearnApiProvider api) : IPracticeApiClient
{
    private readonly ApiClient apiClient = api.Client;
    private readonly IRequestAdapter requestAdapter = api.RequestAdapter;
    private static readonly Regex solutionFileRegex = new(@"[\w.\-]+\.cs\b", RegexOptions.Compiled);

    public async Task<SlideDto> GetSlideDetailsAsync(string courseId, string slideId, CancellationToken ct)
    {
        if (!Guid.TryParse(slideId, out var slideGuid))
        {
            throw new UlearnException(
                $"Идентификатор слайда '{slideId}' в файле .ulearn не является GUID.");
        }


        using var stream = await ApiErrors.TranslateAsync(() =>
            RetryPolicy.ExecuteAsync(
                retryCt =>
                {
                    var requestInfo = apiClient.Slides[courseId][slideGuid]
                        .ToGetRequestInformation();

                    return requestAdapter.SendPrimitiveAsync<Stream>(
                        requestInfo,
                        cancellationToken: retryCt);
                },
                ct: ct));

        if (stream == null)
        {
            throw new UlearnException(
                $"Не удалось получить данные практики '{slideId}' для курса '{courseId}'.");
        }

        using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);
        var root = doc.RootElement;

        var html = new StringBuilder();
        var hints = new List<string>();
        string solutionFileName = null;

        if (Find(root, "blocks") is { ValueKind: JsonValueKind.Array } blocks)
        {
            foreach (var block in blocks.EnumerateArray())
            {
                if (block.ValueKind != JsonValueKind.Object)
                    continue;

                var type = GetString(block, "$type");

                switch (type?.ToLowerInvariant())
                {
                    case "html":
                        AppendHtml(html, GetString(block, "content"));
                        break;

                    case "imagegallery":
                        AppendImages(html, GetStringArray(block, "imageUrls"));
                        break;

                    case "code":
                        AppendCode(html, GetString(block, "code"));
                        break;

                    case "exercise":
                        solutionFileName ??= ExtractSolutionFileName(GetString(block, "exerciseInitialCode"));
                        break;
                }

                hints.AddRange(GetStringArray(block, "renderedHints"));
            }
        }
        
        var maxScore = GetInt(root, "maxScore");

        return new SlideDto(slideId,
            GetString(root, "title") ?? "Без названия",
            html.ToString(),
            hints,
            solutionFileName,
            maxScore);
    }

    private static void AppendCode(StringBuilder html, string code)
    {
        if (!string.IsNullOrWhiteSpace(code))
            html.AppendLine($"<pre><code>{WebUtility.HtmlEncode(code)}</code></pre>");
    }

    private static void AppendHtml(StringBuilder html, string content)
    {
        if (!string.IsNullOrEmpty(content))
            html.AppendLine(content);
    }

    private static void AppendImages(StringBuilder html, IEnumerable<string> urls)
    {
        foreach (var url in urls)
        {
            var src = Uri.TryCreate(url, UriKind.Absolute, out var uri) ? uri.AbsoluteUri : url;
            html.AppendLine($"<p><img src=\"{WebUtility.HtmlEncode(src)}\"></p>");
        }
    }

    private static string ExtractSolutionFileName(string initialCode)
    {
        if (string.IsNullOrEmpty(initialCode))
            return null;

        var match = solutionFileRegex.Match(initialCode);
        return match.Success ? match.Value : null;
    }
}