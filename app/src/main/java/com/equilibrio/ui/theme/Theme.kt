package com.equilibrio.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.equilibrio.model.CosmeticCatalog
import com.equilibrio.model.ScoreTier

private val LightColorScheme = lightColorScheme(
  primary = SageAccent,
  onPrimary = OnSageAccent,
  primaryContainer = SageContainerLight,
  onPrimaryContainer = OnSageContainerLight,
  secondary = TextPrimaryLight,
  onSecondary = CanvasBackgroundLight,
  secondaryContainer = SurfaceVariantLight,
  onSecondaryContainer = TextPrimaryLight,
  tertiary = SageAccentMuted,
  onTertiary = CanvasBackgroundLight,
  tertiaryContainer = SurfaceContainerHighLight,
  onTertiaryContainer = TextPrimaryLight,
  background = CanvasBackgroundLight,
  onBackground = TextPrimaryLight,
  surface = SurfaceCardLight,
  onSurface = TextPrimaryLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = TextSecondaryLight,
  surfaceTint = Color.Transparent,
  surfaceContainerLowest = SurfaceCardLight,
  surfaceContainerLow = CanvasBackgroundLight,
  surfaceContainer = SurfaceVariantLight,
  surfaceContainerHigh = SurfaceContainerHighLight,
  surfaceContainerHighest = SurfaceContainerHighLight,
  outline = DividerLight,
  outlineVariant = DividerLight,
  scrim = ScrimLight,
  error = AlertTextLight,
  onError = SurfaceCardLight,
  errorContainer = AlertContainerLight,
  onErrorContainer = AlertStrongTextLight
)

private val DarkColorScheme = darkColorScheme(
  primary = SageAccent,
  onPrimary = OnSageAccent,
  primaryContainer = SageContainerDark,
  onPrimaryContainer = OnSageContainerDark,
  secondary = TextPrimaryDark,
  onSecondary = CanvasBackgroundDark,
  secondaryContainer = SurfaceVariantDark,
  onSecondaryContainer = TextPrimaryDark,
  tertiary = SageAccentSoft,
  onTertiary = CanvasBackgroundDark,
  tertiaryContainer = SurfaceContainerHighDark,
  onTertiaryContainer = TextPrimaryDark,
  background = CanvasBackgroundDark,
  onBackground = TextPrimaryDark,
  surface = SurfaceCardDark,
  onSurface = TextPrimaryDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = TextSecondaryDark,
  surfaceTint = Color.Transparent,
  surfaceContainerLowest = CanvasBackgroundDark,
  surfaceContainerLow = SurfaceCardDark,
  surfaceContainer = SurfaceVariantDark,
  surfaceContainerHigh = SurfaceContainerHighDark,
  surfaceContainerHighest = SurfaceContainerHighDark,
  outline = DividerDark,
  outlineVariant = DividerDark,
  scrim = ScrimDark,
  error = AlertTextDark,
  onError = CanvasBackgroundDark,
  errorContainer = AlertContainerDark,
  onErrorContainer = AlertStrongTextDark
)

@Immutable
data class EquilibrioColors(
  val canvasBackground: Color,
  val surfaceCard: Color,
  val surfaceVariant: Color,
  val surfaceElevated: Color,
  val border: Color,
  val hairlineBorder: Color,
  val ctaPill: Color,
  val onCtaPill: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textTertiary: Color,
  val accentPrimary: Color,
  val onAccentPrimary: Color,
  val accentText: Color,
  val secondaryAccent: Color,
  val secondaryContainer: Color,
  val onSecondaryContainer: Color,
  val heroSurface: Color,
  val onHeroSurface: Color,
  val heroBorder: Color,
  val completedCard: Color,
  val offDayCard: Color,
  val completedBorder: Color,
  val completedBadge: Color,
  val completedContent: Color,
  val completedTitle: Color,
  val completedSubtitle: Color,
  val successContainer: Color,
  val successBadge: Color,
  val successBorder: Color,
  val successText: Color,
  val successStrongText: Color,
  val successBodyText: Color,
  val warningContainer: Color,
  val warningBorder: Color,
  val warningText: Color,
  val warningAccent: Color,
  val streakFlame: Color,
  val infoContainer: Color,
  val infoBorder: Color,
  val infoIcon: Color,
  val infoText: Color,
  val alertContainer: Color,
  val alertBadge: Color,
  val alertBorder: Color,
  val alertText: Color,
  val alertStrongText: Color,
  val alertSubtitle: Color,
  val radarDashed: Color,
  val radarLegendDashed: Color,
  val radarVertexRing: Color,
  val scrim: Color,
  val iconChipBg: Color,
  val avatarWarmBg: Color,
  val avatarWarmFg: Color,
  val heroGold: Color,
  val heroFrost: Color,
  val loginCanvas: Color,
  val loginSquare: Color,
  val loginInk: Color,
  val loginOnInk: Color,
  val loginMuted: Color,
  val dimAutoestima: Color,
  val dimEjercicio: Color,
  val dimDescanso: Color,
  val dimRelaciones: Color,
  val dimHobbies: Color,
  val dimExcelencia: Color,
  val tierCritical: Color,
  val tierDeveloping: Color,
  val tierSolid: Color,
  val tierExceptional: Color
) {
  fun dimensionColor(index: Int): Color = when (index) {
    0 -> dimAutoestima
    1 -> dimEjercicio
    2 -> dimDescanso
    3 -> dimRelaciones
    4 -> dimHobbies
    5 -> dimExcelencia
    else -> accentPrimary
  }

  fun scoreTierColor(tier: ScoreTier): Color = when (tier) {
    ScoreTier.CRITICAL -> tierCritical
    ScoreTier.DEVELOPING -> tierDeveloping
    ScoreTier.SOLID -> tierSolid
    ScoreTier.EXCEPTIONAL -> tierExceptional
  }
}

private val LightEquilibrioColors = EquilibrioColors(
  canvasBackground = CanvasBackgroundLight,
  surfaceCard = SurfaceCardLight,
  surfaceVariant = SurfaceVariantLight,
  surfaceElevated = SurfaceContainerHighLight,
  border = DividerLight,
  hairlineBorder = HairlineBorderLight,
  ctaPill = CtaPillLight,
  onCtaPill = OnCtaPillLight,
  textPrimary = TextPrimaryLight,
  textSecondary = TextSecondaryLight,
  textTertiary = TextTertiaryLight,
  accentPrimary = SageAccent,
  onAccentPrimary = OnSageAccent,
  accentText = SageTextLight,
  secondaryAccent = SageTextLight,
  secondaryContainer = SageContainerLight,
  onSecondaryContainer = OnSageContainerLight,
  heroSurface = HeroSurfaceLight,
  onHeroSurface = OnHeroSurfaceLight,
  heroBorder = HairlineBorderLight,
  completedCard = CompletedCardLight,
  offDayCard = OffDayCardLight,
  completedBorder = CompletedBorderLight,
  completedBadge = CompletedBadgeBgLight,
  completedContent = CompletedContentLight,
  completedTitle = CompletedTitleLight,
  completedSubtitle = CompletedSubtitleLight,
  successContainer = SuccessContainerLight,
  successBadge = SuccessBadgeLight,
  successBorder = SuccessBorderLight,
  successText = SuccessTextLight,
  successStrongText = SuccessStrongTextLight,
  successBodyText = SuccessBodyTextLight,
  warningContainer = WarningContainerLight,
  warningBorder = WarningBorderLight,
  warningText = WarningTextLight,
  warningAccent = WarningAccentLight,
  streakFlame = StreakFlameLight,
  infoContainer = InfoContainerLight,
  infoBorder = InfoBorderLight,
  infoIcon = InfoIconLight,
  infoText = InfoTextLight,
  alertContainer = AlertContainerLight,
  alertBadge = AlertBadgeLight,
  alertBorder = AlertBorderLight,
  alertText = AlertTextLight,
  alertStrongText = AlertStrongTextLight,
  alertSubtitle = AlertSubtitleLight,
  radarDashed = RadarDashedLight,
  radarLegendDashed = RadarLegendDashedLight,
  radarVertexRing = RadarVertexRingLight,
  scrim = ScrimLight,
  iconChipBg = IconChipBgLight,
  avatarWarmBg = AvatarWarmBgLight,
  avatarWarmFg = AvatarWarmFgLight,
  heroGold = HeroGold,
  heroFrost = HeroFrost,
  loginCanvas = LoginEditorialCanvasLight,
  loginSquare = LoginEditorialSquareLight,
  loginInk = LoginEditorialInkLight,
  loginOnInk = LoginEditorialOnInkLight,
  loginMuted = LoginEditorialMutedLight,
  dimAutoestima = ColorDim0Light,
  dimEjercicio = ColorDim1Light,
  dimDescanso = ColorDim2Light,
  dimRelaciones = ColorDim3Light,
  dimHobbies = ColorDim4Light,
  dimExcelencia = ColorDim5Light,
  tierCritical = TierCriticalLight,
  tierDeveloping = TierDevelopingLight,
  tierSolid = TierSolidLight,
  tierExceptional = TierExceptionalLight
)

private val DarkEquilibrioColors = EquilibrioColors(
  canvasBackground = CanvasBackgroundDark,
  surfaceCard = SurfaceCardDark,
  surfaceVariant = SurfaceVariantDark,
  surfaceElevated = SurfaceContainerHighDark,
  border = DividerDark,
  hairlineBorder = HairlineBorderDark,
  ctaPill = CtaPillDark,
  onCtaPill = OnCtaPillDark,
  textPrimary = TextPrimaryDark,
  textSecondary = TextSecondaryDark,
  textTertiary = TextTertiaryDark,
  accentPrimary = SageAccent,
  onAccentPrimary = OnSageAccent,
  accentText = SageAccent,
  secondaryAccent = SageAccent,
  secondaryContainer = SageContainerDark,
  onSecondaryContainer = OnSageContainerDark,
  heroSurface = HeroSurfaceDark,
  onHeroSurface = OnHeroSurfaceDark,
  heroBorder = HairlineBorderDark,
  completedCard = CompletedCardDark,
  offDayCard = OffDayCardDark,
  completedBorder = CompletedBorderDark,
  completedBadge = CompletedBadgeBgDark,
  completedContent = CompletedContentDark,
  completedTitle = CompletedTitleDark,
  completedSubtitle = CompletedSubtitleDark,
  successContainer = SuccessContainerDark,
  successBadge = SuccessBadgeDark,
  successBorder = SuccessBorderDark,
  successText = SuccessTextDark,
  successStrongText = SuccessStrongTextDark,
  successBodyText = SuccessBodyTextDark,
  warningContainer = WarningContainerDark,
  warningBorder = WarningBorderDark,
  warningText = WarningTextDark,
  warningAccent = WarningAccentDark,
  streakFlame = StreakFlameDark,
  infoContainer = InfoContainerDark,
  infoBorder = InfoBorderDark,
  infoIcon = InfoIconDark,
  infoText = InfoTextDark,
  alertContainer = AlertContainerDark,
  alertBadge = AlertBadgeDark,
  alertBorder = AlertBorderDark,
  alertText = AlertTextDark,
  alertStrongText = AlertStrongTextDark,
  alertSubtitle = AlertSubtitleDark,
  radarDashed = RadarDashedDark,
  radarLegendDashed = RadarLegendDashedDark,
  radarVertexRing = RadarVertexRingDark,
  scrim = ScrimDark,
  iconChipBg = IconChipBgDark,
  avatarWarmBg = AvatarWarmBgDark,
  avatarWarmFg = AvatarWarmFgDark,
  heroGold = HeroGold,
  heroFrost = HeroFrost,
  loginCanvas = LoginEditorialCanvasDark,
  loginSquare = LoginEditorialSquareDark,
  loginInk = LoginEditorialInkDark,
  loginOnInk = LoginEditorialOnInkDark,
  loginMuted = LoginEditorialMutedDark,
  dimAutoestima = ColorDim0Dark,
  dimEjercicio = ColorDim1Dark,
  dimDescanso = ColorDim2Dark,
  dimRelaciones = ColorDim3Dark,
  dimHobbies = ColorDim4Dark,
  dimExcelencia = ColorDim5Dark,
  tierCritical = TierCriticalDark,
  tierDeveloping = TierDevelopingDark,
  tierSolid = TierSolidDark,
  tierExceptional = TierExceptionalDark
)

val LocalEquilibrioColors = staticCompositionLocalOf { DarkEquilibrioColors }

val MaterialTheme.equilibrioColors: EquilibrioColors
  @Composable
  @ReadOnlyComposable
  get() = LocalEquilibrioColors.current

// Strictly 12 / 18 / 26 dp radii scale
val AppShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  accentThemeId: String = CosmeticCatalog.DEFAULT_THEME_ID,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val baseColorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }
  val baseSemanticColors = if (darkTheme) DarkEquilibrioColors else LightEquilibrioColors

  val (colorScheme, semanticColors) = when (accentThemeId) {
    CosmeticCatalog.THEME_OCRE_SOL -> {
      val accent = if (darkTheme) ColorDim3Dark else ColorDim3Light
      val onAccent = if (darkTheme) Color(0xFF14110B) else Color(0xFFFAF8F3)
      val container = if (darkTheme) Color(0xFF282115) else Color(0xFFF5EFE1)
      val onContainer = if (darkTheme) Color(0xFFE7CFA0) else Color(0xFF5D4316)
      val scheme = baseColorScheme.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        tertiary = accent
      )
      val semantic = baseSemanticColors.copy(
        accentPrimary = accent,
        onAccentPrimary = onAccent,
        accentText = accent,
        secondaryAccent = accent,
        secondaryContainer = container,
        onSecondaryContainer = onContainer,
        heroGold = accent,
        tierSolid = accent,
        tierExceptional = accent
      )
      scheme to semantic
    }
    CosmeticCatalog.THEME_CIRUELA_CALMA -> {
      val accent = if (darkTheme) ColorDim4Dark else ColorDim4Light
      val onAccent = if (darkTheme) Color(0xFF161115) else Color(0xFFFAF8F3)
      val container = if (darkTheme) Color(0xFF261D24) else Color(0xFFF2EAF0)
      val onContainer = if (darkTheme) Color(0xFFE3C9DD) else Color(0xFF54334C)
      val scheme = baseColorScheme.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        tertiary = accent
      )
      val semantic = baseSemanticColors.copy(
        accentPrimary = accent,
        onAccentPrimary = onAccent,
        accentText = accent,
        secondaryAccent = accent,
        secondaryContainer = container,
        onSecondaryContainer = onContainer,
        heroGold = accent,
        tierSolid = accent,
        tierExceptional = accent
      )
      scheme to semantic
    }
    else -> baseColorScheme to baseSemanticColors
  }

  CompositionLocalProvider(LocalEquilibrioColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content
    )
  }
}
