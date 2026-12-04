package com.personalai.app.domain

enum class ResolvedDirection { LTR, RTL }

/**
 * Per-message direction detection: scan for the first "strong" directional
 * character. Arabic, Persian (Farsi), Hebrew and related blocks are RTL;
 * Latin and most other scripts are LTR. Digits and punctuation are neutral
 * and skipped. A per-chat [ChatDirection] override wins over detection.
 *
 * This makes mixed-language chats (e.g. English + Persian in one thread)
 * readable without any user effort — each bubble aligns itself.
 */
object TextDirectionDetector {
    fun detect(text: String): ResolvedDirection {
        for (ch in text) {
            when (Character.getDirectionality(ch)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE,
                -> return ResolvedDirection.RTL

                Character.DIRECTIONALITY_LEFT_TO_RIGHT,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE,
                -> return ResolvedDirection.LTR
            }
        }
        return ResolvedDirection.LTR
    }

    fun resolve(text: String, override: ChatDirection): ResolvedDirection = when (override) {
        ChatDirection.LTR -> ResolvedDirection.LTR
        ChatDirection.RTL -> ResolvedDirection.RTL
        ChatDirection.AUTO -> detect(text)
    }
}
