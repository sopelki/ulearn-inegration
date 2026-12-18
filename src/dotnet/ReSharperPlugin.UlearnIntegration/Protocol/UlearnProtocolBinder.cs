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

        model.Login.Set((lt, request) => RunAsync(lt,
            ct => LoginAsync(request, ct),
            msg => new LoginResponse(false, msg)));

        model.Logout.Set((_, _) => LogoutAsync());

        model.GetPractice.Set((lt, request) =>
        {
            log.Info($"getPractice: endpoint called, refresh={request.Refresh}");
            return RunAsync(lt,
                ct => GetPracticeAsync(request, ct),
                msg => new PracticeResponse(false, msg, null));
        });

        model.SubmitSolution.Set((lt, request) => RunAsync(lt,
            ct => SubmitAsync(request, ct),
            msg => new SubmitResponse(false, msg, null)));

        model.GetComments.Set((lt, request) => RunAsync(lt,
            ct => GetCommentsAsync(request, ct),
            msg => new SlideCommentsResponse(false, msg, [], 0)));

        model.GetReviews.Set((lt, _) => RunAsync(lt,
            GetReviewsAsync,
            msg => new ReviewsResponse(false, msg, [], null)));

        model.ReplyToReview.Set((lt, request) => RunAsync(lt,
            ct => ReplyToReviewAsync(request, ct),
            msg => new ReviewReplyResponse(false, msg)));

        model.ReplyToComment.Set((lt, request) => RunAsync(lt,
            ct => ReplyToCommentAsync(request, ct),
            msg => new CommentReplyResponse(false, msg)));

        model.AddComment.Set((lt, request) => RunAsync(lt,
            ct => AddCommentAsync(request, ct),
            msg => new AddCommentResponse(false, msg)));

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
        Func<string, TResponse> onError)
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
            log.Warn(ex, "Ulearn request failed");
            return onError(ex.Message);
        }
    }

    private async Task<LoginResponse> LoginAsync(LoginRequest request, CancellationToken ct)
    {
        var profile = await authService.LoginAsync(request.Login, request.Password, ct);
        Interlocked.Increment(ref sessionVersion);
        SetCurrentUser(profile.ToUserInfo());
        return new LoginResponse(true, "Успешный вход");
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
            ? new PracticeResponse(true, "В этом solution нет файла .ulearn с выбранной практикой.", null)
            : new PracticeResponse(true, "", practice.ToPracticeInfo());

        log.Info("getPractice: response built");
        return response;
    }

    private async Task<SubmitResponse> SubmitAsync(SubmitRequest request, CancellationToken ct)
    {
        var result =
            await submissionService.SubmitAsync(request.CourseId, request.SlideId, request.SolutionFilePath, ct);
        return new SubmitResponse(true, "", result.ToSubmissionInfo());
    }

    private async Task<SlideCommentsResponse> GetCommentsAsync(SlideCommentsRequest request, CancellationToken ct)
    {
        var page = await commentsService.GetCommentsAsync(request.Offset, request.Count, ct);
        if (page == null)
            return new SlideCommentsResponse(true, "В этом solution нет файла .ulearn с выбранной практикой.", [], 0);

        return new SlideCommentsResponse(true, "", [.. page.Comments.Select(c => c.ToCommentInfo())],
            page.TotalCount);
    }

    private async Task<ReviewsResponse> GetReviewsAsync(CancellationToken ct)
    {
        var history = await reviewService.GetHistoryAsync(ct);
        return history == null
            ? new ReviewsResponse(true, "В этом solution нет файла .ulearn с выбранной практикой.", [], null)
            : history.ToReviewsResponse();
    }

    private async Task<ReviewReplyResponse> ReplyToReviewAsync(ReviewReplyRequest request, CancellationToken ct)
    {
        await reviewService.ReplyAsync(request.ReviewId, request.Text, ct);
        return new ReviewReplyResponse(true, "");
    }

    private async Task<CommentReplyResponse> ReplyToCommentAsync(CommentReplyRequest request, CancellationToken ct)
    {
        await commentsService.ReplyAsync(request.ParentCommentId, request.Text, ct);
        return new CommentReplyResponse(true, "");
    }

    private async Task<AddCommentResponse> AddCommentAsync(AddCommentRequest request, CancellationToken ct)
    {
        await commentsService.AddAsync(request.Text, ct);
        return new AddCommentResponse(true, "");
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