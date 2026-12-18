using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public sealed class SolutionFileException : Exception
{
    public SolutionFileException(string code, string message)
        : base(message)
    {
        Code = code;
    }

    public SolutionFileException(
        string code,
        string message,
        Exception innerException)
        : base(message, innerException)
    {
        Code = code;
    }

    public string Code { get; }
}