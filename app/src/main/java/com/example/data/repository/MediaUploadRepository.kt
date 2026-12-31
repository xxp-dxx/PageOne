package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.max

class MediaUploadRepository(
    private val context: Context,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    /**
     * Uploads an image to Firebase Storage when provisioned, and automatically falls back
     * to a size-capped compressed JPEG Data URI when Firebase Storage is not provisioned
     * so book covers, profile pictures, and diary photos never fail with bucket 404/403 errors.
     */
    suspend fun uploadImage(
        uid: String,
        uri: Uri,
        folder: String = "entries",
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val primary = uploadMediaInternal(
            uid = uid,
            uri = uri,
            path = "$folder/$uid/${UUID.randomUUID()}.jpg",
            onProgress = onProgress
        )
        if (primary.isSuccess) return primary

        // Fallback to compact JPEG Data URI safely within Firestore field & document limits
        return try {
            onProgress(0.45f)
            val maxDim = when (folder) {
                "avatars" -> 360
                "book_covers" -> 680
                else -> 640
            }
            val maxBytes = when (folder) {
                "avatars" -> 95_000
                "book_covers" -> 150_000
                else -> 95_000
            }
            val dataUri = encodeCompressedImageDataUri(uri, maxDimension = maxDim, maxBytes = maxBytes)
            onProgress(1f)
            Result.success(dataUri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(primary.exceptionOrNull() ?: e)
        }
    }

    suspend fun uploadVideo(
        uid: String,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        return uploadMediaInternal(
            uid = uid,
            uri = uri,
            path = "entries/$uid/videos/${UUID.randomUUID()}.mp4",
            onProgress = onProgress
        )
    }

    private suspend fun encodeCompressedImageDataUri(
        uri: Uri,
        maxDimension: Int,
        maxBytes: Int
    ): String = withContext(Dispatchers.IO) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: throw IllegalArgumentException("Unable to read selected image.")

        val rawW = boundsOpts.outWidth.coerceAtLeast(1)
        val rawH = boundsOpts.outHeight.coerceAtLeast(1)
        var sample = 1
        while (max(rawW / sample, rawH / sample) > maxDimension * 2) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalArgumentException("Could not decode image.")

        val scale = maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat()
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            ).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        try {
            val out = ByteArrayOutputStream()
            var quality = 82
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > maxBytes && quality > 38) {
                out.reset()
                quality -= 10
                resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$base64"
        } finally {
            if (!resized.isRecycled) resized.recycle()
        }
    }

    private suspend fun uploadMediaInternal(
        uid: String,
        uri: Uri,
        path: String,
        onProgress: (Float) -> Unit
    ): Result<String> {
        return try {
            require(uid.isNotBlank()) { "Sign in required before uploading media." }
            val ref = storage.reference.child(path)
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException("Unable to read selected media file."))

            val task = ref.putBytes(bytes)
            task.addOnProgressListener { snapshot ->
                val total = snapshot.totalByteCount.coerceAtLeast(1L)
                onProgress((snapshot.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }
            task.await()
            val url = ref.downloadUrl.await().toString()
            onProgress(1f)
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val friendly = if (e.message?.contains("Object does not exist", ignoreCase = true) == true ||
                e.message?.contains("bucket", ignoreCase = true) == true ||
                e.message?.contains("403", ignoreCase = true) == true ||
                e.message?.contains("404", ignoreCase = true) == true
            ) {
                IllegalStateException(
                    "Cloud video storage isn't enabled yet for this project.",
                    e
                )
            } else {
                e
            }
            Result.failure(friendly)
        }
    }
}
