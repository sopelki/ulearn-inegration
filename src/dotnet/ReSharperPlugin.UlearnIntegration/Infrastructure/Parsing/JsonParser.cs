using System;
using System.Collections.Generic;
using System.Text.Json;

namespace ReSharperPlugin.UlearnIntegration.Infrastructure.Parsing;

public class JsonParser
{
    public static JsonElement? Find(JsonElement obj, string name)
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
    
    public static string GetString(JsonElement obj, string name)
        => Find(obj, name) is { ValueKind: JsonValueKind.String } element ? element.GetString() : null;

    public static int GetInt(JsonElement obj, string name, int defaultValue = 0)
        => Find(obj, name) is { ValueKind: JsonValueKind.Number } element && element.TryGetInt32(out var value)
            ? value
            : defaultValue;
    
    public static List<string> GetStringArray(JsonElement obj, string name)
    {
        var result = new List<string>();

        if (Find(obj, name) is { ValueKind: JsonValueKind.Array } array)
        {
            foreach (var item in array.EnumerateArray())
            {
                if (item.ValueKind == JsonValueKind.String)
                    result.Add(item.GetString());
            }
        }

        return result;
    }
}