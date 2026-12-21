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
    Color(0xFF0EA5E9),
    Color(0xFF6366F1),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEC4899),
    Color(0xFF8B5CF6),
    Color(0xFF14B8A6),
    Color(0xFFF97316),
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

    val initial = remember(name) {
        name.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
    }
    val tint = remember(name, colors.primary) {
        if (name.isNotBlank()) {
            AVATAR_PALETTE[abs(name.hashCode()) % AVATAR_PALETTE.size]
        } else {
            colors.primary
        }
    }
    val bgBrush = remember(tint) {
        Brush.linearGradient(
            colors = listOf(
                tint.copy(alpha = 0.90f),
                tint.copy(alpha = 0.54f),
            )
        )
    }
    val borderStroke = remember(colors.glassBorderHighlight) {
        BorderStroke(1.dp, colors.glassBorderHighlight.copy(alpha = 0.78f))
    }

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brush = bgBrush)
            .border(border = borderStroke, shape = CircleShape)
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
        } else if (initial.isNotEmpty() && !initial[0].isDigit() && initial[0] != '+') {
            Text(
                text = initial,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.SemiBold,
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
