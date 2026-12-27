package com.sadhna.tracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Shared Vedic / Tantric Paper & Ink Brand Palette
val DeepMaroon = Color(0xFF6D2E1E)
val DeepMaroonDark = Color(0xFF4B1E13)
val WarmSaffronGold = Color(0xFFE6B86A)

@Immutable
data class SadhnaColors(
    val isDark: Boolean,
    val headerBg: Color,
    val headerContent: Color,
    val headerGoldRule: Color,
    val paperCanvas: Color,
    val paperSheet: Color,
    val paperUnderSheet: Color,
    val paperParchment: Color,
    val paperBorder: Color,
    val paperRule: Color,
    val paperStampBg: Color,
    val primaryAccent: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val actionButtonBg: Color,
    val actionButtonText: Color,
    val goldAccent: Color,
    val goldContainer: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val kumkumMet: Color,
    val kumkumContainer: Color,
    val onKumkumContainer: Color,
    val warmAmber: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val errorCrimson: Color,
    val errorContainer: Color
)

val LightPaperColors = SadhnaColors(
    isDark = false,
    headerBg = DeepMaroon,
    headerContent = Color(0xFFFDF8F5),
    headerGoldRule = WarmSaffronGold,
    paperCanvas = Color(0xFFFDF8F5),
    paperSheet = Color(0xFFFAF3EE),
    paperUnderSheet = Color(0xFFEADCD2),
    paperParchment = Color(0xFFF5E9E0),
    paperBorder = Color(0xFFDECFC4),
    paperRule = Color(0xFFE7D9CE),
    paperStampBg = Color(0xFFF3E6DC),
    primaryAccent = DeepMaroon,
    primaryContainer = Color(0xFFF3DDD6),
    onPrimaryContainer = Color(0xFF3E150B),
    actionButtonBg = DeepMaroon,
    actionButtonText = Color(0xFFFDF8F5),
    goldAccent = WarmSaffronGold,
    goldContainer = Color(0xFFFAF0DC),
    inkPrimary = Color(0xFF2A1914),
    inkSecondary = Color(0xFF685049),
    inkMuted = Color(0xFF947D75),
    kumkumMet = Color(0xFFC23F24),
    kumkumContainer = Color(0xFFFBEAE5),
    onKumkumContainer = Color(0xFF6B1D0E),
    warmAmber = Color(0xFFD99A2B),
    amberContainer = Color(0xFFFCF2DF),
    onAmberContainer = Color(0xFF5A3D08),
    errorCrimson = Color(0xFFA62B21),
    errorContainer = Color(0xFFFCE8E6)
)

val DarkPaperColors = SadhnaColors(
    isDark = true,
    headerBg = DeepMaroonDark,
    headerContent = Color(0xFFF9EFE8),
    headerGoldRule = WarmSaffronGold,
    paperCanvas = Color(0xFF191311),
    paperSheet = Color(0xFF241B18),
    paperUnderSheet = Color(0xFF110C0B),
    paperParchment = Color(0xFF2D201B),
    paperBorder = Color(0xFF42322D),
    paperRule = Color(0xFF362823),
    paperStampBg = Color(0xFF30231F),
    primaryAccent = Color(0xFFE6B86A),
    primaryContainer = Color(0xFF4A251A),
    onPrimaryContainer = Color(0xFFF8DFD4),
    actionButtonBg = Color(0xFF8C3B27),
    actionButtonText = Color(0xFFFDF8F5),
    goldAccent = WarmSaffronGold,
    goldContainer = Color(0xFF3A2D1A),
    inkPrimary = Color(0xFFF5EBE4),
    inkSecondary = Color(0xFFCBB8AE),
    inkMuted = Color(0xFF9A847C),
    kumkumMet = Color(0xFFEB7B61),
    kumkumContainer = Color(0xFF3E2019),
    onKumkumContainer = Color(0xFFFCDAD1),
    warmAmber = Color(0xFFF0B952),
    amberContainer = Color(0xFF382A13),
    onAmberContainer = Color(0xFFFCE2AE),
    errorCrimson = Color(0xFFE57368),
    errorContainer = Color(0xFF3D1D1A)
)
