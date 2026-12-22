package org.fossify.phone.compose.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fossify.phone.compose.theme.LocalPhoneColors
import kotlin.math.abs

private object AvatarBitmapCache {
    val cache = LruCache<String, ImageBitmap>(80)
}

private val AVATAR_PALETTE = listOf(
    Color(0xFF007A55), // Deep emerald
    Color(0xFF1E88E5), // Royal blue
    Color(0xFF00897B), // Teal
    Color(0xFF5C6BC0), // Indigo
    Color(0xFFC07A10), // Warm amber
    Color(0xFF7E57C2), // Purple
    Color(0xFF2E7D32), // Forest green
    Color(0xFF455A64), // Slate
    Color(0xFFD81B60), // Rose
    Color(0xFF0097A7), // Cyan
)

@Composable
fun ContactAvatar(
    name: String,
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = LocalPhoneColors.current

    val bitmap: ImageBitmap? = if (photoUri.isNullOrBlank()) {
        null
    } else {
        val loaded by produceState<ImageBitmap?>(
            initialValue = AvatarBitmapCache.cache.get(photoUri),
            key1 = photoUri,
        ) {
            AvatarBitmapCache.cache.get(photoUri)?.let { cached ->
                value = cached
                return@produceState
            }
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(photoUri)
                    val rawBitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                            decoder.setTargetSize(220, 220)
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }
                    rawBitmap?.asImageBitmap()
                }.getOrNull()
            }
            if (decoded != null) {
                AvatarBitmapCache.cache.put(photoUri, decoded)
            }
            value = decoded
        }
        loaded
    }

    val initials = remember(name) {
        val words = name.trim().split(Regex("[\\s-]+")).filter { it.isNotBlank() }
        when {
            words.size >= 2 -> {
                val first = words[0].firstOrNull { it.isLetter() } ?: words[0].firstOrNull()
                val second = words[1].firstOrNull { it.isLetter() } ?: words[1].firstOrNull()
                if (first != null && second != null) {
                    "${first.uppercaseChar()}${second.uppercaseChar()}"
                } else {
                    words[0].take(2).uppercase()
                }
            }
            words.size == 1 && words[0].isNotBlank() -> {
                val clean = words[0].filter { it.isLetter() }
                if (clean.length >= 2 && words[0].length <= 3) {
                    clean.take(2).uppercase()
                } else {
                    words[0].first().uppercaseChar().toString()
                }
            }
            else -> ""
        }
    }

    val tint = remember(name, colors.primary) {
        if (name.isNotBlank()) {
            AVATAR_PALETTE[abs(name.hashCode()) % AVATAR_PALETTE.size]
        } else {
            colors.primary
        }
    }

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint)
            .then(clickMod),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (initials.isNotEmpty() && !initials[0].isDigit() && initials[0] != '+') {
            Text(
                text = initials,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (initials.length > 1) (size.value * 0.38f).sp else (size.value * 0.44f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = name,
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}
