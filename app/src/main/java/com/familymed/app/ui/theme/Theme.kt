package com.familymed.app.ui.theme

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class StyleBColors(
    val isDark: Boolean,
    val canvas: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val primaryText: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerText: Color,
    val warning: Color,
    val warningSoft: Color,
    val warningText: Color,
    val indigo: Color,
    val indigoSoft: Color,
    val blue: Color,
    val blueSoft: Color,
    val pillNavBg: Color,
    val pillNavBorder: Color,
    val pillActiveBg: Color,
    val pillActiveText: Color,
    val pillInactiveText: Color,
    val chartGrid: Color,
    val chartRefBand: Color,
    val chartRefBorder: Color,
    val chartFillTop: Color,
    val chartAxisTextHex: String,
    val chartValueTextHex: String
)

val StyleBLightPalette = StyleBColors(
    isDark = false,
    canvas = Color(0xFFFAF8F4),            // Warm Morandi alabaster
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFECE7DF),
    subtleSurface = Color(0xFFF3EFE8),
    primary = Color(0xFF2A7F76),           // Sage teal
    onPrimary = Color.White,
    primarySoft = Color(0xFFE6F4F1),
    primaryText = Color(0xFF1F635C),
    textPrimary = Color(0xFF1C1917),
    textSecondary = Color(0xFF78716C),
    textTertiary = Color(0xFFA8A29E),
    danger = Color(0xFFD9534F),
    dangerSoft = Color(0xFFFDECEC),
    dangerText = Color(0xFFB91C1C),
    warning = Color(0xFFD97757),           // Terracotta warm accent
    warningSoft = Color(0xFFFDF0EA),
    warningText = Color(0xFFB45309),
    indigo = Color(0xFF5B5BD6),
    indigoSoft = Color(0xFFEEEDFC),
    blue = Color(0xFF2563EB),
    blueSoft = Color(0xFFEFF6FF),
    pillNavBg = Color(0xEB1C1917),         // Sleek dark pill floating on warm alabaster
    pillNavBorder = Color(0x1FFFFFFF),
    pillActiveBg = Color(0xFFFAF8F4),
    pillActiveText = Color(0xFF1C1917),
    pillInactiveText = Color(0xFFA8A29E),
    chartGrid = Color(0xFFF0ECE4),
    chartRefBand = Color(0x1F2A7F76),
    chartRefBorder = Color(0x552A7F76),
    chartFillTop = Color(0x382A7F76),
    chartAxisTextHex = "#78716C",
    chartValueTextHex = "#1C1917"
)

val StyleBDarkPalette = StyleBColors(
    isDark = true,
    canvas = Color(0xFF0F1419),            // Deep sleek slate charcoal
    cardSurface = Color(0xFF1A222C),
    cardBorder = Color(0x17FFFFFF),        // Subtle luminous hairline
    subtleSurface = Color(0xFF232D3B),
    primary = Color(0xFF4FD1C5),           // Luminous mint teal
    onPrimary = Color(0xFF0F1419),
    primarySoft = Color(0x264FD1C5),
    primaryText = Color(0xFF4FD1C5),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textTertiary = Color(0xFF64748B),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0x29F87171),
    dangerText = Color(0xFFFCA5A5),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0x26FBBF24),
    warningText = Color(0xFFFCD34D),
    indigo = Color(0xFF818CF8),
    indigoSoft = Color(0x26818CF8),
    blue = Color(0xFF60A5FA),
    blueSoft = Color(0x2660A5FA),
    pillNavBg = Color(0xEB1A222C),
    pillNavBorder = Color(0x1FFFFFFF),
    pillActiveBg = Color(0xFF4FD1C5),
    pillActiveText = Color(0xFF0F1419),
    pillInactiveText = Color(0xFF94A3B8),
    chartGrid = Color(0x1AFFFFFF),
    chartRefBand = Color(0x224FD1C5),
    chartRefBorder = Color(0x664FD1C5),
    chartFillTop = Color(0x3D4FD1C5),
    chartAxisTextHex = "#94A3B8",
    chartValueTextHex = "#F1F5F9"
)

val LocalStyleBColors = staticCompositionLocalOf { StyleBDarkPalette }

object ThemePreferenceStore {
    private const val PREFS = "family_med_theme_prefs"
    private const val KEY_DARK = "is_dark_mode"

    fun loadDarkMode(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DARK, true)

    fun saveDarkMode(context: Context, isDark: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK, isDark)
            .apply()
    }
}

private val FamilyMedTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val FamilyMedShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FamilyMedTheme(
    darkTheme: Boolean = true,
    isChinese: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) StyleBDarkPalette else StyleBLightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primaryText,
            secondary = palette.warning,
            onSecondary = Color(0xFF0F1419),
            tertiary = palette.blue,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.cardSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.subtleSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = Color(0xFF334155),
            outlineVariant = palette.cardBorder,
            error = palette.danger,
            onError = Color(0xFF0F1419),
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.dangerText
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primaryText,
            secondary = palette.warning,
            onSecondary = Color.White,
            tertiary = palette.blue,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.cardSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.subtleSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = Color(0xFFD6D3CD),
            outlineVariant = palette.cardBorder,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.dangerText
        )
    }

    CompositionLocalProvider(
        LocalStyleBColors provides palette,
        LocalIsChinese provides isChinese
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FamilyMedTypography,
            shapes = FamilyMedShapes,
            content = content
        )
    }
}

@Composable
fun AppleCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 24.dp,
    containerColor: Color = LocalStyleBColors.current.cardSurface,
    borderColor: Color = LocalStyleBColors.current.cardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = BorderStroke(1.dp, borderColor)
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    val elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation,
            content = content
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation,
            content = content
        )
    }
}

@Composable
fun ApplePillBadge(
    text: String,
    backgroundColor: Color = LocalStyleBColors.current.primarySoft,
    contentColor: Color = LocalStyleBColors.current.primaryText,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = maxLines,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun AppleEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val c = LocalStyleBColors.current
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(c.primarySoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
