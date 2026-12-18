package model.rider

import com.jetbrains.rd.generator.nova.*
import com.jetbrains.rd.generator.nova.PredefinedType.*
import com.jetbrains.rider.model.nova.ide.SolutionModel

@Suppress("unused")
object UlearnModel : Ext(SolutionModel.Solution) {

    private val OperationError = structdef {
        field("code", string)
        field("message", string)
    }

    val LoginRequest = structdef {
        field("login", string)
        field("password", string)
    }

    val LoginResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("error", OperationError.nullable)
    }

    private val UserInfo = structdef {
        field("id", string)
        field("visibleName", string)
        field("avatarUrl", string.nullable)
    }
    
    private val PracticeInfo = structdef {
        field("id", string)
        field("title", string)
        field("courseId", string)
        field("html", string)
        field("hints", array(string))
        field("solutionFileName", string.nullable)
        field("maxScore", int)
        field("score", int.nullable)
    }
    
    private val SubmissionInfo = structdef {
        field("message", string)
        field("score", int)
        field("waitingForManualChecking", bool)
        field("isRightAnswer", bool.nullable)
        field("output", string.nullable)
        field("checkingResult", string.nullable)
        field("botReviewsCount", int)
    }
    
    private val SubmitResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("submission", SubmissionInfo.nullable)
        field("error", OperationError.nullable)
    }

    private val SubmitRequest = structdef {
        field("courseId", string)
        field("slideId", string)
        field("solutionFilePath", string.nullable)
    }
    
    private val PracticeRequest = structdef {
        field("refresh", bool)
    }
    
    private val PracticeResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("practice", PracticeInfo.nullable)
        field("error", OperationError.nullable)
    }

    private val SlideCommentReplyInfo = structdef {
        field("id", int)
        field("authorName", string)
        field("authorAvatarUrl", string.nullable)
        field("html", string)
        field("publishTime", string)
        field("likesCount", int)
    }

    private val SlideCommentInfo = structdef {
        field("id", int)
        field("authorName", string)
        field("authorAvatarUrl", string.nullable)
        field("html", string)
        field("publishTime", string)
        field("likesCount", int)
        field("isPinned", bool)
        field("replies", array(SlideCommentReplyInfo))
    }

    private val SlideCommentsRequest = structdef {
        field("offset", int)
        field("count", int)
    }

    private val SlideCommentsResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("comments", array(SlideCommentInfo))
        field("totalCount", int)
        field("error", OperationError.nullable)
    }
    
    private val AuthorInfo = structdef {
        field("firstName", string)
        field("lastName", string)
        field("visibleName", string)
        field("avatarUrl", string.nullable)
    }

    private val ResponseComment = structdef {
        field("text", string)
        field("renderedText", string)
        field("publishTime", string)
        field("author", AuthorInfo)
    }

    private val ReviewComment = structdef {
        field("id", int)
        field("author", AuthorInfo.nullable)
        field("startLine", int)
        field("startPosition", int)
        field("finishLine", int)
        field("finishPosition", int)
        field("codeFragment", string)
        field("renderedComment", string)
        field("text", string)
        field("addingTime", string)
        field("comments", array(ResponseComment))
    }

    private val SubmissionVersion = structdef {
        field("id", long)
        field("title", string)
        field("code", string)
        field("reviews", array(ReviewComment))
    }

    private val ReviewsResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("submissions", array(SubmissionVersion))
        field("solutionFilePath", string.nullable)
        field("error", OperationError.nullable)
    }

    private val ReviewReplyRequest = structdef {
        field("reviewId", int)
        field("text", string)
    }

    private val ReviewReplyResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("error", OperationError.nullable)
    }

    private val CommentReplyRequest = structdef {
        field("parentCommentId", int)
        field("text", string)
    }

    private val CommentReplyResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("error", OperationError.nullable)
    }

    private val AddCommentRequest = structdef {
        field("text", string)
    }

    private val AddCommentResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("error", OperationError.nullable)
    }

    init {
        call("login", LoginRequest, LoginResponse)
        call("logout", void, void)
        call("getPractice", PracticeRequest, PracticeResponse)
        call("submitSolution", SubmitRequest, SubmitResponse)
        call("getComments", SlideCommentsRequest, SlideCommentsResponse)
        call("getReviews", void, ReviewsResponse)
        call("replyToReview", ReviewReplyRequest, ReviewReplyResponse)
        call("replyToComment", CommentReplyRequest, CommentReplyResponse)
        call("addComment", AddCommentRequest, AddCommentResponse)
        property("currentUser", UserInfo.nullable)
    }
}