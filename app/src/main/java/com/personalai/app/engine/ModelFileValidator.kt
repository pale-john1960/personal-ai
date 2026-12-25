package com.personalai.app.engine

import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.L10n
import java.io.File

/** Validates a local model file for the Add Model "Test Model" action.
 *  Pure JVM (java.io.File) so it is unit-testable. All user-facing text
 *  goes through [L10n] so validation errors appear in the app language. */
object ModelFileValidator {
    val SUPPORTED_EXTENSIONS = listOf(".litertlm", ".task")

    fun validate(path: String): AppResult<File> {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) {
            return AppResult.Err(AppError.Validation(L10n.t("validator.enterPath")))
        }
        if (trimmed.startsWith("content://")) {
            return AppResult.Err(
                AppError.ModelInvalid(L10n.t("validator.reason.contentUri"))
            )
        }
        val file = File(trimmed)
        if (!file.exists() || !file.isFile) {
            // On API 30+ an unreadable shared-storage file reports as
            // non-existent too — point at the permission first when the
            // parent folder exists.
            if (file.parentFile?.exists() == true) {
                return AppResult.Err(
                    AppError.ModelInvalid(L10n.t("validator.reason.noPermission"))
                )
            }
            return AppResult.Err(AppError.ModelNotFound(trimmed))
        }
        if (!file.canRead()) {
            return AppResult.Err(
                AppError.ModelInvalid(L10n.t("validator.reason.cantRead"))
            )
        }
        val lower = trimmed.lowercase()
        if (SUPPORTED_EXTENSIONS.none { lower.endsWith(it) }) {
            return AppResult.Err(AppError.ModelInvalid(L10n.t("validator.reason.extension")))
        }
        if (file.length() == 0L) return AppResult.Err(AppError.ModelInvalid(L10n.t("validator.reason.empty")))
        return AppResult.Ok(file)
    }
}
