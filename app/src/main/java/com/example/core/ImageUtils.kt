package com.example.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ImageUtils {
  private const val MAX_DIMENSION_PX = 1024

  fun createTempCameraUri(context: Context): Uri {
    val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
    val imageFile = File(cameraDir, "aira_capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
  }

  fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
      val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
      }
      val rawWidth = boundsOptions.outWidth
      val rawHeight = boundsOptions.outHeight
      if (rawWidth <= 0 || rawHeight <= 0) return null

      var sampleSize = 1
      while (rawWidth / sampleSize > MAX_DIMENSION_PX * 2 || rawHeight / sampleSize > MAX_DIMENSION_PX * 2) {
        sampleSize *= 2
      }

      val decodeOptions = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }

      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
      } ?: return null

      val rotated = applyExifOrientation(context, uri, decoded)
      scaleDownIfNeeded(rotated, MAX_DIMENSION_PX)
    } catch (_: Exception) {
      null
    }
  }

  fun saveBitmapToGallery(context: Context, bitmap: Bitmap, prefix: String = "AIRA_Art"): Result<Uri> {
    return try {
      val filename = "${prefix}_${System.currentTimeMillis()}.png"
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, filename)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AIRA AI")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: return Result.failure(IllegalStateException("Could not create image record in MediaStore."))
        resolver.openOutputStream(uri)?.use { out ->
          if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            return Result.failure(IllegalStateException("Failed to write image bytes."))
          }
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        Result.success(uri)
      } else {
        val outDir = File(
          context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
          "AIRA_AI"
        ).apply { mkdirs() }
        val file = File(outDir, filename)
        FileOutputStream(file).use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        Result.success(uri)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    return try {
      val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL
        )
      } ?: ExifInterface.ORIENTATION_NORMAL

      val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
      if (degrees == 0f) return bitmap

      val matrix = Matrix().apply { postRotate(degrees) }
      val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      if (rotated != bitmap) bitmap.recycle()
      rotated
    } catch (_: Exception) {
      bitmap
    }
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val maxCurrent = max(bitmap.width, bitmap.height)
    if (maxCurrent <= maxDim) return bitmap
    val scale = maxDim.toFloat() / maxCurrent.toFloat()
    val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
    val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    if (scaled != bitmap) bitmap.recycle()
    return scaled
  }
}
