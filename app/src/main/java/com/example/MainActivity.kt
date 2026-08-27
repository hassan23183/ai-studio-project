package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AdMobConfig
import com.example.ui.components.AuthStatusBar
import com.example.ui.components.FullscreenPreviewDialog
import com.example.ui.components.InlineAdMobBanner
import com.example.ui.components.PromptInputSection
import com.example.ui.components.PrompterraHeader
import com.example.ui.components.RecentCreationsGallery
import com.example.ui.components.ResultOutputSection
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.Slate900
import com.example.viewmodel.PrompterraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdMobConfig.initialize(this)
        setContent {
            MyApplicationTheme {
                PrompterraApp()
            }
        }
    }
}

@Composable
fun PrompterraApp(
    viewModel: PrompterraViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.initializeAuth(context)
    }

    Scaffold(
        containerColor = Slate900,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate900)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                item {
                    PrompterraHeader()
                }

                // Authentication Status & Google Sign-In Bar
                item {
                    AuthStatusBar(
                        userProfile = uiState.userProfile,
                        isLoading = uiState.isAuthLoading,
                        onSignIn = { viewModel.signInWithGoogle(context) },
                        onSignOut = { viewModel.signOut(context) }
                    )
                }

                // Top Inline AdMob Banner
                item {
                    InlineAdMobBanner(
                        adUnitId = AdMobConfig.BANNER_AD_UNIT_ID,
                        positionLabel = "Top Banner Unit",
                        testTag = "ad_space_top"
                    )
                }

                // Prompt Input & Configuration Card
                item {
                    PromptInputSection(
                        prompt = uiState.prompt,
                        onPromptChange = viewModel::onPromptChange,
                        selectedAspectRatio = uiState.selectedAspectRatio,
                        onAspectRatioSelect = viewModel::onAspectRatioSelect,
                        selectedStyle = uiState.selectedStyle,
                        onStyleSelect = viewModel::onStyleSelect,
                        onGenerate = viewModel::generateMedia,
                        isLoading = uiState.isLoading,
                        suggestions = viewModel.promptSuggestions,
                        onSuggestionSelect = viewModel::selectPresetPrompt,
                        errorMessage = uiState.errorMessage
                    )
                }

                // Result Output Card (Shows when image exists or when loading)
                item {
                    ResultOutputSection(
                        item = uiState.currentItem,
                        isLoading = uiState.isLoading,
                        statusText = uiState.statusText,
                        onLoadSuccess = viewModel::onImageLoadSuccess,
                        onLoadError = viewModel::onImageLoadError,
                        onDownload = { item -> viewModel.downloadHdImage(context, item) },
                        onCopyPrompt = { text -> viewModel.copyPromptToClipboard(context, text) },
                        onShare = { item -> viewModel.shareImage(context, item) },
                        onRegenerate = viewModel::regenerateWithNewSeed,
                        onOpenFullscreen = viewModel::openFullscreen,
                        isDownloading = uiState.isDownloading
                    )
                }

                // Recent Creations History Gallery
                if (uiState.history.isNotEmpty()) {
                    item {
                        RecentCreationsGallery(
                            history = uiState.history,
                            onSelectItem = viewModel::selectHistoryItem,
                            onClear = viewModel::clearHistory
                        )
                    }
                }

                // Bottom Inline AdMob Banner
                item {
                    InlineAdMobBanner(
                        adUnitId = AdMobConfig.BANNER_AD_UNIT_ID,
                        positionLabel = "Bottom Anchor Unit",
                        testTag = "ad_space_bottom"
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Fullscreen Preview Overlay Dialog
            if (uiState.fullscreenImage != null) {
                FullscreenPreviewDialog(
                    item = uiState.fullscreenImage,
                    onDismiss = viewModel::closeFullscreen,
                    onDownload = { item -> viewModel.downloadHdImage(context, item) },
                    onCopyPrompt = { text -> viewModel.copyPromptToClipboard(context, text) }
                )
            }
        }
    }
}

