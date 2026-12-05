package com.personalai.app.engine

import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import java.io.File

/** Validates a local model file for the Add Model "Test Model" action.
 *  Pure JVM (java.io.File) so it is unit-testable. */
object ModelFileValidator {
    val SUPPORTED_EXTENSIONS = listOf(".litertlm", ".task")

    fun validate(path: String): AppResult<File> {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) {
            return AppResult.Err(AppError.Validation("Enter or pick a model file path first."))
        }
        if (trimmed.startsWith("content://")) {
            return AppResult.Err(
                AppError.ModelInvalid(
                    "that is a content picker URI. The on-device engine needs a real file " +
                        "path — type the model's absolute path, e.g. " +
                        "/storage/emulated/0/models/model.litertlm"
                )
            )
        }
        val file = File(trimmed)
        if (!file.exists() || !file.isFile) {
            // On API 30+ an unreadable shared-storage file reports as
            // non-existent too — point at the permission first when the
            // parent folder exists.
            if (file.parentFile?.exists() == true) {
                return AppResult.Err(
                    AppError.ModelInvalid(
                        "no read permission for that location. Tap \"Grant storage access\" " +
                            "and allow All files access, then test again."
                    )
                )
            }
            return AppResult.Err(AppError.ModelNotFound(trimmed))
        }
        if (!file.canRead()) {
            return AppResult.Err(
                AppError.ModelInvalid(
                    "the app can't read that file. Tap \"Grant storage access\" " +
                        "and allow All files access, then test again."
                )
            )
        }
        val lower = trimmed.lowercase()
        if (SUPPORTED_EXTENSIONS.none { lower.endsWith(it) }) {
            return AppResult.Err(AppError.ModelInvalid("expected a .litertlm or .task file."))
        }
        if (file.length() == 0L) return AppResult.Err(AppError.ModelInvalid("the file is empty."))
        return AppResult.Ok(file)
    }
}
