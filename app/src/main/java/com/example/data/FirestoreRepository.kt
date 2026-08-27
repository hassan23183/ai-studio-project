package com.example.data

import com.example.model.ArtStyle
import com.example.model.AspectRatioType
import com.example.model.GenerationItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class FirestoreRepository {
    private fun getFirestore(): FirebaseFirestore? {
        return try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveCreation(userId: String, item: GenerationItem): Result<Unit> {
        val firestore = getFirestore() ?: return Result.failure(Exception("Firestore not initialized"))
        return try {
            val data = hashMapOf(
                "id" to item.id,
                "prompt" to item.prompt,
                "fullPromptWithStyle" to item.fullPromptWithStyle,
                "style" to item.style.name,
                "aspectRatio" to item.aspectRatio.name,
                "width" to item.width,
                "height" to item.height,
                "seed" to item.seed,
                "imageUrl" to item.imageUrl,
                "timestamp" to item.timestamp
            )
            firestore.collection("users")
                .document(userId)
                .collection("creations")
                .document(item.id)
                .set(data)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserCreations(userId: String): Result<List<GenerationItem>> {
        val firestore = getFirestore() ?: return Result.failure(Exception("Firestore not initialized"))
        return try {
            val snapshot = firestore.collection("users")
                .document(userId)
                .collection("creations")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()

            val items = snapshot.documents.mapNotNull { doc ->
                try {
                    val styleName = doc.getString("style") ?: ArtStyle.REALISTIC.name
                    val ratioName = doc.getString("aspectRatio") ?: AspectRatioType.SQUARE.name
                    GenerationItem(
                        id = doc.getString("id") ?: doc.id,
                        prompt = doc.getString("prompt") ?: "",
                        fullPromptWithStyle = doc.getString("fullPromptWithStyle") ?: "",
                        style = runCatching { ArtStyle.valueOf(styleName) }.getOrDefault(ArtStyle.REALISTIC),
                        aspectRatio = runCatching { AspectRatioType.valueOf(ratioName) }.getOrDefault(AspectRatioType.SQUARE),
                        width = doc.getLong("width")?.toInt() ?: 1024,
                        height = doc.getLong("height")?.toInt() ?: 1024,
                        seed = doc.getLong("seed") ?: 0L,
                        imageUrl = doc.getString("imageUrl") ?: "",
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                } catch (e: Exception) {
                    null
                }
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
