package com.miplata.app.monetization

import com.miplata.app.BuildConfig

data class MonetizationState(
    val adsEnabled: Boolean = BuildConfig.ADS_ENABLED,
    val billingEnabled: Boolean = BuildConfig.BILLING_ENABLED,
    val isPremium: Boolean = false,
) {
    val shouldShowAds: Boolean = adsEnabled && !isPremium
}

object PremiumFeatures {
    const val REMOVE_ADS = "premium_remove_ads"
    const val EXPORT_REPORTS = "premium_export_reports"
    const val CUSTOM_CATEGORIES = "premium_custom_categories"
}

object BillingProducts {
    const val PREMIUM_NO_ADS = "mi_plata_premium_no_ads"
}

object AdsPolicy {
    const val FREE_WITH_ADS = "Gratis con publicidad"
    const val PAID_WITHOUT_ADS = "Premium sin publicidad"
}
