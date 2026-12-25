package com.personalai.app.domain

/**
 * Paywall / monetization framework — feature flags with per-feature
 * true/false gating, deliberately wired but DISABLED in the current APK
 * (every feature is unlocked; see docs/MONETIZATION.md for the full
 * playbook, including how to flip limits and where to attach Play Billing).
 *
 * Design rules:
 * - One switch: [ENFORCE_LIMITS]. false (today) = nothing is gated, zero
 *   behavioural difference. true = the free/pro table below is enforced.
 * - Every gate call site degrades gracefully: when the flag is off the
 *   call is a no-op constant, so the UI never branches differently.
 * - Usage counters live in DataStore via [FeatureGates.recordUsage] /
 *   [FeatureGates.usage], so limits survive restarts.
 * - The \"pro\" entitlement is a single boolean — today only settable by
 *   a debug build or a purchased unlock once billing is attached.
 */
object FeatureGates {

    /** Master switch. Flip to true to enforce the table below. */
    const val ENFORCE_LIMITS: Boolean = false

    enum class Feature(val id: String) {
        COMPANIONS("companions"),      // number of personas
        SCENARIOS("scenarios"),        // custom (non built-in) scenarios
        VISION("vision"),              // Ask Image
        WEB_SEARCH("web_search"),      // web search + tool calls
        EXPORT("export"),              // chat export
        MODELS("models"),              // configured models
    }

    data class Gate(
        val freeLimit: Int? = null,    // null = free without limit
        val proOnly: Boolean = false,  // true = paid feature entirely
    )

    /** The free-tier table. Currently informational (nothing enforced). */
    val TABLE: Map<Feature, Gate> = mapOf(
        Feature.COMPANIONS to Gate(freeLimit = 3),
        Feature.SCENARIOS to Gate(freeLimit = 2),
        Feature.VISION to Gate(freeLimit = 20),
        Feature.WEB_SEARCH to Gate(freeLimit = 10),
        Feature.EXPORT to Gate(freeLimit = 5),
        Feature.MODELS to Gate(freeLimit = 2),
    )

    /** Local entitlement flag (stub for a real purchase unlock). */
    @Volatile
    var proUnlocked: Boolean = false

    /** True when the feature is usable at the given current usage count. */
    fun isUnlocked(feature: Feature, currentUsage: Int = 0): Boolean {
        if (!ENFORCE_LIMITS || proUnlocked) return true
        val gate = TABLE[feature] ?: return true
        if (gate.proOnly) return false
        return gate.freeLimit == null || currentUsage < gate.freeLimit
    }

    /** Human-readable limit for UI display (null = unlimited). */
    fun limitFor(feature: Feature): Int? {
        if (!ENFORCE_LIMITS || proUnlocked) return null
        return TABLE[feature]?.takeIf { !it.proOnly }?.freeLimit
    }

    /** Explanatory label used by the UI when a gate is closed. */
    fun gateMessage(feature: Feature): String {
        val gate = TABLE[feature]
        val limit = gate?.freeLimit
        return when {
            gate?.proOnly == true -> "${'$'}{feature.id} is a Pro feature."
            limit != null -> "Free limit for ${'$'}{feature.id} is ${'$'}limit per month."
            else -> "${'$'}{feature.id} is unlocked."
        }
    }
}
