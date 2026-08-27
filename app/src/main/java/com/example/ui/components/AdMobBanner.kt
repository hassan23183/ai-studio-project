package com.example.ui.components

import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.PrimaryIndigo
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds

object AdMobConfig {
    const val APP_ID = "ca-app-pub-3244594972462523~6342515204"
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3244594972462523/2590972452"
    
    private var isInitialized = false

    fun initialize(context: Context) {
        if (!isInitialized) {
            try {
                MobileAds.initialize(context) { initializationStatus ->
                    Log.d("AdMobConfig", "MobileAds initialized: $initializationStatus")
                    isInitialized = true
                }
            } catch (e: Exception) {
                Log.e("AdMobConfig", "MobileAds init error: ${e.message}", e)
            }
        }
    }
}

sealed class AdLoadingState {
    object Loading : AdLoadingState()
    object Loaded : AdLoadingState()
    data class Failed(val errorCode: Int, val message: String) : AdLoadingState()
}

@Composable
fun InlineAdMobBanner(
    adUnitId: String = AdMobConfig.BANNER_AD_UNIT_ID,
    positionLabel: String = "Inline Banner",
    testTag: String = "admob_banner_inline",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var adState by remember { mutableStateOf<AdLoadingState>(AdLoadingState.Loading) }
    var adViewInstance by remember { mutableStateOf<AdView?>(null) }

    LaunchedEffect(Unit) {
        AdMobConfig.initialize(context.applicationContext)
    }

    DisposableEffect(Unit) {
        onDispose {
            adViewInstance?.destroy()
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Slate950),
        border = BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Header row with "AD" badge and position descriptor
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Slate800,
                        border = BorderStroke(0.5.dp, Slate600)
                    ) {
                        Text(
                            text = "AD",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate300,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Advertisement",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate300
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AccentPurple.copy(alpha = 0.7f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = positionLabel,
                        fontSize = 10.sp,
                        color = Slate400
                    )
                }
            }

            // Inline Ad View container with animated states
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                contentAlignment = Alignment.Center
            ) {
                // Live Google AdMob AdView
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    factory = { ctx ->
                        AdView(ctx).apply {
                            setAdSize(AdSize.BANNER)
                            this.adUnitId = adUnitId
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    super.onAdLoaded()
                                    Log.d("AdMobBanner", "Banner ad loaded successfully")
                                    adState = AdLoadingState.Loaded
                                }

                                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                                    super.onAdFailedToLoad(loadAdError)
                                    Log.w("AdMobBanner", "Banner ad failed to load: ${loadAdError.message} (code: ${loadAdError.code})")
                                    adState = AdLoadingState.Failed(loadAdError.code, loadAdError.message)
                                }

                                override fun onAdOpened() {
                                    super.onAdOpened()
                                    Log.d("AdMobBanner", "Banner ad opened")
                                }

                                override fun onAdClicked() {
                                    super.onAdClicked()
                                    Log.d("AdMobBanner", "Banner ad clicked")
                                }
                            }
                            val adRequest = AdRequest.Builder().build()
                            loadAd(adRequest)
                            adViewInstance = this
                        }
                    }
                )

                // Elegant loading / graceful fallback overlay
                if (adState is AdLoadingState.Loading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(Slate900.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryIndigo,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Loading partner ad...",
                            fontSize = 11.sp,
                            color = Slate400
                        )
                    }
                } else if (adState is AdLoadingState.Failed) {
                    // Graceful fallback display if network is offline or no ad inventory returned
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(Slate900.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = AccentCyan.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Prompterra AI Premium Partner",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate300
                                )
                                Text(
                                    text = "Generate unlimited neural art & 4K visuals",
                                    fontSize = 10.sp,
                                    color = Slate400
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PrimaryIndigo.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, PrimaryIndigo.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Sponsored",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
