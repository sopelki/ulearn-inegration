using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public class UlearnException : Exception
{
    public UlearnException(string message)
        : this(UlearnErrorCode.Unknown, message)
    {
    }

    public UlearnException(string message, Exception innerException)
        : this(UlearnErrorCode.Unknown, message, innerException)
    {
    }

    public UlearnException(string code, string message)
        : base(message)
    {
        Code = code;
    }

    public UlearnException(
        string code,
        string message,
        Exception innerException)
        : base(message, innerException)
    {
        Code = code;
    }

    public string Code { get; }
}