package com.example.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.auth.UserProfile
import com.example.data.FirestoreRepository
import com.example.model.ArtStyle
import com.example.model.AspectRatioType
import com.example.model.GenerationItem
import com.example.util.ImageSaver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class PrompterraUiState(
    val prompt: String = "",
    val selectedAspectRatio: AspectRatioType = AspectRatioType.SQUARE,
    val selectedStyle: ArtStyle = ArtStyle.REALISTIC,
    val isLoading: Boolean = false,
    val statusText: String = "",
    val errorMessage: String? = null,
    val currentItem: GenerationItem? = null,
    val history: List<GenerationItem> = emptyList(),
    val isDownloading: Boolean = false,
    val fullscreenImage: GenerationItem? = null,
    val userProfile: UserProfile? = null,
    val isAuthLoading: Boolean = false
)

class PrompterraViewModel : ViewModel() {

    private val firestoreRepo = FirestoreRepository()

    private val _uiState = MutableStateFlow(
        PrompterraUiState(
            prompt = "Futuristic cybernetic city with floating bioluminescent gardens and neon rain"
        )
    )
    val uiState: StateFlow<PrompterraUiState> = _uiState.asStateFlow()

    val promptSuggestions = listOf(
        "Futuristic cybernetic city with floating bioluminescent gardens and neon rain",
        "Ethereal crystal fox resting in a magical autumn enchanted forest",
        "Majestic samurai mech warrior standing on a mountain peak at sunrise",
        "Cute astronaut cat exploring a glowing alien crystal planet",
        "Hyperdetailed steampunk airship cruising through golden clouds at dusk",
        "Bioluminescent underwater coral kingdom with glowing creatures"
    )

    fun initializeAuth(context: Context) {
        val authManager = AuthManager(context.applicationContext)
        _uiState.update { it.copy(userProfile = authManager.currentUser) }
        
        viewModelScope.launch {
            authManager.authStateFlow.collect { profile ->
                _uiState.update { it.copy(userProfile = profile) }
                if (profile != null) {
                    loadCloudCreations(profile.uid)
                }
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, errorMessage = null) }
            val authManager = AuthManager(context)
            val result = authManager.signInWithGoogle()
            _uiState.update { it.copy(isAuthLoading = false) }

            result.onSuccess { profile ->
                _uiState.update { it.copy(userProfile = profile) }
                Toast.makeText(context, "Signed in as ${profile.displayName}", Toast.LENGTH_SHORT).show()
                loadCloudCreations(profile.uid)
            }.onFailure { error ->
                val msg = error.localizedMessage ?: "Sign in failed"
                if (!msg.contains("cancelled", ignoreCase = true)) {
                    _uiState.update { it.copy(errorMessage = "Authentication failed: $msg") }
                    Toast.makeText(context, "Sign in error: $msg", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun signOut(context: Context) {
        val authManager = AuthManager(context.applicationContext)
        authManager.signOut()
        _uiState.update { it.copy(userProfile = null) }
        Toast.makeText(context, "Signed out", Toast.LENGTH_SHORT).show()
    }

    private fun loadCloudCreations(userId: String) {
        viewModelScope.launch {
            firestoreRepo.getUserCreations(userId).onSuccess { cloudItems ->
                _uiState.update { state ->
                    val merged = (cloudItems + state.history).distinctBy { it.id }
                    state.copy(history = merged)
                }
            }
        }
    }

    fun onPromptChange(newPrompt: String) {
        _uiState.update { it.copy(prompt = newPrompt, errorMessage = null) }
    }

    fun onAspectRatioSelect(ratio: AspectRatioType) {
        _uiState.update { it.copy(selectedAspectRatio = ratio) }
    }

    fun onStyleSelect(style: ArtStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun selectPresetPrompt(preset: String) {
        _uiState.update { it.copy(prompt = preset, errorMessage = null) }
    }

    fun generateMedia() {
        val currentPrompt = _uiState.value.prompt.trim()
        if (currentPrompt.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a prompt to generate media") }
            return
        }

        val style = _uiState.value.selectedStyle
        val ratio = _uiState.value.selectedAspectRatio
        val seed = Random.nextLong(100000, 999999999)

        val fullPrompt = if (style.promptSuffix.isNotEmpty()) {
            "$currentPrompt${style.promptSuffix}"
        } else {
            currentPrompt
        }

        val url = GenerationItem.buildUrl(currentPrompt, style, ratio, seed)
        val newItem = GenerationItem(
            id = System.currentTimeMillis().toString(),
            prompt = currentPrompt,
            fullPromptWithStyle = fullPrompt,
            style = style,
            aspectRatio = ratio,
            width = ratio.width,
            height = ratio.height,
            seed = seed,
            imageUrl = url
        )

        _uiState.update {
            it.copy(
                isLoading = true,
                statusText = "Prompterra AI is crafting your visual...",
                errorMessage = null,
                currentItem = newItem
            )
        }
    }

    fun onImageLoadSuccess() {
        _uiState.update { state ->
            val current = state.currentItem
            if (current != null && !state.history.any { it.id == current.id }) {
                state.copy(
                    isLoading = false,
                    statusText = "",
                    history = listOf(current) + state.history
                )
            } else {
                state.copy(isLoading = false, statusText = "")
            }
        }

        // Auto backup to cloud if signed in
        val user = _uiState.value.userProfile
        val current = _uiState.value.currentItem
        if (user != null && current != null) {
            viewModelScope.launch {
                firestoreRepo.saveCreation(user.uid, current)
            }
        }
    }

    fun onImageLoadError(errorDesc: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                statusText = "",
                errorMessage = "Failed to load image ($errorDesc). Tap Retry to generate again."
            )
        }
    }

    fun regenerateWithNewSeed() {
        val current = _uiState.value.currentItem ?: run {
            generateMedia()
            return
        }
        val newSeed = Random.nextLong(100000, 999999999)
        val newUrl = GenerationItem.buildUrl(current.prompt, current.style, current.aspectRatio, newSeed)
        val updated = current.copy(
            id = System.currentTimeMillis().toString(),
            seed = newSeed,
            imageUrl = newUrl,
            timestamp = System.currentTimeMillis()
        )

        _uiState.update {
            it.copy(
                isLoading = true,
                statusText = "Prompterra AI is crafting your visual with a new seed...",
                errorMessage = null,
                currentItem = updated
            )
        }
    }

    fun selectHistoryItem(item: GenerationItem) {
        _uiState.update {
            it.copy(
                currentItem = item,
                prompt = item.prompt,
                selectedStyle = item.style,
                selectedAspectRatio = item.aspectRatio,
                errorMessage = null,
                isLoading = false
            )
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    fun openFullscreen(item: GenerationItem) {
        _uiState.update { it.copy(fullscreenImage = item) }
    }

    fun closeFullscreen() {
        _uiState.update { it.copy(fullscreenImage = null) }
    }

    fun copyPromptToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Prompterra AI Prompt", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    fun downloadHdImage(context: Context, item: GenerationItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true) }
            Toast.makeText(context, "Downloading HD Image...", Toast.LENGTH_SHORT).show()

            val result = ImageSaver.downloadAndSaveImage(context, item.imageUrl, item.prompt)
            _uiState.update { it.copy(isDownloading = false) }

            result.onSuccess {
                Toast.makeText(
                    context,
                    "Saved to Pictures/PrompterraAI as prompterra-ai-${item.timestamp}.jpg",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { error ->
                Toast.makeText(
                    context,
                    "Download failed: ${error.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun shareImage(context: Context, item: GenerationItem) {
        ImageSaver.shareImage(context, item.imageUrl, item.prompt)
    }
}
