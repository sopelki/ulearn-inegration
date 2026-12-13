using System;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application.Parts;
using JetBrains.ProjectModel;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Interfaces;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Domain.Models;

namespace ReSharperPlugin.UlearnIntegration.Application.Submission;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadUnsafe)]
public class SubmissionService(
    PracticeService practiceService,
    ISolutionFileProvider fileProvider,
    ISubmissionApiClient submissionApiClient)
{
    private int isSending;
    private const string RightAnswer = "RightAnswer";

    public async Task<SubmissionResult> SubmitAsync(string expectedCourseId, string expectedSlideId,
        string solutionFilePath = null, CancellationToken ct = default)
    {
        if (Interlocked.Exchange(ref isSending, 1) == 1)
            throw new UlearnException("Предыдущая отправка ещё выполняется.");

        try
        {
            var practice = await practiceService.GetPracticeAsync(ct)
                           ?? throw new UlearnException("В этом solution нет файла .ulearn с выбранной практикой.");

            if (practice.CourseId != expectedCourseId
                || !string.Equals(practice.Id, expectedSlideId, StringComparison.OrdinalIgnoreCase))
            {
                throw new UlearnException(
                    "Выбранная практика изменилась. Обновите вкладку и отправьте решение ещё раз.");
            }

            if (string.IsNullOrEmpty(practice.SolutionFileName))
            {
                throw new UlearnException(
                    "Не удалось определить файл для отправки: на слайде нет задачи или нестандартная заглушка.");
            }

            var useManual = !string.IsNullOrWhiteSpace(solutionFilePath);

            if (!useManual && string.IsNullOrEmpty(practice.SolutionFileName))
            {
                throw new UlearnException(
                    "Не удалось определить файл для отправки: на слайде нет задачи или нестандартная заглушка. " +
                    "Выберите файл вручную.");
            }

            var solution = useManual
                ? fileProvider.ReadSolutionFileByPath(solutionFilePath)
                : fileProvider.ReadSolutionFile(practice.SolutionFileName);

            var dto = await submissionApiClient.SubmitAsync(practice.CourseId, practice.Id, solution, ct);

            var isRight = ParseVerdict(dto.Result);
            var checkingResult = string.IsNullOrWhiteSpace(dto.Result) ? null : dto.Result;
            return new SubmissionResult(dto.Message, dto.Score, dto.WaitingForManualChecking,
                isRight,
                isRight == false ? dto.Output : null, checkingResult);
        }
        finally
        {
            Volatile.Write(ref isSending, 0);
        }
    }

    private static bool? ParseVerdict(string result)
    {
        if (string.IsNullOrWhiteSpace(result))
            return null;

        return string.Equals(result, RightAnswer, StringComparison.OrdinalIgnoreCase);
    }
}