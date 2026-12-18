@file:Suppress("EXPERIMENTAL_API_USAGE","EXPERIMENTAL_UNSIGNED_LITERALS","PackageDirectoryMismatch","UnusedImport","unused","LocalVariableName","CanBeVal","PropertyName","EnumEntryName","ClassName","ObjectPropertyName","UnnecessaryVariable","SpellCheckingInspection")
package com.jetbrains.rd.ide.model

import com.jetbrains.rd.framework.*
import com.jetbrains.rd.framework.base.*
import com.jetbrains.rd.framework.impl.*

import com.jetbrains.rd.util.lifetime.*
import com.jetbrains.rd.util.reactive.*
import com.jetbrains.rd.util.string.*
import com.jetbrains.rd.util.*
import kotlin.time.Duration
import kotlin.reflect.KClass
import kotlin.jvm.JvmStatic



/**
 * #### Generated from [UlearnIntegrationModel.main.kt:7]
 */
class UlearnModel private constructor(
    private val _login: RdCall<LoginRequest, LoginResponse>,
    private val _logout: RdCall<Unit, Unit>,
    private val _getPractice: RdCall<PracticeRequest, PracticeResponse>,
    private val _submitSolution: RdCall<SubmitRequest, SubmitResponse>,
    private val _getComments: RdCall<SlideCommentsRequest, SlideCommentsResponse>,
    private val _getReviews: RdCall<Unit, ReviewsResponse>,
    private val _replyToReview: RdCall<ReviewReplyRequest, ReviewReplyResponse>,
    private val _replyToComment: RdCall<CommentReplyRequest, CommentReplyResponse>,
    private val _addComment: RdCall<AddCommentRequest, AddCommentResponse>,
    private val _currentUser: RdProperty<UserInfo?>
) : RdExtBase() {
    //companion
    
    companion object : ISerializersOwner {
        
        override fun registerSerializersCore(serializers: ISerializers)  {
            val classLoader = javaClass.classLoader
            serializers.register(LazyCompanionMarshaller(RdId(2646037310331093972), classLoader, "com.jetbrains.rd.ide.model.OperationError"))
            serializers.register(LazyCompanionMarshaller(RdId(-1456312260941647207), classLoader, "com.jetbrains.rd.ide.model.LoginRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(-8252191941719026313), classLoader, "com.jetbrains.rd.ide.model.LoginResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(18648563943500), classLoader, "com.jetbrains.rd.ide.model.UserInfo"))
            serializers.register(LazyCompanionMarshaller(RdId(-1352383038155647940), classLoader, "com.jetbrains.rd.ide.model.PracticeInfo"))
            serializers.register(LazyCompanionMarshaller(RdId(-6506040661374780147), classLoader, "com.jetbrains.rd.ide.model.SubmissionInfo"))
            serializers.register(LazyCompanionMarshaller(RdId(-6506040719832526996), classLoader, "com.jetbrains.rd.ide.model.SubmitResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(-2590097323055602172), classLoader, "com.jetbrains.rd.ide.model.SubmitRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(-1154032705506742207), classLoader, "com.jetbrains.rd.ide.model.PracticeRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(1118474276763028687), classLoader, "com.jetbrains.rd.ide.model.PracticeResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(6717729243019377815), classLoader, "com.jetbrains.rd.ide.model.SlideCommentReplyInfo"))
            serializers.register(LazyCompanionMarshaller(RdId(-6833604491569668241), classLoader, "com.jetbrains.rd.ide.model.SlideCommentInfo"))
            serializers.register(LazyCompanionMarshaller(RdId(4382095657162211517), classLoader, "com.jetbrains.rd.ide.model.SlideCommentsRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(6717756856114629587), classLoader, "com.jetbrains.rd.ide.model.SlideCommentsResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(17394588193480012), classLoader, "com.jetbrains.rd.ide.model.AuthorInfo"))
            serializers.register(LazyCompanionMarshaller(RdId(-7675084997780601269), classLoader, "com.jetbrains.rd.ide.model.ResponseComment"))
            serializers.register(LazyCompanionMarshaller(RdId(-3768012271992159596), classLoader, "com.jetbrains.rd.ide.model.ReviewComment"))
            serializers.register(LazyCompanionMarshaller(RdId(-1517360538525338599), classLoader, "com.jetbrains.rd.ide.model.SubmissionVersion"))
            serializers.register(LazyCompanionMarshaller(RdId(-5497914803407335191), classLoader, "com.jetbrains.rd.ide.model.ReviewsResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(-561899553719107280), classLoader, "com.jetbrains.rd.ide.model.ReviewReplyRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(1027857908470159808), classLoader, "com.jetbrains.rd.ide.model.ReviewReplyResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(5356834676136646961), classLoader, "com.jetbrains.rd.ide.model.CommentReplyRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(41178296903025119), classLoader, "com.jetbrains.rd.ide.model.CommentReplyResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(6605987872341598814), classLoader, "com.jetbrains.rd.ide.model.AddCommentRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(1871439231837429330), classLoader, "com.jetbrains.rd.ide.model.AddCommentResponse"))
        }
        
        
        
        
        private val __UserInfoNullableSerializer = UserInfo.nullable()
        
        const val serializationHash = 4294101690112106359L
        
    }
    override val serializersOwner: ISerializersOwner get() = UlearnModel
    override val serializationHash: Long get() = UlearnModel.serializationHash
    
    //fields
    val login: IRdCall<LoginRequest, LoginResponse> get() = _login
    val logout: IRdCall<Unit, Unit> get() = _logout
    val getPractice: IRdCall<PracticeRequest, PracticeResponse> get() = _getPractice
    val submitSolution: IRdCall<SubmitRequest, SubmitResponse> get() = _submitSolution
    val getComments: IRdCall<SlideCommentsRequest, SlideCommentsResponse> get() = _getComments
    val getReviews: IRdCall<Unit, ReviewsResponse> get() = _getReviews
    val replyToReview: IRdCall<ReviewReplyRequest, ReviewReplyResponse> get() = _replyToReview
    val replyToComment: IRdCall<CommentReplyRequest, CommentReplyResponse> get() = _replyToComment
    val addComment: IRdCall<AddCommentRequest, AddCommentResponse> get() = _addComment
    val currentUser: IProperty<UserInfo?> get() = _currentUser
    //methods
    //initializer
    init {
        _currentUser.optimizeNested = true
    }
    
    init {
        bindableChildren.add("login" to _login)
        bindableChildren.add("logout" to _logout)
        bindableChildren.add("getPractice" to _getPractice)
        bindableChildren.add("submitSolution" to _submitSolution)
        bindableChildren.add("getComments" to _getComments)
        bindableChildren.add("getReviews" to _getReviews)
        bindableChildren.add("replyToReview" to _replyToReview)
        bindableChildren.add("replyToComment" to _replyToComment)
        bindableChildren.add("addComment" to _addComment)
        bindableChildren.add("currentUser" to _currentUser)
    }
    
    //secondary constructor
    internal constructor(
    ) : this(
        RdCall<LoginRequest, LoginResponse>(LoginRequest, LoginResponse),
        RdCall<Unit, Unit>(FrameworkMarshallers.Void, FrameworkMarshallers.Void),
        RdCall<PracticeRequest, PracticeResponse>(PracticeRequest, PracticeResponse),
        RdCall<SubmitRequest, SubmitResponse>(SubmitRequest, SubmitResponse),
        RdCall<SlideCommentsRequest, SlideCommentsResponse>(SlideCommentsRequest, SlideCommentsResponse),
        RdCall<Unit, ReviewsResponse>(FrameworkMarshallers.Void, ReviewsResponse),
        RdCall<ReviewReplyRequest, ReviewReplyResponse>(ReviewReplyRequest, ReviewReplyResponse),
        RdCall<CommentReplyRequest, CommentReplyResponse>(CommentReplyRequest, CommentReplyResponse),
        RdCall<AddCommentRequest, AddCommentResponse>(AddCommentRequest, AddCommentResponse),
        RdProperty<UserInfo?>(null, __UserInfoNullableSerializer)
    )
    
    //equals trait
    //hash code trait
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("UlearnModel (")
        printer.indent {
            print("login = "); _login.print(printer); println()
            print("logout = "); _logout.print(printer); println()
            print("getPractice = "); _getPractice.print(printer); println()
            print("submitSolution = "); _submitSolution.print(printer); println()
            print("getComments = "); _getComments.print(printer); println()
            print("getReviews = "); _getReviews.print(printer); println()
            print("replyToReview = "); _replyToReview.print(printer); println()
            print("replyToComment = "); _replyToComment.print(printer); println()
            print("addComment = "); _addComment.print(printer); println()
            print("currentUser = "); _currentUser.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    override fun deepClone(): UlearnModel   {
        return UlearnModel(
            _login.deepClonePolymorphic(),
            _logout.deepClonePolymorphic(),
            _getPractice.deepClonePolymorphic(),
            _submitSolution.deepClonePolymorphic(),
            _getComments.deepClonePolymorphic(),
            _getReviews.deepClonePolymorphic(),
            _replyToReview.deepClonePolymorphic(),
            _replyToComment.deepClonePolymorphic(),
            _addComment.deepClonePolymorphic(),
            _currentUser.deepClonePolymorphic()
        )
    }
    //contexts
    //threading
    override val extThreading: ExtThreadingKind get() = ExtThreadingKind.Default
}
val Solution.ulearnModel get() = getOrCreateExtension("ulearnModel", ::UlearnModel)



/**
 * #### Generated from [UlearnIntegrationModel.main.kt:175]
 */
data class AddCommentRequest (
    val text: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(text)
    }
    //companion
    
    companion object : IMarshaller<AddCommentRequest> {
        override val _type: KClass<AddCommentRequest> = AddCommentRequest::class
        override val id: RdId get() = RdId(6605987872341598814)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AddCommentRequest  {
            val text = buffer.readString()
            return AddCommentRequest(text)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AddCommentRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as AddCommentRequest
        
        if (text != other.text) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + text.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AddCommentRequest (")
        printer.indent {
            print("text = "); text.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:179]
 */
data class AddCommentResponse (
    val isSuccess: Boolean,
    val message: String,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<AddCommentResponse> {
        override val _type: KClass<AddCommentResponse> = AddCommentResponse::class
        override val id: RdId get() = RdId(1871439231837429330)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AddCommentResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return AddCommentResponse(isSuccess, message, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AddCommentResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as AddCommentResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AddCommentResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:110]
 */
data class AuthorInfo (
    val firstName: String,
    val lastName: String,
    val visibleName: String,
    val avatarUrl: String?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(firstName)
        buffer.writeString(lastName)
        buffer.writeString(visibleName)
        buffer.writeNullable(avatarUrl) { buffer.writeString(it) }
    }
    //companion
    
    companion object : IMarshaller<AuthorInfo> {
        override val _type: KClass<AuthorInfo> = AuthorInfo::class
        override val id: RdId get() = RdId(17394588193480012)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AuthorInfo  {
            val firstName = buffer.readString()
            val lastName = buffer.readString()
            val visibleName = buffer.readString()
            val avatarUrl = buffer.readNullable { buffer.readString() }
            return AuthorInfo(firstName, lastName, visibleName, avatarUrl)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AuthorInfo)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as AuthorInfo
        
        if (firstName != other.firstName) return false
        if (lastName != other.lastName) return false
        if (visibleName != other.visibleName) return false
        if (avatarUrl != other.avatarUrl) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + firstName.hashCode()
        __r = __r*31 + lastName.hashCode()
        __r = __r*31 + visibleName.hashCode()
        __r = __r*31 + if (avatarUrl != null) avatarUrl.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AuthorInfo (")
        printer.indent {
            print("firstName = "); firstName.print(printer); println()
            print("lastName = "); lastName.print(printer); println()
            print("visibleName = "); visibleName.print(printer); println()
            print("avatarUrl = "); avatarUrl.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:164]
 */
data class CommentReplyRequest (
    val parentCommentId: Int,
    val text: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeInt(parentCommentId)
        buffer.writeString(text)
    }
    //companion
    
    companion object : IMarshaller<CommentReplyRequest> {
        override val _type: KClass<CommentReplyRequest> = CommentReplyRequest::class
        override val id: RdId get() = RdId(5356834676136646961)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): CommentReplyRequest  {
            val parentCommentId = buffer.readInt()
            val text = buffer.readString()
            return CommentReplyRequest(parentCommentId, text)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: CommentReplyRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as CommentReplyRequest
        
        if (parentCommentId != other.parentCommentId) return false
        if (text != other.text) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + parentCommentId.hashCode()
        __r = __r*31 + text.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("CommentReplyRequest (")
        printer.indent {
            print("parentCommentId = "); parentCommentId.print(printer); println()
            print("text = "); text.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:169]
 */
data class CommentReplyResponse (
    val isSuccess: Boolean,
    val message: String,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<CommentReplyResponse> {
        override val _type: KClass<CommentReplyResponse> = CommentReplyResponse::class
        override val id: RdId get() = RdId(41178296903025119)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): CommentReplyResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return CommentReplyResponse(isSuccess, message, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: CommentReplyResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as CommentReplyResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("CommentReplyResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:15]
 */
data class LoginRequest (
    val login: String,
    val password: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(login)
        buffer.writeString(password)
    }
    //companion
    
    companion object : IMarshaller<LoginRequest> {
        override val _type: KClass<LoginRequest> = LoginRequest::class
        override val id: RdId get() = RdId(-1456312260941647207)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): LoginRequest  {
            val login = buffer.readString()
            val password = buffer.readString()
            return LoginRequest(login, password)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: LoginRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as LoginRequest
        
        if (login != other.login) return false
        if (password != other.password) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + login.hashCode()
        __r = __r*31 + password.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("LoginRequest (")
        printer.indent {
            print("login = "); login.print(printer); println()
            print("password = "); password.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:20]
 */
data class LoginResponse (
    val isSuccess: Boolean,
    val message: String,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<LoginResponse> {
        override val _type: KClass<LoginResponse> = LoginResponse::class
        override val id: RdId get() = RdId(-8252191941719026313)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): LoginResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return LoginResponse(isSuccess, message, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: LoginResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as LoginResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("LoginResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:10]
 */
data class OperationError (
    val code: String,
    val message: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(code)
        buffer.writeString(message)
    }
    //companion
    
    companion object : IMarshaller<OperationError> {
        override val _type: KClass<OperationError> = OperationError::class
        override val id: RdId get() = RdId(2646037310331093972)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): OperationError  {
            val code = buffer.readString()
            val message = buffer.readString()
            return OperationError(code, message)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: OperationError)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as OperationError
        
        if (code != other.code) return false
        if (message != other.message) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + code.hashCode()
        __r = __r*31 + message.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("OperationError (")
        printer.indent {
            print("code = "); code.print(printer); println()
            print("message = "); message.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:32]
 */
data class PracticeInfo (
    val id: String,
    val title: String,
    val courseId: String,
    val html: String,
    val hints: Array<String>,
    val solutionFileName: String?,
    val maxScore: Int,
    val score: Int?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(id)
        buffer.writeString(title)
        buffer.writeString(courseId)
        buffer.writeString(html)
        buffer.writeArray(hints) { buffer.writeString(it) }
        buffer.writeNullable(solutionFileName) { buffer.writeString(it) }
        buffer.writeInt(maxScore)
        buffer.writeNullable(score) { buffer.writeInt(it) }
    }
    //companion
    
    companion object : IMarshaller<PracticeInfo> {
        override val _type: KClass<PracticeInfo> = PracticeInfo::class
        override val id: RdId get() = RdId(-1352383038155647940)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): PracticeInfo  {
            val id = buffer.readString()
            val title = buffer.readString()
            val courseId = buffer.readString()
            val html = buffer.readString()
            val hints = buffer.readArray {buffer.readString()}
            val solutionFileName = buffer.readNullable { buffer.readString() }
            val maxScore = buffer.readInt()
            val score = buffer.readNullable { buffer.readInt() }
            return PracticeInfo(id, title, courseId, html, hints, solutionFileName, maxScore, score)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: PracticeInfo)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as PracticeInfo
        
        if (id != other.id) return false
        if (title != other.title) return false
        if (courseId != other.courseId) return false
        if (html != other.html) return false
        if (!(hints contentDeepEquals other.hints)) return false
        if (solutionFileName != other.solutionFileName) return false
        if (maxScore != other.maxScore) return false
        if (score != other.score) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + id.hashCode()
        __r = __r*31 + title.hashCode()
        __r = __r*31 + courseId.hashCode()
        __r = __r*31 + html.hashCode()
        __r = __r*31 + hints.contentDeepHashCode()
        __r = __r*31 + if (solutionFileName != null) solutionFileName.hashCode() else 0
        __r = __r*31 + maxScore.hashCode()
        __r = __r*31 + if (score != null) score.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("PracticeInfo (")
        printer.indent {
            print("id = "); id.print(printer); println()
            print("title = "); title.print(printer); println()
            print("courseId = "); courseId.print(printer); println()
            print("html = "); html.print(printer); println()
            print("hints = "); hints.print(printer); println()
            print("solutionFileName = "); solutionFileName.print(printer); println()
            print("maxScore = "); maxScore.print(printer); println()
            print("score = "); score.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:66]
 */
data class PracticeRequest (
    val refresh: Boolean
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(refresh)
    }
    //companion
    
    companion object : IMarshaller<PracticeRequest> {
        override val _type: KClass<PracticeRequest> = PracticeRequest::class
        override val id: RdId get() = RdId(-1154032705506742207)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): PracticeRequest  {
            val refresh = buffer.readBool()
            return PracticeRequest(refresh)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: PracticeRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as PracticeRequest
        
        if (refresh != other.refresh) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + refresh.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("PracticeRequest (")
        printer.indent {
            print("refresh = "); refresh.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:70]
 */
data class PracticeResponse (
    val isSuccess: Boolean,
    val message: String,
    val practice: PracticeInfo?,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeNullable(practice) { PracticeInfo.write(ctx, buffer, it) }
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<PracticeResponse> {
        override val _type: KClass<PracticeResponse> = PracticeResponse::class
        override val id: RdId get() = RdId(1118474276763028687)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): PracticeResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val practice = buffer.readNullable { PracticeInfo.read(ctx, buffer) }
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return PracticeResponse(isSuccess, message, practice, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: PracticeResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as PracticeResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (practice != other.practice) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + if (practice != null) practice.hashCode() else 0
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("PracticeResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("practice = "); practice.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:117]
 */
data class ResponseComment (
    val text: String,
    val renderedText: String,
    val publishTime: String,
    val author: AuthorInfo
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(text)
        buffer.writeString(renderedText)
        buffer.writeString(publishTime)
        AuthorInfo.write(ctx, buffer, author)
    }
    //companion
    
    companion object : IMarshaller<ResponseComment> {
        override val _type: KClass<ResponseComment> = ResponseComment::class
        override val id: RdId get() = RdId(-7675084997780601269)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ResponseComment  {
            val text = buffer.readString()
            val renderedText = buffer.readString()
            val publishTime = buffer.readString()
            val author = AuthorInfo.read(ctx, buffer)
            return ResponseComment(text, renderedText, publishTime, author)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ResponseComment)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ResponseComment
        
        if (text != other.text) return false
        if (renderedText != other.renderedText) return false
        if (publishTime != other.publishTime) return false
        if (author != other.author) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + text.hashCode()
        __r = __r*31 + renderedText.hashCode()
        __r = __r*31 + publishTime.hashCode()
        __r = __r*31 + author.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ResponseComment (")
        printer.indent {
            print("text = "); text.print(printer); println()
            print("renderedText = "); renderedText.print(printer); println()
            print("publishTime = "); publishTime.print(printer); println()
            print("author = "); author.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:124]
 */
data class ReviewComment (
    val id: Int,
    val author: AuthorInfo?,
    val startLine: Int,
    val startPosition: Int,
    val finishLine: Int,
    val finishPosition: Int,
    val codeFragment: String,
    val renderedComment: String,
    val text: String,
    val addingTime: String,
    val comments: Array<ResponseComment>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeInt(id)
        buffer.writeNullable(author) { AuthorInfo.write(ctx, buffer, it) }
        buffer.writeInt(startLine)
        buffer.writeInt(startPosition)
        buffer.writeInt(finishLine)
        buffer.writeInt(finishPosition)
        buffer.writeString(codeFragment)
        buffer.writeString(renderedComment)
        buffer.writeString(text)
        buffer.writeString(addingTime)
        buffer.writeArray(comments) { ResponseComment.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<ReviewComment> {
        override val _type: KClass<ReviewComment> = ReviewComment::class
        override val id: RdId get() = RdId(-3768012271992159596)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReviewComment  {
            val id = buffer.readInt()
            val author = buffer.readNullable { AuthorInfo.read(ctx, buffer) }
            val startLine = buffer.readInt()
            val startPosition = buffer.readInt()
            val finishLine = buffer.readInt()
            val finishPosition = buffer.readInt()
            val codeFragment = buffer.readString()
            val renderedComment = buffer.readString()
            val text = buffer.readString()
            val addingTime = buffer.readString()
            val comments = buffer.readArray {ResponseComment.read(ctx, buffer)}
            return ReviewComment(id, author, startLine, startPosition, finishLine, finishPosition, codeFragment, renderedComment, text, addingTime, comments)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReviewComment)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReviewComment
        
        if (id != other.id) return false
        if (author != other.author) return false
        if (startLine != other.startLine) return false
        if (startPosition != other.startPosition) return false
        if (finishLine != other.finishLine) return false
        if (finishPosition != other.finishPosition) return false
        if (codeFragment != other.codeFragment) return false
        if (renderedComment != other.renderedComment) return false
        if (text != other.text) return false
        if (addingTime != other.addingTime) return false
        if (!(comments contentDeepEquals other.comments)) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + id.hashCode()
        __r = __r*31 + if (author != null) author.hashCode() else 0
        __r = __r*31 + startLine.hashCode()
        __r = __r*31 + startPosition.hashCode()
        __r = __r*31 + finishLine.hashCode()
        __r = __r*31 + finishPosition.hashCode()
        __r = __r*31 + codeFragment.hashCode()
        __r = __r*31 + renderedComment.hashCode()
        __r = __r*31 + text.hashCode()
        __r = __r*31 + addingTime.hashCode()
        __r = __r*31 + comments.contentDeepHashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReviewComment (")
        printer.indent {
            print("id = "); id.print(printer); println()
            print("author = "); author.print(printer); println()
            print("startLine = "); startLine.print(printer); println()
            print("startPosition = "); startPosition.print(printer); println()
            print("finishLine = "); finishLine.print(printer); println()
            print("finishPosition = "); finishPosition.print(printer); println()
            print("codeFragment = "); codeFragment.print(printer); println()
            print("renderedComment = "); renderedComment.print(printer); println()
            print("text = "); text.print(printer); println()
            print("addingTime = "); addingTime.print(printer); println()
            print("comments = "); comments.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:153]
 */
data class ReviewReplyRequest (
    val reviewId: Int,
    val text: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeInt(reviewId)
        buffer.writeString(text)
    }
    //companion
    
    companion object : IMarshaller<ReviewReplyRequest> {
        override val _type: KClass<ReviewReplyRequest> = ReviewReplyRequest::class
        override val id: RdId get() = RdId(-561899553719107280)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReviewReplyRequest  {
            val reviewId = buffer.readInt()
            val text = buffer.readString()
            return ReviewReplyRequest(reviewId, text)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReviewReplyRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReviewReplyRequest
        
        if (reviewId != other.reviewId) return false
        if (text != other.text) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + reviewId.hashCode()
        __r = __r*31 + text.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReviewReplyRequest (")
        printer.indent {
            print("reviewId = "); reviewId.print(printer); println()
            print("text = "); text.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:158]
 */
data class ReviewReplyResponse (
    val isSuccess: Boolean,
    val message: String,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<ReviewReplyResponse> {
        override val _type: KClass<ReviewReplyResponse> = ReviewReplyResponse::class
        override val id: RdId get() = RdId(1027857908470159808)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReviewReplyResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return ReviewReplyResponse(isSuccess, message, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReviewReplyResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReviewReplyResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReviewReplyResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:145]
 */
data class ReviewsResponse (
    val isSuccess: Boolean,
    val message: String,
    val submissions: Array<SubmissionVersion>,
    val solutionFilePath: String?,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeArray(submissions) { SubmissionVersion.write(ctx, buffer, it) }
        buffer.writeNullable(solutionFilePath) { buffer.writeString(it) }
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<ReviewsResponse> {
        override val _type: KClass<ReviewsResponse> = ReviewsResponse::class
        override val id: RdId get() = RdId(-5497914803407335191)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReviewsResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val submissions = buffer.readArray {SubmissionVersion.read(ctx, buffer)}
            val solutionFilePath = buffer.readNullable { buffer.readString() }
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return ReviewsResponse(isSuccess, message, submissions, solutionFilePath, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReviewsResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReviewsResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (!(submissions contentDeepEquals other.submissions)) return false
        if (solutionFilePath != other.solutionFilePath) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + submissions.contentDeepHashCode()
        __r = __r*31 + if (solutionFilePath != null) solutionFilePath.hashCode() else 0
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReviewsResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("submissions = "); submissions.print(printer); println()
            print("solutionFilePath = "); solutionFilePath.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:86]
 */
data class SlideCommentInfo (
    val id: Int,
    val authorName: String,
    val authorAvatarUrl: String?,
    val html: String,
    val publishTime: String,
    val likesCount: Int,
    val isPinned: Boolean,
    val replies: Array<SlideCommentReplyInfo>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeInt(id)
        buffer.writeString(authorName)
        buffer.writeNullable(authorAvatarUrl) { buffer.writeString(it) }
        buffer.writeString(html)
        buffer.writeString(publishTime)
        buffer.writeInt(likesCount)
        buffer.writeBool(isPinned)
        buffer.writeArray(replies) { SlideCommentReplyInfo.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<SlideCommentInfo> {
        override val _type: KClass<SlideCommentInfo> = SlideCommentInfo::class
        override val id: RdId get() = RdId(-6833604491569668241)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SlideCommentInfo  {
            val id = buffer.readInt()
            val authorName = buffer.readString()
            val authorAvatarUrl = buffer.readNullable { buffer.readString() }
            val html = buffer.readString()
            val publishTime = buffer.readString()
            val likesCount = buffer.readInt()
            val isPinned = buffer.readBool()
            val replies = buffer.readArray {SlideCommentReplyInfo.read(ctx, buffer)}
            return SlideCommentInfo(id, authorName, authorAvatarUrl, html, publishTime, likesCount, isPinned, replies)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SlideCommentInfo)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SlideCommentInfo
        
        if (id != other.id) return false
        if (authorName != other.authorName) return false
        if (authorAvatarUrl != other.authorAvatarUrl) return false
        if (html != other.html) return false
        if (publishTime != other.publishTime) return false
        if (likesCount != other.likesCount) return false
        if (isPinned != other.isPinned) return false
        if (!(replies contentDeepEquals other.replies)) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + id.hashCode()
        __r = __r*31 + authorName.hashCode()
        __r = __r*31 + if (authorAvatarUrl != null) authorAvatarUrl.hashCode() else 0
        __r = __r*31 + html.hashCode()
        __r = __r*31 + publishTime.hashCode()
        __r = __r*31 + likesCount.hashCode()
        __r = __r*31 + isPinned.hashCode()
        __r = __r*31 + replies.contentDeepHashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SlideCommentInfo (")
        printer.indent {
            print("id = "); id.print(printer); println()
            print("authorName = "); authorName.print(printer); println()
            print("authorAvatarUrl = "); authorAvatarUrl.print(printer); println()
            print("html = "); html.print(printer); println()
            print("publishTime = "); publishTime.print(printer); println()
            print("likesCount = "); likesCount.print(printer); println()
            print("isPinned = "); isPinned.print(printer); println()
            print("replies = "); replies.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:77]
 */
data class SlideCommentReplyInfo (
    val id: Int,
    val authorName: String,
    val authorAvatarUrl: String?,
    val html: String,
    val publishTime: String,
    val likesCount: Int
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeInt(id)
        buffer.writeString(authorName)
        buffer.writeNullable(authorAvatarUrl) { buffer.writeString(it) }
        buffer.writeString(html)
        buffer.writeString(publishTime)
        buffer.writeInt(likesCount)
    }
    //companion
    
    companion object : IMarshaller<SlideCommentReplyInfo> {
        override val _type: KClass<SlideCommentReplyInfo> = SlideCommentReplyInfo::class
        override val id: RdId get() = RdId(6717729243019377815)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SlideCommentReplyInfo  {
            val id = buffer.readInt()
            val authorName = buffer.readString()
            val authorAvatarUrl = buffer.readNullable { buffer.readString() }
            val html = buffer.readString()
            val publishTime = buffer.readString()
            val likesCount = buffer.readInt()
            return SlideCommentReplyInfo(id, authorName, authorAvatarUrl, html, publishTime, likesCount)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SlideCommentReplyInfo)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SlideCommentReplyInfo
        
        if (id != other.id) return false
        if (authorName != other.authorName) return false
        if (authorAvatarUrl != other.authorAvatarUrl) return false
        if (html != other.html) return false
        if (publishTime != other.publishTime) return false
        if (likesCount != other.likesCount) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + id.hashCode()
        __r = __r*31 + authorName.hashCode()
        __r = __r*31 + if (authorAvatarUrl != null) authorAvatarUrl.hashCode() else 0
        __r = __r*31 + html.hashCode()
        __r = __r*31 + publishTime.hashCode()
        __r = __r*31 + likesCount.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SlideCommentReplyInfo (")
        printer.indent {
            print("id = "); id.print(printer); println()
            print("authorName = "); authorName.print(printer); println()
            print("authorAvatarUrl = "); authorAvatarUrl.print(printer); println()
            print("html = "); html.print(printer); println()
            print("publishTime = "); publishTime.print(printer); println()
            print("likesCount = "); likesCount.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:97]
 */
data class SlideCommentsRequest (
    val offset: Int,
    val count: Int
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeInt(offset)
        buffer.writeInt(count)
    }
    //companion
    
    companion object : IMarshaller<SlideCommentsRequest> {
        override val _type: KClass<SlideCommentsRequest> = SlideCommentsRequest::class
        override val id: RdId get() = RdId(4382095657162211517)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SlideCommentsRequest  {
            val offset = buffer.readInt()
            val count = buffer.readInt()
            return SlideCommentsRequest(offset, count)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SlideCommentsRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SlideCommentsRequest
        
        if (offset != other.offset) return false
        if (count != other.count) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + offset.hashCode()
        __r = __r*31 + count.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SlideCommentsRequest (")
        printer.indent {
            print("offset = "); offset.print(printer); println()
            print("count = "); count.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:102]
 */
data class SlideCommentsResponse (
    val isSuccess: Boolean,
    val message: String,
    val comments: Array<SlideCommentInfo>,
    val totalCount: Int,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeArray(comments) { SlideCommentInfo.write(ctx, buffer, it) }
        buffer.writeInt(totalCount)
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<SlideCommentsResponse> {
        override val _type: KClass<SlideCommentsResponse> = SlideCommentsResponse::class
        override val id: RdId get() = RdId(6717756856114629587)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SlideCommentsResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val comments = buffer.readArray {SlideCommentInfo.read(ctx, buffer)}
            val totalCount = buffer.readInt()
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return SlideCommentsResponse(isSuccess, message, comments, totalCount, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SlideCommentsResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SlideCommentsResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (!(comments contentDeepEquals other.comments)) return false
        if (totalCount != other.totalCount) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + comments.contentDeepHashCode()
        __r = __r*31 + totalCount.hashCode()
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SlideCommentsResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("comments = "); comments.print(printer); println()
            print("totalCount = "); totalCount.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:43]
 */
data class SubmissionInfo (
    val message: String,
    val score: Int,
    val waitingForManualChecking: Boolean,
    val isRightAnswer: Boolean?,
    val output: String?,
    val checkingResult: String?,
    val botReviewsCount: Int
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(message)
        buffer.writeInt(score)
        buffer.writeBool(waitingForManualChecking)
        buffer.writeNullable(isRightAnswer) { buffer.writeBool(it) }
        buffer.writeNullable(output) { buffer.writeString(it) }
        buffer.writeNullable(checkingResult) { buffer.writeString(it) }
        buffer.writeInt(botReviewsCount)
    }
    //companion
    
    companion object : IMarshaller<SubmissionInfo> {
        override val _type: KClass<SubmissionInfo> = SubmissionInfo::class
        override val id: RdId get() = RdId(-6506040661374780147)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SubmissionInfo  {
            val message = buffer.readString()
            val score = buffer.readInt()
            val waitingForManualChecking = buffer.readBool()
            val isRightAnswer = buffer.readNullable { buffer.readBool() }
            val output = buffer.readNullable { buffer.readString() }
            val checkingResult = buffer.readNullable { buffer.readString() }
            val botReviewsCount = buffer.readInt()
            return SubmissionInfo(message, score, waitingForManualChecking, isRightAnswer, output, checkingResult, botReviewsCount)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SubmissionInfo)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SubmissionInfo
        
        if (message != other.message) return false
        if (score != other.score) return false
        if (waitingForManualChecking != other.waitingForManualChecking) return false
        if (isRightAnswer != other.isRightAnswer) return false
        if (output != other.output) return false
        if (checkingResult != other.checkingResult) return false
        if (botReviewsCount != other.botReviewsCount) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + message.hashCode()
        __r = __r*31 + score.hashCode()
        __r = __r*31 + waitingForManualChecking.hashCode()
        __r = __r*31 + if (isRightAnswer != null) isRightAnswer.hashCode() else 0
        __r = __r*31 + if (output != null) output.hashCode() else 0
        __r = __r*31 + if (checkingResult != null) checkingResult.hashCode() else 0
        __r = __r*31 + botReviewsCount.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SubmissionInfo (")
        printer.indent {
            print("message = "); message.print(printer); println()
            print("score = "); score.print(printer); println()
            print("waitingForManualChecking = "); waitingForManualChecking.print(printer); println()
            print("isRightAnswer = "); isRightAnswer.print(printer); println()
            print("output = "); output.print(printer); println()
            print("checkingResult = "); checkingResult.print(printer); println()
            print("botReviewsCount = "); botReviewsCount.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:138]
 */
data class SubmissionVersion (
    val id: Long,
    val title: String,
    val code: String,
    val reviews: Array<ReviewComment>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeLong(id)
        buffer.writeString(title)
        buffer.writeString(code)
        buffer.writeArray(reviews) { ReviewComment.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<SubmissionVersion> {
        override val _type: KClass<SubmissionVersion> = SubmissionVersion::class
        override val id: RdId get() = RdId(-1517360538525338599)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SubmissionVersion  {
            val id = buffer.readLong()
            val title = buffer.readString()
            val code = buffer.readString()
            val reviews = buffer.readArray {ReviewComment.read(ctx, buffer)}
            return SubmissionVersion(id, title, code, reviews)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SubmissionVersion)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SubmissionVersion
        
        if (id != other.id) return false
        if (title != other.title) return false
        if (code != other.code) return false
        if (!(reviews contentDeepEquals other.reviews)) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + id.hashCode()
        __r = __r*31 + title.hashCode()
        __r = __r*31 + code.hashCode()
        __r = __r*31 + reviews.contentDeepHashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SubmissionVersion (")
        printer.indent {
            print("id = "); id.print(printer); println()
            print("title = "); title.print(printer); println()
            print("code = "); code.print(printer); println()
            print("reviews = "); reviews.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:60]
 */
data class SubmitRequest (
    val courseId: String,
    val slideId: String,
    val solutionFilePath: String?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(courseId)
        buffer.writeString(slideId)
        buffer.writeNullable(solutionFilePath) { buffer.writeString(it) }
    }
    //companion
    
    companion object : IMarshaller<SubmitRequest> {
        override val _type: KClass<SubmitRequest> = SubmitRequest::class
        override val id: RdId get() = RdId(-2590097323055602172)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SubmitRequest  {
            val courseId = buffer.readString()
            val slideId = buffer.readString()
            val solutionFilePath = buffer.readNullable { buffer.readString() }
            return SubmitRequest(courseId, slideId, solutionFilePath)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SubmitRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SubmitRequest
        
        if (courseId != other.courseId) return false
        if (slideId != other.slideId) return false
        if (solutionFilePath != other.solutionFilePath) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + courseId.hashCode()
        __r = __r*31 + slideId.hashCode()
        __r = __r*31 + if (solutionFilePath != null) solutionFilePath.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SubmitRequest (")
        printer.indent {
            print("courseId = "); courseId.print(printer); println()
            print("slideId = "); slideId.print(printer); println()
            print("solutionFilePath = "); solutionFilePath.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:53]
 */
data class SubmitResponse (
    val isSuccess: Boolean,
    val message: String,
    val submission: SubmissionInfo?,
    val error: OperationError?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeBool(isSuccess)
        buffer.writeString(message)
        buffer.writeNullable(submission) { SubmissionInfo.write(ctx, buffer, it) }
        buffer.writeNullable(error) { OperationError.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<SubmitResponse> {
        override val _type: KClass<SubmitResponse> = SubmitResponse::class
        override val id: RdId get() = RdId(-6506040719832526996)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): SubmitResponse  {
            val isSuccess = buffer.readBool()
            val message = buffer.readString()
            val submission = buffer.readNullable { SubmissionInfo.read(ctx, buffer) }
            val error = buffer.readNullable { OperationError.read(ctx, buffer) }
            return SubmitResponse(isSuccess, message, submission, error)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: SubmitResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as SubmitResponse
        
        if (isSuccess != other.isSuccess) return false
        if (message != other.message) return false
        if (submission != other.submission) return false
        if (error != other.error) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + isSuccess.hashCode()
        __r = __r*31 + message.hashCode()
        __r = __r*31 + if (submission != null) submission.hashCode() else 0
        __r = __r*31 + if (error != null) error.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("SubmitResponse (")
        printer.indent {
            print("isSuccess = "); isSuccess.print(printer); println()
            print("message = "); message.print(printer); println()
            print("submission = "); submission.print(printer); println()
            print("error = "); error.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [UlearnIntegrationModel.main.kt:26]
 */
data class UserInfo (
    val id: String,
    val visibleName: String,
    val avatarUrl: String?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(id)
        buffer.writeString(visibleName)
        buffer.writeNullable(avatarUrl) { buffer.writeString(it) }
    }
    //companion
    
    companion object : IMarshaller<UserInfo> {
        override val _type: KClass<UserInfo> = UserInfo::class
        override val id: RdId get() = RdId(18648563943500)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): UserInfo  {
            val id = buffer.readString()
            val visibleName = buffer.readString()
            val avatarUrl = buffer.readNullable { buffer.readString() }
            return UserInfo(id, visibleName, avatarUrl)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: UserInfo)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as UserInfo
        
        if (id != other.id) return false
        if (visibleName != other.visibleName) return false
        if (avatarUrl != other.avatarUrl) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + id.hashCode()
        __r = __r*31 + visibleName.hashCode()
        __r = __r*31 + if (avatarUrl != null) avatarUrl.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("UserInfo (")
        printer.indent {
            print("id = "); id.print(printer); println()
            print("visibleName = "); visibleName.print(printer); println()
            print("avatarUrl = "); avatarUrl.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}
