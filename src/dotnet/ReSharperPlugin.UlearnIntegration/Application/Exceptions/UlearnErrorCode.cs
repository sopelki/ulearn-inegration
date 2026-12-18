namespace ReSharperPlugin.UlearnIntegration.Application.Exceptions;

public static class UlearnErrorCode
{
    public const string Unauthorized = "unauthorized";
    public const string NetworkUnavailable = "network_unavailable";
    public const string Timeout = "timeout";
    public const string InvalidContext = "invalid_context";
    public const string SolutionFileNotFound = "solution_file_not_found";
    public const string SolutionFileAmbiguous = "solution_file_ambiguous";
    public const string SolutionFileEmpty = "solution_file_empty";
    public const string InvalidRequest = "invalid_request";
    public const string InvalidCredentials = "invalid_credentials";
    public const string InvalidApiResponse = "invalid_api_response";
    public const string ServerError = "server_error";
    public const string Unknown = "unknown";
    public const string SolutionFileReadFailed = "solution_file_read_failed";
    public const string RateLimited = "rate_limited";
}