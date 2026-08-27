package com.example.model

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class AspectRatioType(
    val title: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
    val ratioValue: Float,
    val iconName: String
) {
    SQUARE("1:1 Square", "1024 × 1024 (Instagram, Avatars)", 1024, 1024, 1f, "crop_square"),
    LANDSCAPE("16:9 Landscape", "1024 × 576 (YouTube, Desktop, Wallpapers)", 1024, 576, 16f / 9f, "landscape"),
    PORTRAIT("9:16 Story/Reel", "576 × 1024 (TikTok, Reels, Stories)", 576, 1024, 9f / 16f, "stay_current_portrait"),
    STANDARD("4:3 Standard", "1024 × 768 (Classic Photos, Tablets)", 1024, 768, 4f / 3f, "aspect_ratio"),
    PHOTO_PORTRAIT("3:4 Portrait", "768 × 1024 (Portraits, Posters)", 768, 1024, 3f / 4f, "portrait")
}

enum class ArtStyle(
    val title: String,
    val promptSuffix: String,
    val description: String,
    val emoji: String
) {
    NONE("Natural", "", "Raw prompt without added styling", "✨"),
    REALISTIC("Realistic", ", photorealistic, ultra-detailed 8k resolution, highly detailed textures, dramatic realistic studio lighting, octane render, sharp focus masterpiece", "Photorealistic 8K detailing", "📸"),
    RENDER_3D("3D Render", ", 3D render, Pixar and Disney animated movie style, vivid volumetric lighting, detailed digital 3d sculpture, smooth octane render, vibrant depth", "Volumetric 3D animation style", "🧊"),
    ANIME("Anime", ", vibrant modern anime style, Makoto Shinkai aesthetic, Studio Ghibli inspired, high quality digital anime illustration, sharp lines, cinematic anime color palette", "Japanese animation aesthetic", "🌸"),
    CYBERPUNK("Cyberpunk", ", cyberpunk aesthetic, futuristic neon glow, neon city night rain reflections, synthwave, intricate high-tech details, dark moody atmosphere", "Futuristic neon city vibes", "⚡"),
    DIGITAL_ART("Digital Art", ", trending on Artstation, highly detailed digital concept art, dynamic composition, dramatic brushstrokes, fantasy masterpiece painting", "ArtStation concept art", "🎨")
}

data class GenerationItem(
    val id: String,
    val prompt: String,
    val fullPromptWithStyle: String,
    val style: ArtStyle,
    val aspectRatio: AspectRatioType,
    val width: Int,
    val height: Int,
    val seed: Long,
    val imageUrl: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        fun buildUrl(prompt: String, style: ArtStyle, aspectRatio: AspectRatioType, seed: Long): String {
            val combined = if (style.promptSuffix.isNotEmpty()) {
                "${prompt.trim()}${style.promptSuffix}"
            } else {
                prompt.trim()
            }
            val encodedPrompt = URLEncoder.encode(combined, StandardCharsets.UTF_8.toString()).replace("+", "%20")
            return "https://image.pollinations.ai/prompt/$encodedPrompt?width=${aspectRatio.width}&height=${aspectRatio.height}&seed=$seed&nologo=true"
        }
    }
}
