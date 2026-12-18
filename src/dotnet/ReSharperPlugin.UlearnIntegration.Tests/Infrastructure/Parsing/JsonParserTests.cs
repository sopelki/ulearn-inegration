using System.Text.Json;
using NUnit.Framework;
using ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

namespace ReSharperPlugin.UlearnIntegration.Tests.Infrastructure.Parsing;

[TestFixture]
public class JsonParserTests
{
    private static JsonElement Parse(string json) => JsonDocument.Parse(json).RootElement;

    [Test]
    public void Find_IgnoresPropertyNameCase()
    {
        var obj = Parse("""{ "SlideId": "abc" }""");

        var found = JsonParser.Find(obj, "slideId");

        Assert.That(found?.GetString(), Is.EqualTo("abc"));
    }

    [Test]
    public void Find_MissingProperty_ReturnsNull()
    {
        Assert.That(JsonParser.Find(Parse("""{ "a": 1 }"""), "b"), Is.Null);
    }

    [Test]
    public void Find_NotAnObject_ReturnsNull()
    {
        Assert.That(JsonParser.Find(Parse("[1, 2]"), "a"), Is.Null);
    }

    [Test]
    public void GetString_ReturnsStringValue()
    {
        Assert.That(JsonParser.GetString(Parse("""{ "name": "Иван" }"""), "name"), Is.EqualTo("Иван"));
    }

    [TestCase("""{ "name": 42 }""")]
    [TestCase("""{ "name": null }""")]
    [TestCase("""{ }""")]
    public void GetString_NotAString_ReturnsNull(string json)
    {
        Assert.That(JsonParser.GetString(Parse(json), "name"), Is.Null);
    }

    [Test]
    public void GetLong_ReadsNumbersBiggerThanInt()
    {
        Assert.That(JsonParser.GetLong(Parse("""{ "id": 123456789012 }"""), "id"), Is.EqualTo(123456789012));
    }

    [TestCase("""{ "flag": true }""", true)]
    [TestCase("""{ "flag": false }""", false)]
    [TestCase("""{ "flag": "true" }""", false)]
    [TestCase("""{ }""", false)]
    public void GetBool_OnlyJsonBooleansCount(string json, bool expected)
    {
        Assert.That(JsonParser.GetBool(Parse(json), "flag"), Is.EqualTo(expected));
    }

    [Test]
    public void GetInt_ReturnsNumber()
    {
        Assert.That(JsonParser.GetInt(Parse("""{ "score": 20 }"""), "score"), Is.EqualTo(20));
    }

    [TestCase("""{ "score": "20" }""")]
    [TestCase("""{ "score": 2.5 }""")]
    [TestCase("""{ }""")]
    public void GetInt_NotAnInteger_ReturnsDefault(string json)
    {
        Assert.That(JsonParser.GetInt(Parse(json), "score", defaultValue: -1), Is.EqualTo(-1));
    }

    [Test]
    public void GetStringArray_KeepsOnlyStrings()
    {
        var obj = Parse("""{ "hints": ["первая", 2, null, "вторая"] }""");

        Assert.That(JsonParser.GetStringArray(obj, "hints"), Is.EqualTo(new[] { "первая", "вторая" }));
    }

    [Test]
    public void GetStringArray_Missing_ReturnsEmptyList()
    {
        Assert.That(JsonParser.GetStringArray(Parse("{}"), "hints"), Is.Empty);
    }
}
