package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.OpalBorderSubtle
import com.example.ui.theme.OpalGlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AppIconBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(128)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: ImageBitmap) {
        cache.put(packageName, bitmap)
    }
}

private fun Drawable.toBoundedBitmap(sizePx: Int): Bitmap? {
    val safeSize = sizePx.coerceIn(48, 128)
    if (this is BitmapDrawable) {
        val existing = bitmap
        if (existing != null && !existing.isRecycled && existing.width > 0 && existing.height > 0) {
            return if (existing.width <= 144 && existing.height <= 144) {
                existing
            } else {
                Bitmap.createScaledBitmap(existing, safeSize, safeSize, true)
            }
        }
    }
    val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return out
}

@Composable
fun AppPackageIcon(
    packageName: String?,
    appName: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = 11.dp,
    badgeColor: Color = AccentTeal,
    showStatusDot: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = remember(size, density) {
        with(density) { size.roundToPx().coerceIn(48, 128) }
    }

    val cachedBitmap = remember(packageName) {
        packageName?.takeIf { it.isNotBlank() }?.let { AppIconBitmapCache.get(it) }
    }

    val loadedIcon by produceState<ImageBitmap?>(
        initialValue = cachedBitmap,
        key1 = packageName,
        key2 = targetPx
    ) {
        if (cachedBitmap != null || packageName.isNullOrBlank()) {
            value = cachedBitmap
            return@produceState
        }
        val resolved = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawable.toBoundedBitmap(targetPx)?.asImageBitmap()
            }.getOrNull()
        }
        if (resolved != null) {
            AppIconBitmapCache.put(packageName, resolved)
        }
        value = resolved
    }

    val shape = RoundedCornerShape(cornerRadius)
    val monogram = remember(appName) {
        val words = appName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
            words.size == 1 && words[0].length >= 2 -> words[0].take(2).uppercase()
            words.size == 1 -> words[0].take(1).uppercase()
            else -> "A"
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (loadedIcon != null) {
            Image(
                bitmap = loadedIcon!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .border(0.75.dp, OpalBorderSubtle, shape)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                badgeColor.copy(alpha = 0.24f),
                                OpalGlassCard
                            )
                        )
                    )
                    .border(0.75.dp, badgeColor.copy(alpha = 0.35f), shape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = monogram,
                    fontFamily = EditorialSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp,
                    color = MonoPureWhite
                )
            }
        }

        if (showStatusDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MonoPureBlack),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
    }
}
