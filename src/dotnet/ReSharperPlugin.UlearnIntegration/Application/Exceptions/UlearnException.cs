using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public class UlearnException : Exception
{
    public UlearnException(string message) : base(message) { }

    public UlearnException(string message, Exception innerException) : base(message, innerException) { }
}
