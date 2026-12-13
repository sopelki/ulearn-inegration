package model.rider

import com.jetbrains.rd.generator.nova.*
import com.jetbrains.rd.generator.nova.PredefinedType.*
import com.jetbrains.rider.model.nova.ide.SolutionModel

@Suppress("unused")
object UlearnModel : Ext(SolutionModel.Solution) {

    // Входящие данные
    val LoginRequest = structdef {
        field("login", string)
        field("password", string)
    }

    // Ответ бэкенда
    val LoginResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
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
        field("score", int)
    }
    
    private val SubmissionInfo = structdef {
        field("message", string)
        field("score", int)
        field("waitingForManualChecking", bool)
        field("isRightAnswer", bool.nullable)
        field("output", string.nullable)
        field("checkingResult", string.nullable)
    }
    
    private val SubmitResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("submission", SubmissionInfo.nullable)
    }

    private val SubmitRequest = structdef {
        field("courseId", string)
        field("slideId", string)
        field("solutionFilePath", string.nullable)   // относительный путь от корня solution; null — авто
    }
    
    private val PracticeRequest = structdef {
        field("refresh", bool)
    }
    
    private val PracticeResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("practice", PracticeInfo.nullable)
    }

    // Комментарии под слайдом. Ответ на комментарий - отдельная структура без вложенных ответов
    // (на Ulearn всего два уровня).
    private val SlideCommentReplyInfo = structdef {
        field("id", int)
        field("authorName", string)
        field("authorAvatarUrl", string.nullable)   // null, если аватарки нет
        field("html", string)
        field("publishTime", string)   // уже отформатировано на бэкенде, "" если неизвестно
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
    }
    
    // Ревью посылки (комментарии к участкам кода)
    private val AuthorInfo = structdef {
        field("firstName", string)
        field("lastName", string)
        field("visibleName", string)
        field("avatarUrl", string.nullable)   // сервер присылает null, если аватарки нет
    }

    private val ResponseComment = structdef {
        field("text", string)
        field("renderedText", string)
        field("publishTime", string)
        field("author", AuthorInfo)
    }

    private val ReviewComment = structdef {
        field("id", int)
        field("author", AuthorInfo.nullable)   // null: замечание автоматической проверки
        field("startLine", int)                // строки и позиции с нуля, как на сервере
        field("startPosition", int)
        field("finishLine", int)
        field("finishPosition", int)
        field("codeFragment", string)          // участок кода посылки, к которому относится замечание
        field("renderedComment", string)
        field("addingTime", string)            // "" если неизвестно
        field("comments", array(ResponseComment))
    }

    // Одна посылка (версия решения): её код и ревью к ней
    private val SubmissionVersion = structdef {
        field("id", long)
        field("title", string)                 // подпись для списка версий, как на сайте: "30 сентября 2025 в 09:45, 1 замечание"
        field("code", string)                  // код посылки, к нему относятся строки и позиции замечаний
        field("reviews", array(ReviewComment))
    }

    private val ReviewsResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("submissions", array(SubmissionVersion))   // от новых к старым
        field("solutionFilePath", string.nullable)       // файл решения в solution, рядом с ним показываем код посылки
    }

    // Ответ на замечание ревью
    private val ReviewReplyRequest = structdef {
        field("reviewId", int)
        field("text", string)
    }

    private val ReviewReplyResponse = structdef {
        field("isSuccess", bool)
        field("message", string)   // текст ошибки, если не вышло
    }

    // Ответ на комментарий под практикой
    private val CommentReplyRequest = structdef {
        field("parentCommentId", int)
        field("text", string)
    }

    private val CommentReplyResponse = structdef {
        field("isSuccess", bool)
        field("message", string)   // текст ошибки, если не вышло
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
        property("currentUser", UserInfo.nullable)
    }
}