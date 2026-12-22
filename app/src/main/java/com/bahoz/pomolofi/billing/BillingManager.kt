package com.bahoz.pomolofi.billing

import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryPurchasesParams

class BillingManager(
    context: Context
) {
    private val billingClient = BillingClient.newBuilder(context)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .setListener { _, _ -> }
        .build()

    fun restorePurchases(
        onResult: (Boolean) -> Unit
    ) {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: com.android.billingclient.api.BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    onResult(false)
                    return
                }
                queryAllPurchases(onResult)
            }

            override fun onBillingServiceDisconnected() {
                onResult(false)
            }
        })
    }

    private fun queryAllPurchases(onResult: (Boolean) -> Unit) {
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        ) { _, subsPurchases ->
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            ) { _, inAppPurchases ->
                val allPurchases = subsPurchases + inAppPurchases
                val hasActivePurchase = allPurchases.any { purchase ->
                    purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                onResult(hasActivePurchase)
            }
        }
    }
}
