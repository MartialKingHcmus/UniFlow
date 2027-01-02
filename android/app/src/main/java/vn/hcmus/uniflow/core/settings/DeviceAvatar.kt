package vn.hcmus.uniflow.core.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.net.Uri
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** Private, account-scoped avatar for builds without a Firebase Storage bucket. */
object DeviceAvatar {
    private fun file(context: Context, uid: String): File {
        val key = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(context.noBackupFilesDir, "avatars/$key.jpg")
    }

    fun uri(context: Context, uid: String): String? = file(context, uid).takeIf(File::isFile)?.let {
        Uri.fromFile(it).buildUpon().fragment(it.lastModified().toString()).build().toString()
    }

    suspend fun save(context: Context, uid: String, source: Uri): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source)) { decoder, info, _ ->
                val largest = maxOf(info.size.width, info.size.height)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                if (largest > 512) decoder.setTargetSize(
                    (info.size.width * (512f / largest)).toInt().coerceAtLeast(1),
                    (info.size.height * (512f / largest)).toInt().coerceAtLeast(1)
                )
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            requireNotNull(resolver.openInputStream(source)).use { BitmapFactory.decodeStream(it, null, bounds) }
            require(bounds.outWidth > 0 && bounds.outHeight > 0)
            val sample = Integer.highestOneBit((maxOf(bounds.outWidth, bounds.outHeight) / 256).coerceAtLeast(1))
            requireNotNull(requireNotNull(resolver.openInputStream(source)).use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            })
        }
        try {
            val target = file(context, uid)
            target.parentFile?.mkdirs()
            val atomic = AtomicFile(target)
            val out = atomic.startWrite()
            try {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out))
                atomic.finishWrite(out)
            } catch (failure: Exception) {
                atomic.failWrite(out)
                throw failure
            }
            requireNotNull(uri(context, uid))
        } finally {
            bitmap.recycle()
        }
    }
}
