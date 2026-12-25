package com.personalai.app.domain

/**
 * Single error model for the whole app. Repositories and engines return
 * [AppResult] instead of throwing across the UI boundary; ViewModels turn
 * errors into snackbars or in-chat error bubbles with a Retry action.
 *
 * Errors carry an i18n KEY (plus optional placeholder args) resolved through
 * [L10n] at DISPLAY time — the user sees the message in the app language.
 * [AppError.Validation] carries an already-translated string (call sites use
 * L10n.t themselves) and passes it through untouched.
 */
sealed class AppError protected constructor(
    private val key: String? = null,
    private val args: List<Any?> = emptyList(),
    private val raw: String? = null,
) {
    /** Localized user-facing message — resolves in the app's language. */
    val userMessage: String
        get() = raw ?: L10n.t(key.orEmpty(), args)

    class ModelNotFound(path: String) :
        AppError(key = "error.modelNotFound", args = listOf(path))

    class ModelInvalid(reason: String) :
        AppError(key = "error.modelInvalid", args = listOf(reason))

    class ModelInUse :
        AppError(key = "error.modelInUse")

    class EngineNotReady :
        AppError(key = "error.engineNotReady")

    class InferenceFailed(detail: String) :
        AppError(key = "error.inferenceFailed", args = listOf(detail))

    /** Message is already translated at the call site (L10n.t). */
    class Validation(message: String) : AppError(raw = message)

    class Storage(detail: String) :
        AppError(key = "error.storage", args = listOf(detail))

    class Network(detail: String) :
        AppError(key = "error.network", args = listOf(detail))

    class Unsupported(feature: String) :
        AppError(key = "error.unsupported", args = listOf(feature))

    class Unknown(detail: String) :
        AppError(key = "error.unknown", args = listOf(detail))
}

sealed class AppResult<out T> {
    data class Ok<T>(val value: T) : AppResult<T>()
    data class Err(val error: AppError) : AppResult<Nothing>()

    inline fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Ok -> Ok(transform(value))
        is Err -> this
    }

    fun valueOrNull(): T? = (this as? Ok)?.value

    companion object {
        fun <T> ok(value: T): AppResult<T> = Ok(value)
        fun err(error: AppError): AppResult<Nothing> = Err(error)
    }
}

/** Run [block], converting any thrown exception into a typed [AppResult.Err]. */
suspend fun <T> appTry(block: suspend () -> T): AppResult<T> = try {
    AppResult.Ok(block())
} catch (e: Exception) {
    AppResult.Err(AppError.Unknown(e.message ?: e.javaClass.simpleName))
}
