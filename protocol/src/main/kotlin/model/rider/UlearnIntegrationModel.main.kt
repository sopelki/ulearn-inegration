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
    }
    
    private val SubmitResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("submission", SubmissionInfo.nullable)
    }
    
    private val SubmitRequest = structdef {
        field("courseId", string)
        field("slideId", string)
    }
    
    private val PracticeRequest = structdef {
        field("refresh", bool)
    }
    
    private val PracticeResponse = structdef {
        field("isSuccess", bool)
        field("message", string)
        field("practice", PracticeInfo.nullable)
    }

    init {
        call("login", LoginRequest, LoginResponse)
        call("logout", void, void)
        call("getPractice", PracticeRequest, PracticeResponse)
        call("submitSolution", SubmitRequest, SubmitResponse)
        property("currentUser", UserInfo.nullable)
    }
}