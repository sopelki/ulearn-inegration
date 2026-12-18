using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public class UlearnUnauthorizedException : UlearnException
{
    public UlearnUnauthorizedException(string message)
        : base(UlearnErrorCode.Unauthorized, message)
    {
    }

    public UlearnUnauthorizedException(string message, Exception innerException)
        : base(UlearnErrorCode.Unauthorized, message, innerException)
    {
    }
}