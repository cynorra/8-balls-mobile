package com.rork.ballsurge.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.rork.ballsurge.BuildConfig
import com.rork.ballsurge.data.Catalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

object BillingManager : PurchasesUpdatedListener {
    private const val TAG = "SurgeBilling"

    private var client: BillingClient? = null
    private val details = ConcurrentHashMap<String, ProductDetails>()
    private var pendingCallback: (() -> Unit)? = null

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _prices = MutableStateFlow<Map<String, String>>(emptyMap())
    val prices: StateFlow<Map<String, String>> = _prices.asStateFlow()

    fun init(context: Context) {
        if (client != null) return
        runCatching {
            val pendingParams = PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
            val billingClient = BillingClient.newBuilder(context.applicationContext)
                .setListener(this)
                .enablePendingPurchases(pendingParams)
                .build()
            client = billingClient
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    val ok = result.responseCode == BillingClient.BillingResponseCode.OK
                    _ready.value = ok
                    if (ok) {
                        queryProducts()
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _ready.value = false
                }
            })
        }.onFailure { err ->
            Log.w(TAG, "Billing init unavailable: ${err.message}")
            _ready.value = false
        }
    }

    fun queryProducts() {
        val billingClient = client ?: return
        if (!billingClient.isReady) return
        runCatching {
            val productList = Catalog.shopPacks
                .filter { !it.id.contains("vip") }
                .map { pack ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(pack.id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            if (productList.isEmpty()) return
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build()
            billingClient.queryProductDetailsAsync(params) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val map = _prices.value.toMutableMap()
                    for (pd in list) {
                        details[pd.productId] = pd
                        pd.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                            map[pd.productId] = price
                        }
                    }
                    _prices.value = map
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "queryProducts failed: ${err.message}")
        }
    }

    fun purchase(activity: Activity, productId: String, onSuccess: () -> Unit) {
        val billingClient = client
        val pd = details[productId]
        if (billingClient == null || !billingClient.isReady || pd == null) {
            if (BuildConfig.DEBUG) {
                onSuccess()
            }
            return
        }
        runCatching {
            pendingCallback = onSuccess
            val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(pd)
                .build()
            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParams))
                .build()
            val result = billingClient.launchBillingFlow(activity, flowParams)
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                pendingCallback = null
                if (BuildConfig.DEBUG) {
                    onSuccess()
                }
            }
        }.onFailure {
            pendingCallback = null
            if (BuildConfig.DEBUG) {
                onSuccess()
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            val billingClient = client
            for (purchase in purchases) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    if (!purchase.isAcknowledged && billingClient != null) {
                        runCatching {
                            val ack = AcknowledgePurchaseParams.newBuilder()
                                .setPurchaseToken(purchase.purchaseToken)
                                .build()
                            billingClient.acknowledgePurchase(ack) {}
                        }
                    }
                    if (billingClient != null) {
                        runCatching {
                            val consume = ConsumeParams.newBuilder()
                                .setPurchaseToken(purchase.purchaseToken)
                                .build()
                            billingClient.consumeAsync(consume) { _, _ -> }
                        }
                    }
                    pendingCallback?.invoke()
                    pendingCallback = null
                }
            }
        } else {
            pendingCallback = null
        }
    }
}
