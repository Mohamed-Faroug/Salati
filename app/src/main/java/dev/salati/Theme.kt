package dev.salati

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp

fun salatiTypography(arabic: Boolean): Typography {
    val base = Typography()
    if (!arabic) return base
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        displayMedium = base.displayMedium.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        displaySmall = base.displaySmall.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        headlineMedium = base.headlineMedium.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        titleLarge = base.titleLarge.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontFamily = arabicTitle, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = arabicBody, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = arabicBody, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontFamily = arabicBody, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontFamily = arabicBody, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontFamily = arabicBody, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontFamily = arabicBody, letterSpacing = 0.sp),
    )
}
