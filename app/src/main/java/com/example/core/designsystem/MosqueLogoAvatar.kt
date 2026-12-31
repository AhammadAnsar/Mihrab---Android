package com.example.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the mosque's user-chosen local profile photo when present,
 * or falls back cleanly to the refined Quiet Sanctuary architectural Mihrab arch emblem.
 * Loads bitmaps strictly on Dispatchers.IO with bounded sampling.
 */
@Composable
fun MosqueLogoAvatar(
    logoPath: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
    archColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.secondary
) {
    val shape = RoundedCornerShape(14.dp)
    var bitmap by remember(logoPath) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(logoPath) {
        bitmap = if (logoPath.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(logoPath)
                    if (!file.exists() || !file.isFile) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    var sample = 1
                    while (maxDim / sample > 512) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MihrabArchMark(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.16f),
                archColor = archColor,
                accentColor = accentColor
            )
        }
    }
}

/**
 * Copies a Photo Picker URI into app-private storage as a bounded JPEG (max 512px)
 * so the mosque profile image persists offline without requiring storage permissions.
 */
suspend fun saveMosqueLogoFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > 512) sample *= 2

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null

        val outFile = File(context.filesDir, "mosque_logo_${System.currentTimeMillis()}.jpg")
        // Clean previous logo files in app-private dir
        context.filesDir.listFiles { f -> f.name.startsWith("mosque_logo_") && f.name.endsWith(".jpg") }
            ?.forEach { old -> old.delete() }

        FileOutputStream(outFile).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
            out.flush()
        }
        decoded.recycle()
        outFile.absolutePath
    }.getOrNull()
}
