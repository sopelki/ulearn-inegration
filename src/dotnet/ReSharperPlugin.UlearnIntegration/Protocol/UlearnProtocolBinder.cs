using System;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using JetBrains.Application.Parts;
using JetBrains.Application.Threading;
using JetBrains.Lifetimes;
using JetBrains.ProjectModel;
using JetBrains.Rd.Tasks;
using JetBrains.ReSharper.Feature.Services.Protocol;
using JetBrains.Rider.Model;
using JetBrains.Diagnostics;
using ReSharperPlugin.UlearnIntegration.Application.Comments;
using ReSharperPlugin.UlearnIntegration.Application.Exceptions;
using ReSharperPlugin.UlearnIntegration.Application.Practices;
using ReSharperPlugin.UlearnIntegration.Application.Review;
using ReSharperPlugin.UlearnIntegration.Application.Submission;
using Unit = JetBrains.Core.Unit;

namespace ReSharperPlugin.UlearnIntegration.Protocol;

[SolutionComponent(Instantiation.ContainerAsyncAnyThreadUnsafe)]
public class UlearnProtocolBinder
{
    public UlearnProtocolBinder(
        ISolution solution,
        Lifetime lifetime,
        IShellLocks locks,
        AuthService authService,
        PracticeService practiceService,
        SubmissionService submissionService,
        CommentsService commentsService,
        ReviewService reviewService)
    {
        this.lifetime = lifetime;
        this.locks = locks;
        this.authService = authService;
        this.practiceService = practiceService;
        this.submissionService = submissionService;
        this.commentsService = commentsService;
        this.reviewService = reviewService;
        
        log.Info($"UlearnProtocolBinder: ctor start, version {typeof(UlearnProtocolBinder).Assembly.GetName().Version}");

        model = solution.GetProtocolSolution().GetUlearnModel();

        model.Login.Set((lt, request) => RunAsync(
            lt,
            ct => LoginAsync(request, ct),
            error => new LoginResponse(
                false,
                error.Message,
                error)));
        
        model.Logout.Set((_, _) => LogoutAsync());

        model.GetPractice.Set((lt, request) =>
        {
            log.Info($"getPractice: endpoint called, refresh={request.Refresh}");

            return RunAsync(
                lt,
                ct => GetPracticeAsync(request, ct),
                error => new PracticeResponse(
                    false,
                    error.Message,
                    null,
                    error));
        });

        model.SubmitSolution.Set((lt, request) => RunAsync(
            lt,
            ct => SubmitAsync(request, ct),
            error => new SubmitResponse(
                false,
                error.Message,
                null,
                error)));

        model.GetComments.Set((lt, request) => RunAsync(
            lt,
            ct => GetCommentsAsync(request, ct),
            error => new SlideCommentsResponse(
                false,
                error.Message,
                [],
                0,
                error)));

        model.GetReviews.Set((lt, _) => RunAsync(
            lt,
            GetReviewsAsync,
            error => new ReviewsResponse(
                false,
                error.Message,
                [],
                null,
                error)));

        model.ReplyToReview.Set((lt, request) => RunAsync(
            lt,
            ct => ReplyToReviewAsync(request, ct),
            error => new ReviewReplyResponse(
                false,
                error.Message,
                error)));

        model.ReplyToComment.Set((lt, request) => RunAsync(
            lt,
            ct => ReplyToCommentAsync(request, ct),
            error => new CommentReplyResponse(
                false,
                error.Message,
                error)));

        model.AddComment.Set((lt, request) => RunAsync(
            lt,
            ct => AddCommentAsync(request, ct),
            error => new AddCommentResponse(
                false,
                error.Message,
                error)));

        _ = RestoreSessionAsync();
    }


    private readonly CommentsService commentsService;
    private readonly ReviewService reviewService;
    private readonly Lifetime lifetime;
    private readonly IShellLocks locks;
    private readonly UlearnModel model;
    private readonly PracticeService practiceService;
    private readonly SubmissionService submissionService;
    private readonly AuthService authService;

    private static readonly ILog log = Log.GetLog<UlearnProtocolBinder>();

    private int sessionVersion;

    private static async Task<TResponse> RunAsync<TResponse>(
        Lifetime reqLifetime,
        Func<CancellationToken, Task<TResponse>> action,
        Func<OperationError, TResponse> onError)
    {
        try
        {
            var result = await action(reqLifetime.ToCancellationToken());
            log.Info($"Ulearn request completed: {typeof(TResponse).Name}");
            return result;
        }
        catch (OperationCanceledException)
        {
            log.Warn("Ulearn request cancelled");
            throw;
        }
        catch (Exception ex)
        {
            var error = OperationErrorMapper.ToOperationError(ex);

            if (error.Code == UlearnErrorCode.Unknown)
            {
                log.Warn(ex, "Unexpected error in Ulearn RPC request");
            }
            else
            {
                log.Warn(ex, $"Ulearn request failed: {error.Code}");
            }

            return onError(error);
        }
    }

    private async Task<LoginResponse> LoginAsync(LoginRequest request, CancellationToken ct)
    {
        var profile = await authService.LoginAsync(request.Login, request.Password, ct);
        Interlocked.Increment(ref sessionVersion);
        SetCurrentUser(profile.ToUserInfo());
        return new LoginResponse(true, "Успешный вход", null);
    }

    private async Task<Unit> LogoutAsync()
    {
        Interlocked.Increment(ref sessionVersion);
        await authService.LogoutAsync(lifetime.ToCancellationToken());
        SetCurrentUser(null);
        return Unit.Instance;
    }

    private async Task<PracticeResponse> GetPracticeAsync(PracticeRequest request, CancellationToken ct)
    {
        log.Info("getPractice: handler enter");

        var practice = request.Refresh
            ? await practiceService.RefreshPracticeAsync(ct)
            : await practiceService.GetPracticeAsync(ct);

        log.Info($"getPractice: service returned, practice is {(practice == null ? "null" : "not null")}");

        var response = practice == null
            ? new PracticeResponse(
                true,
                "В этом solution нет файла .ulearn с выбранной практикой.",
                null,
                null)
            : new PracticeResponse(
                true,
                "",
                practice.ToPracticeInfo(),
                null);

        log.Info("getPractice: response built");
        return response;
    }

    private async Task<SubmitResponse> SubmitAsync(SubmitRequest request, CancellationToken ct)
    {
        var result =
            await submissionService.SubmitAsync(request.CourseId, request.SlideId, request.SolutionFilePath, ct);
        return new SubmitResponse(
            true,
            "",
            result.ToSubmissionInfo(),
            null);
    }

    private async Task<SlideCommentsResponse> GetCommentsAsync(SlideCommentsRequest request, CancellationToken ct)
    {
        var page = await commentsService.GetCommentsAsync(request.Offset, request.Count, ct);
        if (page == null)
        {
            return new SlideCommentsResponse(
                true,
                "В этом solution нет файла .ulearn с выбранной практикой.",
                [],
                0,
                null);
        }

        return new SlideCommentsResponse(
            true,
            "",
            [.. page.Comments.Select(c => c.ToCommentInfo())],
            page.TotalCount,
            null);
    }

    private async Task<ReviewsResponse> GetReviewsAsync(CancellationToken ct)
    {
        var history = await reviewService.GetHistoryAsync(ct);
        return history == null
            ? new ReviewsResponse(
                true,
                "В этом solution нет файла .ulearn с выбранной практикой.",
                [],
                null,
                null)
            : history.ToReviewsResponse();
    }

    private async Task<ReviewReplyResponse> ReplyToReviewAsync(ReviewReplyRequest request, CancellationToken ct)
    {
        await reviewService.ReplyAsync(request.ReviewId, request.Text, ct);
        return new ReviewReplyResponse(true, "", null);
    }

    private async Task<CommentReplyResponse> ReplyToCommentAsync(CommentReplyRequest request, CancellationToken ct)
    {
        await commentsService.ReplyAsync(request.ParentCommentId, request.Text, ct);
        return new CommentReplyResponse(true, "", null);

    }

    private async Task<AddCommentResponse> AddCommentAsync(AddCommentRequest request, CancellationToken ct)
    {
        await commentsService.AddAsync(request.Text, ct);
        return new AddCommentResponse(true, "", null);
    }

    private async Task RestoreSessionAsync()
    {
        var version = Volatile.Read(ref sessionVersion);

        try
        {
            var profile = await authService.TryRestoreAsync(lifetime.ToCancellationToken());

            if (profile != null && version == Volatile.Read(ref sessionVersion))
                SetCurrentUser(profile.ToUserInfo());
        }
        catch (OperationCanceledException) { }
        catch (Exception)
        {
            // ignored
        }
    }

    private void SetCurrentUser(UserInfo user) =>
        locks.ExecuteOrQueue(lifetime, "Ulearn.SetUser", () => { model.CurrentUser.Value = user; });
}