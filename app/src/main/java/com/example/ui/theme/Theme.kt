package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings

@Immutable
data class ClinicalStatusColors(
    val stableText: Color,
    val stableContainer: Color,
    val stableBorder: Color,
    val moderateText: Color,
    val moderateContainer: Color,
    val moderateBorder: Color,
    val criticalText: Color,
    val criticalContainer: Color,
    val criticalBorder: Color
)

private val LightClinicalStatusColors = ClinicalStatusColors(
    stableText = StableText,
    stableContainer = StableContainer,
    stableBorder = StableBorder,
    moderateText = ModerateText,
    moderateContainer = ModerateContainer,
    moderateBorder = ModerateBorder,
    criticalText = CriticalText,
    criticalContainer = CriticalContainer,
    criticalBorder = CriticalBorder
)

private val DarkClinicalStatusColors = ClinicalStatusColors(
    stableText = DarkStableText,
    stableContainer = DarkStableContainer,
    stableBorder = DarkStableBorder,
    moderateText = DarkModerateText,
    moderateContainer = DarkModerateContainer,
    moderateBorder = DarkModerateBorder,
    criticalText = DarkCriticalText,
    criticalContainer = DarkCriticalContainer,
    criticalBorder = DarkCriticalBorder
)

val LocalClinicalColors = staticCompositionLocalOf { LightClinicalStatusColors }

private val LightColorScheme = lightColorScheme(
    primary = MedicalNavy,
    onPrimary = Color.White,
    primaryContainer = MedicalNavyLight,
    onPrimaryContainer = MedicalNavyDark,
    secondary = MedicalSky,
    onSecondary = Color.White,
    secondaryContainer = MedicalSkyLight,
    onSecondaryContainer = MedicalNavyDark,
    tertiary = MedicalTeal,
    onTertiary = Color.White,
    tertiaryContainer = MedicalTealLight,
    onTertiaryContainer = Color(0xFF042F2E),
    background = ClinicalBackground,
    onBackground = ClinicalTextPrimary,
    surface = ClinicalSurface,
    onSurface = ClinicalTextPrimary,
    surfaceVariant = ClinicalSurfaceVariant,
    onSurfaceVariant = ClinicalTextSecondary,
    outline = ClinicalOutline,
    outlineVariant = ClinicalOutlineSubtle,
    error = CriticalText,
    onError = Color.White,
    errorContainer = CriticalContainer,
    onErrorContainer = CriticalText
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFD8ECF8),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF042130),
    secondaryContainer = Color(0xFF0E3954),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF0E3D38),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = DarkBackground,
    onBackground = Color(0xFFECF3F8),
    surface = DarkSurface,
    onSurface = Color(0xFFECF3F8),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF9FB6C8),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = DarkCriticalText,
    onError = Color(0xFF450A0A),
    errorContainer = DarkCriticalContainer,
    onErrorContainer = DarkCriticalText
)

val ClinicalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartCareTheme(
    language: AppLanguage = AppLanguage.AR,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val clinicalColors = if (darkTheme) DarkClinicalStatusColors else LightClinicalStatusColors
    val strings = if (language == AppLanguage.AR) ArabicStrings else EnglishStrings
    val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalClinicalColors provides clinicalColors,
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ClinicalShapes,
            content = content
        )
    }
}
