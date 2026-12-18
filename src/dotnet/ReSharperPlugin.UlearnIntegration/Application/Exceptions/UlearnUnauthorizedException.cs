using System;

namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public class UlearnUnauthorizedException : UlearnException
{
    // ReSharper disable once UnusedMember.Global
    public UlearnUnauthorizedException(string message) : base(message) { }

    public UlearnUnauthorizedException(string message, Exception innerException) : base(message, innerException) { }
}
