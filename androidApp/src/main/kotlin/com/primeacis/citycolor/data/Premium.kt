package com.primeacis.citycolor.data

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * The monthly subscription (no ads + daily puzzle archive). Play is the source of truth; the last
 * answer is cached so subscribers stay ad-free offline. Prices come from Play, never from code.
 */
object Premium {
    /** Must match the subscription product id in Play Console. */
    private const val PRODUCT_ID = "citycolor_premium"
    private const val TAG = "Premium"

    var active by mutableStateOf(false)
        private set

    /** e.g. "$0.99 for the first month, then $1.99 a month"; null until Play answers. */
    var priceText by mutableStateOf<String?>(null)
        private set

    private lateinit var prefs: SharedPreferences
    private lateinit var client: BillingClient
    private var product: ProductDetails? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences("citycolor_premium", Context.MODE_PRIVATE)
        active = prefs.getBoolean("active", false)
        client = BillingClient.newBuilder(context.applicationContext)
            .setListener { result, purchases -> if (result.ok) purchases?.let { handle(it) } }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.ok) refresh() else Log.d(TAG, "billing unavailable: ${result.debugMessage}")
            }

            override fun onBillingServiceDisconnected() {}
        })
    }

    /** Re-checks the subscription and price; also serves as "Restore purchases". */
    fun refresh() {
        val purchases = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        client.queryPurchasesAsync(purchases) { result, list ->
            if (!result.ok) return@queryPurchasesAsync
            if (list.none { it.isPremium }) store(false)
            handle(list)
        }
        val wanted = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        client.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(listOf(wanted)).build()
        ) { result, found ->
            if (!result.ok) return@queryProductDetailsAsync
            product = found.productDetailsList.firstOrNull()
            priceText = offer()?.pricingPhases?.pricingPhaseList?.let { phases ->
                if (phases.size > 1) "${phases.first().formattedPrice} for the first month, then ${phases.last().formattedPrice} a month"
                else "${phases.first().formattedPrice} a month"
            }
        }
    }

    fun subscribe(activity: Activity) {
        val details = product ?: return
        val token = offer()?.offerToken ?: return
        val params = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(token)
            .build()
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params)).build())
    }

    /** Play only lists offers this user is eligible for, so prefer the introductory one when present. */
    private fun offer() = product?.subscriptionOfferDetails?.let { offers ->
        offers.firstOrNull { it.offerId != null } ?: offers.firstOrNull()
    }

    private val BillingResult.ok get() = responseCode == BillingClient.BillingResponseCode.OK
    private val Purchase.isPremium get() = PRODUCT_ID in products && purchaseState == Purchase.PurchaseState.PURCHASED

    private fun handle(purchases: List<Purchase>) {
        purchases.filter { it.isPremium }.forEach { purchase ->
            store(true)
            // Play refunds a purchase that isn't acknowledged within 3 days.
            if (!purchase.isAcknowledged) {
                val ack = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                client.acknowledgePurchase(ack) { Log.d(TAG, "acknowledged: ${it.responseCode}") }
            }
        }
    }

    private fun store(value: Boolean) {
        active = value
        prefs.edit().putBoolean("active", value).apply()
    }
}
