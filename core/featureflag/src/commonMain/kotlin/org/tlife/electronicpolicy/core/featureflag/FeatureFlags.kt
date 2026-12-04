package org.tlife.electronicpolicy.core.featureflag

/** Client-side flags for the phased plans ("แผนที่ 1-3"). Which screens they gate is still open. */
enum class FeatureFlag(val key: String, val defaultEnabled: Boolean) {
    Plan1Amlo("plan1_amlo", defaultEnabled = false),
    Plan2IdCard("plan2_id_card", defaultEnabled = false),
    Plan3Quotation("plan3_quotation", defaultEnabled = false),
}

fun interface FeatureFlagProvider {
    fun isEnabled(flag: FeatureFlag): Boolean
}

/** Defaults with optional overrides (e.g. from remote config later). */
class StaticFeatureFlagProvider(
    private val overrides: Map<FeatureFlag, Boolean> = emptyMap(),
) : FeatureFlagProvider {
    override fun isEnabled(flag: FeatureFlag): Boolean = overrides[flag] ?: flag.defaultEnabled
}
