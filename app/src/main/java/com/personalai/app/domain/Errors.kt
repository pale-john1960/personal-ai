package com.personalai.app.domain

/** Single error model for the whole app. Repositories and engines return
 *  [AppResult] instead of throwing across the UI boundary; ViewModels turn
 *  errors into snackbars or in-chat error bubbles with a Retry action.
 *
 *  `userMessage` is the English fallback; the UI resolves [kind] + [detail]
 *  through the ViewModel so every error is shown in the selected language. */
enum class ErrorKind {
    MODEL_NOT_FOUND,
    MODEL_INVALID,
    MODEL_IN_USE,
    ENGINE_NOT_READY,
    INFERENCE_FAILED,
    VALIDATION,
    STORAGE,
    NETWORK,
    UNSUPPORTED,
    UNKNOWN,
    MISSING_BASE_URL,
    MISSING_MODEL_NAME,
    MISSING_API_KEY,
    IMAGE_PROMPT_REQUIRED,
    MODEL_PATH_REQUIRED,
    MODEL_BAD_TYPE,
    MODEL_EMPTY,
    NO_MODEL_LINKED,
    EMPTY_REPLY,
    GGUF_UNAVAILABLE,
}

sealed class AppError(
    val userMessage: String,
    val kind: ErrorKind,
    val detail: String = "",
) {
    class ModelNotFound(path: String) :
        AppError(
            "We couldn't find a model file at \"$path\". Check the path and try again.",
            ErrorKind.MODEL_NOT_FOUND, path,
        )

    class ModelInvalid(reason: String) :
        AppError("That model file doesn't look usable: $reason", ErrorKind.MODEL_INVALID, reason)

    class ModelInUse :
        AppError(
            "This model is still linked to a persona. Re-link that persona first.",
            ErrorKind.MODEL_IN_USE,
        )

    class EngineNotReady :
        AppError(
            "No model is ready yet. Add a model in Model Manager, or keep chatting with the demo engine.",
            ErrorKind.ENGINE_NOT_READY,
        )

    class InferenceFailed(detail: String) :
        AppError(
            "Something went wrong while generating a reply. $detail",
            ErrorKind.INFERENCE_FAILED, detail,
        )

    /** Free-form validation text. Prefer a specific [ErrorKind] when the
     *  message is one the UI can translate. */
    class Validation(message: String) : AppError(message, ErrorKind.VALIDATION, message)

    class Storage(detail: String) :
        AppError("Storage problem: $detail", ErrorKind.STORAGE, detail)

    class Network(detail: String) :
        AppError("Network problem: $detail", ErrorKind.NETWORK, detail)

    /** [featureKey] is a stable key ("image", "search", …) the UI maps to a
     *  translated feature name — never a user-visible English sentence. */
    class Unsupported(featureKey: String) :
        AppError(
            "$featureKey isn't available with this model. Link a model that supports it, or keep using the demo engine.",
            ErrorKind.UNSUPPORTED, featureKey,
        )

    class Unknown(detail: String) :
        AppError("Unexpected problem: $detail", ErrorKind.UNKNOWN, detail)

    class MissingBaseUrl :
        AppError("This API model has no base URL yet. Edit it in Model Manager.", ErrorKind.MISSING_BASE_URL)

    class MissingModelName :
        AppError("This API model has no model name yet. Edit it in Model Manager.", ErrorKind.MISSING_MODEL_NAME)

    class MissingApiKey :
        AppError("This API model has no API key yet. Edit it in Model Manager.", ErrorKind.MISSING_API_KEY)

    class ImagePromptRequired :
        AppError("Describe the image you want first.", ErrorKind.IMAGE_PROMPT_REQUIRED)

    class ModelPathRequired :
        AppError("Enter or pick a model file path first.", ErrorKind.MODEL_PATH_REQUIRED)

    class ModelBadType :
        AppError("expected a .litertlm, .task or .gguf file.", ErrorKind.MODEL_BAD_TYPE)

    class ModelEmpty :
        AppError("the file is empty.", ErrorKind.MODEL_EMPTY)

    class NoModelLinked :
        AppError(
            "This companion isn't linked to a model yet. Add one in Model Manager.",
            ErrorKind.NO_MODEL_LINKED,
        )

    class EmptyReply :
        AppError("The model returned an empty reply.", ErrorKind.EMPTY_REPLY)

    /** The GGUF engine cannot run here: Android older than 9, a 32-bit
     *  device, or its native library failed to load ([detail] says which). */
    class GgufUnavailable(detail: String = "") :
        AppError(
            "GGUF models need Android 9 or newer and a 64-bit device. $detail".trim(),
            ErrorKind.GGUF_UNAVAILABLE, detail,
        )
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
