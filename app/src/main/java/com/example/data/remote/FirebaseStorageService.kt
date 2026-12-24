package com.example.data.remote

import android.content.Context
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Firebase Cloud Storage helper enforcing zero-permission SAF Uri uploads,
 * MIME allowlist, 15 MB cap, and safe path confinement matching storage.rules.
 */
object FirebaseStorageService {
    private const val MAX_BYTES = 15L * 1024L * 1024L
    private val ALLOWED_MIMES = setOf(
        "application/pdf",
        "image/jpeg",
        "image/png",
        "image/webp",
        "text/csv",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    )

    suspend fun uploadDocument(
        context: Context,
        uri: Uri,
        ownerType: String,
        ownerId: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
    ): Result<String> {
        return try {
            check(Firebase.auth.currentUser != null) { "Authentication required for cloud upload." }
            require(sizeBytes in 1..MAX_BYTES) { "File size must be between 1 byte and 15 MB." }
            require(mimeType in ALLOWED_MIMES) { "Unsupported file type: $mimeType" }

            val safeOwnerType = ownerType.lowercase().replace(Regex("[^a-z0-9_]"), "")
            val safeOwnerId = ownerId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(80).ifBlank { "general" }
            val safeFile = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(110)
            val path = "itfi/$safeOwnerType/$safeOwnerId/$safeFile"

            val ref = Firebase.storage.reference.child(path)
            ref.putFile(uri).await()
            Result.success(path)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
