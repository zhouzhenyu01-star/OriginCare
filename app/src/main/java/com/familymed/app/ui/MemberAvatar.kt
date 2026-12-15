package com.familymed.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.familymed.app.scanner.DocumentScannerEngine
import com.familymed.app.security.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class AvatarPreset(
    val key: String,
    val label: String,
    val bgColor: Color,
    val shirtColor: Color,
    val hairColor: Color,
    val skinColor: Color = Color(0xFFFFDEC7)
)

object MemberAvatars {
    val PRESETS: List<AvatarPreset> = listOf(
        AvatarPreset("dad", "爸爸", Color(0xFFE0F2FE), Color(0xFF0F766E), Color(0xFF1E293B)),
        AvatarPreset("mom", "妈妈", Color(0xFFFCE7F3), Color(0xFFE11D48), Color(0xFF3F2316)),
        AvatarPreset("grandpa", "爷爷", Color(0xFFEDE9FE), Color(0xFF475569), Color(0xFFCBD5E1)),
        AvatarPreset("grandma", "奶奶", Color(0xFFFEF3C7), Color(0xFFD97706), Color(0xFFCBD5E1)),
        AvatarPreset("boy", "男孩", Color(0xFFDCFCE7), Color(0xFF2563EB), Color(0xFF1E293B)),
        AvatarPreset("girl", "女孩", Color(0xFFFFEDD5), Color(0xFFEC4899), Color(0xFF3F2316))
    )

    fun inferPresetKey(relation: String, gender: String): String {
        val r = relation.trim()
        val g = gender.trim()
        return when {
            r.contains("爷") || r.contains("外公") || r.contains("姥爷") -> "grandpa"
            r.contains("奶") || r.contains("外婆") || r.contains("姥姥") -> "grandma"
            r.contains("女儿") || r.contains("女宝") || r.contains("妹") -> "girl"
            r.contains("儿子") || r.contains("男宝") || r.contains("弟") -> "boy"
            r.contains("宝") -> if (g.contains("男")) "boy" else "girl"
            r.contains("妈") || r.contains("母") || r.contains("妻") || r.contains("老婆") -> "mom"
            r.contains("爸") || r.contains("父") || r.contains("夫") || r.contains("老公") -> "dad"
            g.contains("女") -> "mom"
            else -> "dad"
        }
    }

    fun presetFor(key: String, relation: String, gender: String): AvatarPreset {
        val target = key.ifBlank { inferPresetKey(relation, gender) }
        return PRESETS.firstOrNull { it.key == target } ?: PRESETS.first()
    }

    suspend fun saveCustomAvatar(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = DocumentScannerEngine.loadNormalizedBitmap(context, uri) ?: return@runCatching null
            val side = minOf(raw.width, raw.height)
            val x = (raw.width - side) / 2
            val y = (raw.height - side) / 2
            val cropped = Bitmap.createBitmap(raw, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(cropped, 400, 400, true)
            if (cropped !== raw) cropped.recycle()
            raw.recycle()

            val fileName = "avatar_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val dest = File(BackupManager.reportsDir(context), fileName)
            DocumentScannerEngine.saveCompressedJpeg(scaled, dest, quality = 86)
            scaled.recycle()
            "file:$fileName"
        }.getOrNull()
    }
}

@Composable
fun MemberAvatarView(
    avatarKey: String,
    relation: String,
    gender: String,
    size: Dp = 48.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)

    val customFile = remember(avatarKey) {
        if (avatarKey.startsWith("file:")) {
            val f = File(BackupManager.reportsDir(context), avatarKey.removePrefix("file:"))
            if (f.exists()) f else null
        } else null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
    ) {
        if (customFile != null) {
            AsyncImage(
                model = customFile,
                contentDescription = "成员头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val preset = MemberAvatars.presetFor(avatarKey, relation, gender)
            PresetAvatarIllustration(preset = preset, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun PresetAvatarIllustration(
    preset: AvatarPreset,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.background(preset.bgColor)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Shoulders / Shirt
        drawRoundRect(
            color = preset.shirtColor,
            topLeft = Offset(w * 0.16f, h * 0.68f),
            size = Size(w * 0.68f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.34f, w * 0.34f)
        )

        // Back hair for mom / grandma / girl
        when (preset.key) {
            "mom" -> {
                drawRoundRect(
                    color = preset.hairColor,
                    topLeft = Offset(w * 0.22f, h * 0.20f),
                    size = Size(w * 0.56f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.26f, w * 0.26f)
                )
            }
            "grandma" -> {
                // Top bun
                drawCircle(color = preset.hairColor, radius = w * 0.13f, center = Offset(cx, h * 0.16f))
                drawCircle(color = preset.hairColor, radius = w * 0.24f, center = Offset(cx, h * 0.38f))
            }
            "girl" -> {
                // Cute twin buns
                drawCircle(color = preset.hairColor, radius = w * 0.12f, center = Offset(w * 0.24f, h * 0.24f))
                drawCircle(color = preset.hairColor, radius = w * 0.12f, center = Offset(w * 0.76f, h * 0.24f))
                // Small pink hair ties
                drawCircle(color = Color(0xFFF472B6), radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.28f))
                drawCircle(color = Color(0xFFF472B6), radius = w * 0.045f, center = Offset(w * 0.70f, h * 0.28f))
            }
        }

        // Neck
        drawRect(
            color = preset.skinColor,
            topLeft = Offset(cx - w * 0.07f, h * 0.58f),
            size = Size(w * 0.14f, h * 0.14f)
        )

        // Head
        val headRadius = if (preset.key == "boy" || preset.key == "girl") w * 0.22f else w * 0.21f
        val headY = h * 0.42f
        drawCircle(
            color = preset.skinColor,
            radius = headRadius,
            center = Offset(cx, headY)
        )

        // Top hair / bangs
        val hairPath = Path().apply {
            moveTo(cx - headRadius, headY - headRadius * 0.1f)
            cubicTo(
                cx - headRadius, headY - headRadius * 1.15f,
                cx + headRadius, headY - headRadius * 1.15f,
                cx + headRadius, headY - headRadius * 0.1f
            )
            cubicTo(
                cx + headRadius * 0.4f, headY - headRadius * 0.45f,
                cx - headRadius * 0.4f, headY - headRadius * 0.45f,
                cx - headRadius, headY - headRadius * 0.1f
            )
            close()
        }
        drawPath(hairPath, color = preset.hairColor)

        // Eyes
        val eyeColor = Color(0xFF1E293B)
        drawCircle(color = eyeColor, radius = w * 0.024f, center = Offset(cx - w * 0.075f, headY + h * 0.01f))
        drawCircle(color = eyeColor, radius = w * 0.024f, center = Offset(cx + w * 0.075f, headY + h * 0.01f))

        // Glasses for grandpa & grandma
        if (preset.key == "grandpa" || preset.key == "grandma") {
            val glassColor = Color(0xFF475569)
            drawCircle(
                color = glassColor,
                radius = w * 0.065f,
                center = Offset(cx - w * 0.075f, headY + h * 0.01f),
                style = Stroke(width = w * 0.022f)
            )
            drawCircle(
                color = glassColor,
                radius = w * 0.065f,
                center = Offset(cx + w * 0.075f, headY + h * 0.01f),
                style = Stroke(width = w * 0.022f)
            )
            drawLine(
                color = glassColor,
                start = Offset(cx - w * 0.01f, headY + h * 0.01f),
                end = Offset(cx + w * 0.01f, headY + h * 0.01f),
                strokeWidth = w * 0.022f
            )
        }

        // Gentle smile
        val smilePath = Path().apply {
            moveTo(cx - w * 0.055f, headY + h * 0.085f)
            quadraticTo(cx, headY + h * 0.135f, cx + w * 0.055f, headY + h * 0.085f)
        }
        drawPath(
            path = smilePath,
            color = Color(0xFF9A3412),
            style = Stroke(width = w * 0.024f, cap = StrokeCap.Round)
        )
    }
}
