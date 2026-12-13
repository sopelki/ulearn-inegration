using System;
using System.Globalization;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

public static class ServerTime
{
    private static readonly TimeSpan serverUtcOffset = TimeSpan.FromHours(3);
    private static readonly CultureInfo russianCulture = CultureInfo.GetCultureInfo("ru-RU");

    public static DateTimeOffset? Parse(string value)
    {
        if (!DateTime.TryParse(value, CultureInfo.InvariantCulture, DateTimeStyles.RoundtripKind, out var time))
            return null;

        return time.Kind == DateTimeKind.Unspecified
            ? new DateTimeOffset(time, serverUtcOffset).ToLocalTime()
            : new DateTimeOffset(time).ToLocalTime();
    }

    public static DateTimeOffset? FromKiota(DateTimeOffset? time)
    {
        if (time is not { } value) return null;

        var looksLikeNoZone = value.Offset == TimeZoneInfo.Local.GetUtcOffset(value.DateTime);
        return looksLikeNoZone
            ? new DateTimeOffset(value.DateTime, serverUtcOffset).ToLocalTime()
            : value.ToLocalTime();
    }

    public static string Format(DateTimeOffset? time) =>
        time?.ToString("dd.MM.yyyy HH:mm", CultureInfo.InvariantCulture) ?? "";

    public static string FormatLong(DateTimeOffset time) =>
        time.ToString("d MMMM yyyy 'в' HH:mm", russianCulture);
}
