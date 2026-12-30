package com.example.monetization

/**
 * Defines Google Play Billing product SKUs and purchase entitlement helpers.
 * Wire [PRODUCT_REMOVE_ADS] to your active Play Console managed product ID before release.
 */
object BillingController {
    const val PRODUCT_REMOVE_ADS = "arrow_escape_remove_ads"
    const val REMOVE_ADS_DISPLAY_PRICE = "$2.99"

    data class PurchaseResult(
        val success: Boolean,
        val message: String,
        val adsRemoved: Boolean
    )

    fun verifyRemoveAdsEntitlement(isAlreadyOwned: Boolean): PurchaseResult {
        return if (isAlreadyOwned) {
            PurchaseResult(
                success = true,
                message = "Remove Ads entitlement is active.",
                adsRemoved = true
            )
        } else {
            PurchaseResult(
                success = false,
                message = "Connect to Google Play Store to complete purchase.",
                adsRemoved = false
            )
        }
    }
}
