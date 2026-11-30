using System.Threading;
using System.Threading.Tasks;
using ReSharperPlugin.UlearnIntegration.Application.Submission;

namespace ReSharperPlugin.UlearnIntegration.Application.Interfaces;

public interface ISubmissionApiClient
{
    Task<SubmissionDto> SubmitAsync(
        string courseId, string slideId, string solution, CancellationToken ct = default);
}