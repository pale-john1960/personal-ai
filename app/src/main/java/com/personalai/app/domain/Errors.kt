package com.personalai.app.domain

/** Single error model for the whole app. Repositories and engines return
 *  [AppResult] instead of throwing across the UI boundary; ViewModels turn
 *  errors into snackbars or in-chat error bubbles with a Retry action. */
sealed class AppError(val userMessage: String) {
    class ModelNotFound(path: String) :
        AppError("We couldn't find a model file at \"$path\". Check the path and try again.")

    class ModelInvalid(reason: String) :
        AppError("That model file doesn't look usable: $reason")

    class ModelInUse :
        AppError("This model is still linked to a persona. Re-link that persona first.")

    class EngineNotReady :
        AppError("No model is ready yet. Add a model in Model Manager, or keep chatting with the demo engine.")

    class InferenceFailed(detail: String) :
        AppError("Something went wrong while generating a reply. $detail")

    class Validation(message: String) : AppError(message)

    class Storage(detail: String) :
        AppError("Storage problem: $detail")

    class Network(detail: String) :
        AppError("Network problem: $detail")

    class Unsupported(feature: String) :
        AppError("$feature isn't available with this model. Link a model that supports it, or keep using the demo engine.")

    class Unknown(detail: String) :
        AppError("Unexpected problem: $detail")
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
