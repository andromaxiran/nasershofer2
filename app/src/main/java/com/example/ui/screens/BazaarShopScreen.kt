package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.billing.BazaarProductCatalog
import com.example.data.BazaarProduct
import com.example.data.GameUiState
import com.example.ui.components.BalanceChip
import com.example.ui.components.formatTomans
import com.example.ui.theme.CrimsonWarn
import com.example.ui.theme.DeepLapis
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory

@Composable
fun BazaarShopScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onRestorePurchases: () -> Unit,
    onPurchase: (androidx.activity.result.ActivityResultRegistry, BazaarProduct) -> Unit
) {
    BackHandler { onBack() }
    val registryOwner = LocalActivityResultRegistryOwner.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianAsphalt.copy(alpha = 0.88f),
                        NightPlum.copy(alpha = 0.94f),
                        ObsidianAsphalt.copy(alpha = 0.98f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightPlum.copy(alpha = 0.9f),
                    modifier = Modifier.border(1.dp, WarmIvory.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bazaar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = WarmIvory
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = EmeraldOk,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "فروشگاه بازار",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BalanceChip(moneyTomans = state.progress.moneyTomans)
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Connection status banner
                item {
                    val statusTint = when {
                        state.billingConnected -> EmeraldOk
                        !state.billingKeyConfigured -> SaffronAmber
                        else -> CrimsonWarn
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCardSurface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, statusTint.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.billingConnected) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = statusTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = state.billingStatusFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmIvory,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (!state.billingKeyConfigured) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "برای فعال‌سازی پرداخت واقعی، کلید RSA کافه‌بازار را با نام BAZAAR_RSA_KEY در بخش Secrets وارد کنید و شناسه‌های محصول زیر را در پیشخوان بازار بسازید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandMuted
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = onConnect,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("bazaar_reconnect_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = TurquoiseGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (state.billingConnected) "بروزرسانی اتصال" else "اتصال به بازار",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TurquoiseGlow
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRestorePurchases,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("bazaar_restore_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = null,
                                        tint = SaffronGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "بازیابی خریدها",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SaffronGold
                                    )
                                }
                            }
                        }
                    }
                }

                // Live purchase result notice
                state.billingNoticeFa?.let { notice ->
                    item {
                        val tint = if (state.billingNoticeIsError) CrimsonWarn else EmeraldOk
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tint.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, tint.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmIvory,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                items(BazaarProductCatalog.products, key = { it.sku }) { product ->
                    val alreadyOwned = !product.isConsumable && state.progress.vipUnlocked
                    val isBusy = state.billingBusySku == product.sku
                    BazaarProductCard(
                        product = product,
                        alreadyOwned = alreadyOwned,
                        isBusy = isBusy,
                        enabled = !isBusy && !alreadyOwned && registryOwner != null,
                        onBuy = {
                            val registry = registryOwner?.activityResultRegistry ?: return@BazaarProductCard
                            onPurchase(registry, product)
                        }
                    )
                }

                // Safe purchase note
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NightPlum.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmeraldOk,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "تمام پرداخت‌ها از طریق درگاه رسمی پرداخت درون‌برنامه‌ای کافه‌بازار انجام می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SandMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BazaarProductCard(
    product: BazaarProduct,
    alreadyOwned: Boolean,
    isBusy: Boolean,
    enabled: Boolean,
    onBuy: () -> Unit
) {
    val accent = if (product.isFeatured) SaffronGold else PersianTurquoise
    val cardBg = if (product.isFeatured) {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF3B2C16).copy(alpha = 0.96f),
                DeepLapis.copy(alpha = 0.96f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                ElevatedCardSurface.copy(alpha = 0.95f),
                NightPlum.copy(alpha = 0.95f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(cardBg, RoundedCornerShape(20.dp))
            .border(
                width = if (product.isFeatured) 2.dp else 1.dp,
                color = accent.copy(alpha = if (product.isFeatured) 0.8f else 0.38f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (product.isFeatured) Icons.Rounded.WorkspacePremium else Icons.Rounded.Paid,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = product.titleFa,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                        product.badgeFa?.let { badge ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SaffronAmber
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianAsphalt,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = product.subtitleFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = SandMuted
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "+${formatTomans(product.bonusTomans)}  •  شناسه: ${product.sku}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }

            Button(
                onClick = onBuy,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (alreadyOwned) EmeraldOk.copy(alpha = 0.35f) else accent,
                    contentColor = ObsidianAsphalt
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("bazaar_buy_${product.sku}")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = ObsidianAsphalt,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (alreadyOwned) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldOk,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "فعال‌شده",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldOk
                    )
                } else {
                    Text(
                        text = "خرید از کافه‌بازار • ${product.priceLabelFa}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
