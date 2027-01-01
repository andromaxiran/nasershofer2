package com.example.billing

import android.content.Context
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import com.example.data.BazaarProduct
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

object BazaarProductCatalog {
    const val SKU_COINS_5M = "coins_5m"
    const val SKU_COINS_15M = "coins_15m"
    const val SKU_COINS_50M = "coins_50m"
    const val SKU_VIP_SUPPORT_PACK = "vip_support_pack"

    val products: List<BazaarProduct> = listOf(
        BazaarProduct(
            sku = SKU_VIP_SUPPORT_PACK,
            titleFa = "پک طلایی حامی ناصر شوفر",
            subtitleFa = "باز کردن تمام رنگ‌های متالیک + ۱۰ میلیون تومان هدیه",
            priceLabelFa = "۷۹,۰۰۰ تومان",
            bonusTomans = 10_000_000,
            isConsumable = false,
            isFeatured = true
        ),
        BazaarProduct(
            sku = SKU_COINS_5M,
            titleFa = "بسته ۵ میلیون تومان",
            subtitleFa = "سرعت‌بخشیدن به ارتقای موتور و ترمز خاور",
            priceLabelFa = "۱۹,۰۰۰ تومان",
            bonusTomans = 5_000_000,
            isConsumable = true
        ),
        BazaarProduct(
            sku = SKU_COINS_15M,
            titleFa = "بسته ۱۵ میلیون تومان",
            subtitleFa = "مناسب برای ارتقای کامل گاراژ و رنگ‌آمیزی",
            priceLabelFa = "۴۹,۰۰۰ تومان",
            bonusTomans = 15_000_000,
            isConsumable = true,
            badgeFa = "پرفروش"
        ),
        BazaarProduct(
            sku = SKU_COINS_50M,
            titleFa = "بسته ۵۰ میلیون تومان",
            subtitleFa = "کیف پول سلطان جاده‌های ایران",
            priceLabelFa = "۹۹,۰۰۰ تومان",
            bonusTomans = 50_000_000,
            isConsumable = true,
            badgeFa = "به‌صرفه"
        )
    )

    fun bySku(sku: String): BazaarProduct? = products.firstOrNull { it.sku == sku }
}

sealed class BazaarConnectionStatus {
    data object Idle : BazaarConnectionStatus()
    data object Connecting : BazaarConnectionStatus()
    data object Connected : BazaarConnectionStatus()
    data object KeyNotConfigured : BazaarConnectionStatus()
    data class Failed(val messageFa: String) : BazaarConnectionStatus()
}

/**
 * Real Cafe Bazaar In-App Billing integration powered by Poolakey 2.2.0.
 * Reads the developer RSA public key from BuildConfig.BAZAAR_RSA_KEY (configured via Secrets panel).
 */
class BazaarBillingManager(context: Context) {

    private val appContext = context.applicationContext
    private val rawRsaKey: String = BuildConfig.BAZAAR_RSA_KEY.trim()
    val isKeyConfigured: Boolean = rawRsaKey.isNotEmpty() && rawRsaKey != PLACEHOLDER_RSA_KEY

    private var payment: Payment? = null
    private var connection: Connection? = null

    private val _status = MutableStateFlow<BazaarConnectionStatus>(
        if (isKeyConfigured) BazaarConnectionStatus.Idle else BazaarConnectionStatus.KeyNotConfigured
    )
    val status: StateFlow<BazaarConnectionStatus> = _status.asStateFlow()

    val isConnected: Boolean
        get() = connection?.getState() is ConnectionState.Connected

    fun connect(onConnected: (() -> Unit)? = null) {
        if (!isKeyConfigured) {
            _status.value = BazaarConnectionStatus.KeyNotConfigured
            return
        }
        if (isConnected) {
            _status.value = BazaarConnectionStatus.Connected
            onConnected?.invoke()
            return
        }
        disconnect()
        _status.value = BazaarConnectionStatus.Connecting

        val config = PaymentConfiguration(
            localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rawRsaKey)
        )
        val instance = Payment(context = appContext, config = config)
        payment = instance

        connection = instance.connect {
            connectionSucceed {
                _status.value = BazaarConnectionStatus.Connected
                onConnected?.invoke()
            }
            connectionFailed { throwable ->
                val msg = throwable.message?.takeIf { it.isNotBlank() }
                    ?: "برنامه کافه‌بازار روی دستگاه یافت نشد یا به‌روز نیست."
                _status.value = BazaarConnectionStatus.Failed(msg)
            }
            disconnected {
                _status.value = BazaarConnectionStatus.Failed("اتصال به کافه‌بازار قطع شد.")
            }
        }
    }

    fun purchase(
        registry: ActivityResultRegistry,
        product: BazaarProduct,
        onSuccess: (purchase: PurchaseInfo) -> Unit,
        onCanceled: () -> Unit,
        onError: (messageFa: String) -> Unit
    ) {
        if (!isKeyConfigured) {
            _status.value = BazaarConnectionStatus.KeyNotConfigured
            onError("کلید RSA کافه‌بازار (BAZAAR_RSA_KEY) در تنظیمات Secrets وارد نشده است.")
            return
        }
        val activePayment = payment
        if (activePayment == null || !isConnected) {
            connect(onConnected = {
                launchPurchase(registry, product, onSuccess, onCanceled, onError)
            })
            return
        }
        launchPurchase(registry, product, onSuccess, onCanceled, onError)
    }

    private fun launchPurchase(
        registry: ActivityResultRegistry,
        product: BazaarProduct,
        onSuccess: (PurchaseInfo) -> Unit,
        onCanceled: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activePayment = payment ?: run {
            onError("سرویس پرداخت کافه‌بازار آماده نیست.")
            return
        }
        val request = PurchaseRequest(
            productId = product.sku,
            payload = "naser_${product.sku}_${UUID.randomUUID()}"
        )
        activePayment.purchaseProduct(
            registry = registry,
            request = request
        ) {
            purchaseFlowBegan {
                // Bazaar billing sheet opened
            }
            failedToBeginFlow { throwable ->
                onError(throwable.message?.takeIf { it.isNotBlank() } ?: "خطا در باز کردن صفحه پرداخت بازار.")
            }
            purchaseSucceed { purchaseInfo ->
                if (product.isConsumable) {
                    consume(
                        purchaseToken = purchaseInfo.purchaseToken,
                        onConsumed = { onSuccess(purchaseInfo) },
                        onFailed = { consumeErr ->
                            onError("پرداخت ثبت شد اما مصرف بسته ناموفق بود: $consumeErr")
                        }
                    )
                } else {
                    onSuccess(purchaseInfo)
                }
            }
            purchaseCanceled {
                onCanceled()
            }
            purchaseFailed { throwable ->
                onError(throwable.message?.takeIf { it.isNotBlank() } ?: "پرداخت از طریق کافه‌بازار ناموفق بود.")
            }
        }
    }

    fun consume(
        purchaseToken: String,
        onConsumed: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        val activePayment = payment ?: run {
            onFailed("اتصال به بازار برقرار نیست.")
            return
        }
        activePayment.consumeProduct(purchaseToken = purchaseToken) {
            consumeSucceed {
                onConsumed()
            }
            consumeFailed { throwable ->
                onFailed(throwable.message?.takeIf { it.isNotBlank() } ?: "خطا در تایید مصرف خرید")
            }
        }
    }

    fun queryPurchasedProducts(
        onResult: (List<PurchaseInfo>) -> Unit,
        onFailed: (String) -> Unit
    ) {
        if (!isKeyConfigured) {
            _status.value = BazaarConnectionStatus.KeyNotConfigured
            onFailed("کلید RSA کافه‌بازار (BAZAAR_RSA_KEY) تنظیم نشده است.")
            return
        }
        val activePayment = payment
        if (activePayment == null || !isConnected) {
            connect(onConnected = {
                payment?.getPurchasedProducts {
                    querySucceed { list -> onResult(list) }
                    queryFailed { t ->
                        onFailed(t.message?.takeIf { it.isNotBlank() } ?: "خطا در بررسی خریدهای قبلی.")
                    }
                }
            })
            return
        }
        activePayment.getPurchasedProducts {
            querySucceed { list -> onResult(list) }
            queryFailed { t ->
                onFailed(t.message?.takeIf { it.isNotBlank() } ?: "خطا در بررسی خریدهای قبلی.")
            }
        }
    }

    fun disconnect() {
        runCatching { connection?.disconnect() }
        connection = null
        payment = null
    }

    companion object {
        private const val PLACEHOLDER_RSA_KEY = "YOUR_CAFE_BAZAAR_RSA_PUBLIC_KEY"
    }
}
