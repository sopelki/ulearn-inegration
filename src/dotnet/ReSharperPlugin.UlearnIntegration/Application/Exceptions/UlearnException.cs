using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

// сетевая ошибка Ulearn
public class UlearnException : Exception
{
    public UlearnException(string message) : base(message) { }

    public UlearnException(string message, Exception innerException) : base(message, innerException) { }
}

public class UlearnUnauthorizedException: UlearnException
{
    // ReSharper disable once UnusedMember.Global
    public UlearnUnauthorizedException(string message) : base(message) { }

    public UlearnUnauthorizedException(string message, Exception innerException) : base(message, innerException) { }
}