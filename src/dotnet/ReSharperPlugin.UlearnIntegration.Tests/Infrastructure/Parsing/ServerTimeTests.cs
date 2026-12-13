using System;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

namespace ReSharperPlugin.UlearnIntegration.Tests.Infrastructure.Parsing;

// Результат ServerTime зависит от часового пояса компьютера, поэтому сравниваем моменты времени в UTC,
// а не часы и минуты на экране: так тесты проходят в любом поясе.
[TestFixture]
public class ServerTimeTests
{
    [Test]
    public void Parse_TimeWithoutZone_IsTreatedAsMoscowTime()
    {
        var result = ServerTime.Parse("2026-12-02T12:40:06.009141");

        Assert.That(result, Is.Not.Null);
        // 12:40 по Москве (UTC+3) = 09:40 UTC
        Assert.That(result!.Value.UtcDateTime, Is.EqualTo(new DateTime(2026, 12, 2, 9, 40, 6, 9)).Within(TimeSpan.FromMilliseconds(1)));
    }

    [Test]
    public void Parse_TimeWithExplicitZone_UsesThatZone()
    {
        var result = ServerTime.Parse("2026-12-02T12:40:06Z");

        Assert.That(result!.Value.UtcDateTime, Is.EqualTo(new DateTime(2026, 12, 2, 12, 40, 6)));
    }

    [Test]
    public void Parse_ReturnsLocalOffset()
    {
        var result = ServerTime.Parse("2026-12-02T12:40:06");

        var expectedOffset = TimeZoneInfo.Local.GetUtcOffset(result!.Value.UtcDateTime);
        Assert.That(result.Value.Offset, Is.EqualTo(expectedOffset));
    }

    [TestCase(null)]
    [TestCase("")]
    [TestCase("не дата")]
    public void Parse_InvalidValue_ReturnsNull(string value)
    {
        Assert.That(ServerTime.Parse(value), Is.Null);
    }

    [Test]
    public void FromKiota_LocalOffset_IsReinterpretedAsMoscowTime()
    {
        // Так Kiota разбирает строку без пояса: часы как есть, пояс - местный
        var wallClock = new DateTime(2026, 12, 2, 12, 40, 0);
        var kiotaValue = new DateTimeOffset(wallClock, TimeZoneInfo.Local.GetUtcOffset(wallClock));

        var result = ServerTime.FromKiota(kiotaValue);

        Assert.That(result!.Value.UtcDateTime, Is.EqualTo(new DateTime(2026, 12, 2, 9, 40, 0)));
    }

    [Test]
    public void FromKiota_OtherOffset_IsKeptAsIs()
    {
        var wallClock = new DateTime(2026, 12, 2, 12, 40, 0);
        // Пояс заведомо не совпадает с местным: значит, он был указан в строке с сервера
        var otherOffset = TimeZoneInfo.Local.GetUtcOffset(wallClock) + TimeSpan.FromHours(1);
        var value = new DateTimeOffset(wallClock, otherOffset);

        var result = ServerTime.FromKiota(value);

        Assert.That(result!.Value.UtcDateTime, Is.EqualTo(value.UtcDateTime));
    }

    [Test]
    public void FromKiota_Null_ReturnsNull()
    {
        Assert.That(ServerTime.FromKiota(null), Is.Null);
    }

    [Test]
    public void Format_UsesShortRussianStyle()
    {
        var time = new DateTimeOffset(2025, 9, 28, 13, 31, 0, TimeSpan.FromHours(5));

        Assert.That(ServerTime.Format(time), Is.EqualTo("28.09.2025 13:31"));
    }

    [Test]
    public void Format_Null_ReturnsEmptyString()
    {
        Assert.That(ServerTime.Format(null), Is.EqualTo(""));
    }

    [Test]
    public void FormatLong_UsesGenitiveMonth()
    {
        var time = new DateTimeOffset(2025, 9, 30, 9, 45, 0, TimeSpan.FromHours(5));

        Assert.That(ServerTime.FormatLong(time), Is.EqualTo("30 сентября 2025 в 09:45"));
    }
}
