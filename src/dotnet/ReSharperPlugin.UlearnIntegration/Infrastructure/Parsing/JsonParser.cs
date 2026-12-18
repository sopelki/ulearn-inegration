using System;
using System.Collections.Generic;
using System.Linq;
using System.Text.Json;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

public static class JsonParser
{
    public static JsonElement? Find(JsonElement obj, string name)
    {
        if (obj.ValueKind != JsonValueKind.Object)
            return null;

        foreach (var property in obj.EnumerateObject()
                     .Where(property => string.Equals(property.Name, name, StringComparison.OrdinalIgnoreCase)))
            return property.Value;

        return null;
    }

    public static string GetString(JsonElement obj, string name)
        => Find(obj, name) is { ValueKind: JsonValueKind.String } element ? element.GetString() : null;

    public static int GetInt(JsonElement obj, string name, int defaultValue = 0)
        => Find(obj, name) is { ValueKind: JsonValueKind.Number } element && element.TryGetInt32(out var value)
            ? value
            : defaultValue;

    public static long GetLong(JsonElement obj, string name, long defaultValue = 0)
        => Find(obj, name) is { ValueKind: JsonValueKind.Number } element && element.TryGetInt64(out var value)
            ? value
            : defaultValue;

    public static bool GetBool(JsonElement obj, string name, bool defaultValue = false)
        => Find(obj, name) switch
        {
            { ValueKind: JsonValueKind.True } => true,
            { ValueKind: JsonValueKind.False } => false,
            _ => defaultValue
        };

    public static List<string> GetStringArray(JsonElement obj, string name)
    {
        var result = new List<string>();

        if (Find(obj, name) is { ValueKind: JsonValueKind.Array } array)
        {
            result.AddRange(from item in array.EnumerateArray() where item.ValueKind == JsonValueKind.String
                select item.GetString());
        }

        return result;
    }
}