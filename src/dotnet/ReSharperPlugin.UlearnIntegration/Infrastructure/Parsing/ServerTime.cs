using System;
using System.Globalization;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

/// <summary>
/// Время с сервера Ulearn: разбор и вывод в одном месте.
///
/// Сервер присылает время без часового пояса ("2026-12-02T12:40:06.009141"), и это московское время (UTC+3):
/// посылку, которую сайт показывает в 09:45 по UTC+5, сервер присылает как 07:45.
/// Все методы возвращают время в часовом поясе этого компьютера.
/// </summary>
public static class ServerTime
{
    private static readonly TimeSpan ServerUtcOffset = TimeSpan.FromHours(3);
    private static readonly CultureInfo RussianCulture = CultureInfo.GetCultureInfo("ru-RU");

    /// <summary>
    /// Время из строки JSON. null: строки нет или она не разбирается.
    /// Если пояс в строке всё-таки указан ("Z" или "+03:00"), используется он.
    /// </summary>
    public static DateTimeOffset? Parse(string value)
    {
        // RoundtripKind: без пояса получаем Kind = Unspecified, с поясом время сразу учитывает его
        if (!DateTime.TryParse(value, CultureInfo.InvariantCulture, DateTimeStyles.RoundtripKind, out var time))
            return null;

        return time.Kind == DateTimeKind.Unspecified
            ? new DateTimeOffset(time, ServerUtcOffset).ToLocalTime()
            : new DateTimeOffset(time).ToLocalTime();
    }

    /// <summary>
    /// Исправляет время, которое разобрала Kiota. Строку без пояса она считает местным временем компьютера,
    /// поэтому её часы и минуты на самом деле московские: переносим их в пояс сервера.
    /// Время с другим поясом (значит, пояс был в строке) оставляем как есть.
    /// </summary>
    public static DateTimeOffset? FromKiota(DateTimeOffset? time)
    {
        if (time is not { } value) return null;

        var looksLikeNoZone = value.Offset == TimeZoneInfo.Local.GetUtcOffset(value.DateTime);
        return looksLikeNoZone
            ? new DateTimeOffset(value.DateTime, ServerUtcOffset).ToLocalTime()
            : value.ToLocalTime();
    }

    /// <summary>Короткий вид для комментариев и ревью: "28.09.2025 13:31". null даёт пустую строку.</summary>
    public static string Format(DateTimeOffset? time) =>
        time?.ToString("dd.MM.yyyy HH:mm", CultureInfo.InvariantCulture) ?? "";

    /// <summary>
    /// Длинный вид, как в списке версий на сайте: "30 сентября 2025 в 09:45".
    /// "d MMMM" в культуре ru-RU даёт месяц в родительном падеже ("сентября").
    /// </summary>
    public static string FormatLong(DateTimeOffset time) =>
        time.ToString("d MMMM yyyy 'в' HH:mm", RussianCulture);
}
