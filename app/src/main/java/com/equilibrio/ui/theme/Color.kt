package com.equilibrio.ui.theme

import androidx.compose.ui.graphics.Color

// Single Signature Sage Accent (#7FA88F)
val SageAccent = Color(0xFF7FA88F)
val SageAccentMuted = Color(0xFF5C826B)
val SageAccentSoft = Color(0xFFA3C2AF)
val SageTextLight = Color(0xFF396149) // >= 6.5:1 AA/AAA on #FAF8F3 & #FFFFFF
val OnSageAccent = Color(0xFF0F100E)

// Warm Obsidian Dark Palette (#0F100E canvas + near-black layered surfaces + hairline borders)
val CanvasBackgroundDark = Color(0xFF0F100E)
val SurfaceCardDark = Color(0xFF161714)
val SurfaceVariantDark = Color(0xFF1F211D)
val SurfaceContainerHighDark = Color(0xFF282A25)
val DividerDark = Color(0xFF2B2D28)
val HairlineBorderDark = Color(0xFF2C2E29)

// AA-verified Text on Warm Obsidian (#0F100E / #161714 / #1F211D)
val TextPrimaryDark = Color(0xFFF5F3EF)
val TextSecondaryDark = Color(0xFFB5B2AC)
val TextTertiaryDark = Color(0xFF8F8C86)

// Light-Pill CTA Tokens (high-contrast focal pill)
val CtaPillDark = Color(0xFFF3F0EA)
val OnCtaPillDark = Color(0xFF0F100E)
val CtaPillLight = Color(0xFF161714)
val OnCtaPillLight = Color(0xFFFAF8F3)

// Warm Alabaster Light Palette (#FAF8F3)
val CanvasBackgroundLight = Color(0xFFFAF8F3)
val SurfaceCardLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF1EFEA)
val SurfaceContainerHighLight = Color(0xFFE5E2DA)
val DividerLight = Color(0xFFE2DFD7)
val HairlineBorderLight = Color(0xFFE0DDD5)

// AA-verified Text on Alabaster (#FAF8F3 / #FFFFFF / #F1EFEA)
val TextPrimaryLight = Color(0xFF141412)
val TextSecondaryLight = Color(0xFF55524C)
val TextTertiaryLight = Color(0xFF6B6760)

// Sage Tonal Containers (Light & Dark)
val SageContainerDark = Color(0xFF1A221D)
val OnSageContainerDark = Color(0xFFAAD0B8)
val SageContainerLight = Color(0xFFE7EFEA)
val OnSageContainerLight = Color(0xFF274734)

// 6 matices apagados y distinguibles por dimensión:
// 0 Salvia · 1 Terracota · 2 Azul pizarra · 3 Ocre · 4 Ciruela · 5 Arena
val ColorDim0Light = Color(0xFF456F56) // Salvia
val ColorDim1Light = Color(0xFFA8543F) // Terracota
val ColorDim2Light = Color(0xFF476982) // Azul pizarra
val ColorDim3Light = Color(0xFF946E2B) // Ocre
val ColorDim4Light = Color(0xFF7D5474) // Ciruela
val ColorDim5Light = Color(0xFF837253) // Arena

val ColorDim0Dark = Color(0xFF7FA88F)  // Salvia
val ColorDim1Dark = Color(0xFFC9806B)  // Terracota
val ColorDim2Dark = Color(0xFF7695AD)  // Azul pizarra
val ColorDim3Dark = Color(0xFFC8A15E)  // Ocre
val ColorDim4Dark = Color(0xFFA77F9E)  // Ciruela
val ColorDim5Dark = Color(0xFFC7B89C)  // Arena

// ScoreTier Monochrome + Sage Tokens
val TierCriticalLight = TextSecondaryLight
val TierDevelopingLight = TextPrimaryLight
val TierSolidLight = SageTextLight
val TierExceptionalLight = SageTextLight

val TierCriticalDark = TextSecondaryDark
val TierDevelopingDark = TextPrimaryDark
val TierSolidDark = SageAccent
val TierExceptionalDark = SageAccentSoft

// Floating Bar & Hero Tokens (translucent-ready for Haze backdrop blur + API <= 30 fallback)
val HeroSurfaceLight = Color(0xFFFFFFFF)
val HeroSurfaceDark = Color(0xFF191A17)
val OnHeroSurfaceLight = TextPrimaryLight
val OnHeroSurfaceDark = TextPrimaryDark
val HeroGold = SageAccent
val HeroFrost = TextSecondaryDark

// Completed / Off-Day Muted Monochrome Tokens (silent collapsed hierarchy)
val CompletedCardLight = Color(0xFFF3F1EC)
val CompletedCardDark = Color(0xFF131412)
val OffDayCardLight = Color(0xFFF5F3EE)
val OffDayCardDark = Color(0xFF131412)
val CompletedBorderLight = Color(0xFFE5E2DA)
val CompletedBorderDark = Color(0xFF222420)
val CompletedBadgeBgLight = Color(0xFFE6E3DC)
val CompletedBadgeBgDark = Color(0xFF232521)
val CompletedContentLight = TextSecondaryLight
val CompletedContentDark = TextSecondaryDark
val CompletedTitleLight = TextSecondaryLight
val CompletedTitleDark = TextTertiaryDark
val CompletedSubtitleLight = TextTertiaryLight
val CompletedSubtitleDark = TextTertiaryDark

// Semantic Status Tokens: Success (Monochrome Surface + Sage Accent)
val SuccessContainerLight = SageContainerLight
val SuccessContainerDark = SageContainerDark
val SuccessBadgeLight = SageContainerLight
val SuccessBadgeDark = Color(0xFF1E2922)
val SuccessBorderLight = Color(0xFFCBE0D3)
val SuccessBorderDark = Color(0xFF2E4035)
val SuccessTextLight = SageTextLight
val SuccessTextDark = SageAccent
val SuccessStrongTextLight = OnSageContainerLight
val SuccessStrongTextDark = Color(0xFFD5E8DC)
val SuccessBodyTextLight = OnSageContainerLight
val SuccessBodyTextDark = Color(0xFFB7D3C2)

// Semantic Status Tokens: Boost / Streak / 1.5x (Stepped Surface + Sage Accent)
val WarningContainerLight = SurfaceVariantLight
val WarningContainerDark = SurfaceVariantDark
val WarningBorderLight = HairlineBorderLight
val WarningBorderDark = HairlineBorderDark
val WarningTextLight = SageTextLight
val WarningTextDark = SageAccent
val WarningAccentLight = SageTextLight
val WarningAccentDark = SageAccent
val StreakFlameLight = SageTextLight
val StreakFlameDark = SageAccent

// Semantic Status Tokens: Info / Streak Freeze (Monochrome Stepped Surface)
val InfoContainerLight = SurfaceVariantLight
val InfoContainerDark = SurfaceVariantDark
val InfoBorderLight = HairlineBorderLight
val InfoBorderDark = HairlineBorderDark
val InfoIconLight = TextPrimaryLight
val InfoIconDark = TextPrimaryDark
val InfoTextLight = TextSecondaryLight
val InfoTextDark = TextSecondaryDark

// Semantic Status Tokens: Alert / Blind Spots / Error (Restrained Monochrome + Muted Clay)
val AlertContainerLight = Color(0xFFF3ECEB)
val AlertContainerDark = Color(0xFF1F1616)
val AlertBadgeLight = Color(0xFFE8DDDB)
val AlertBadgeDark = Color(0xFF2A1D1C)
val AlertBorderLight = Color(0xFFDCC9C6)
val AlertBorderDark = Color(0xFF3A2725)
val AlertTextLight = Color(0xFF8E413B)
val AlertTextDark = Color(0xFFD9958E)
val AlertStrongTextLight = Color(0xFF6B2E29)
val AlertStrongTextDark = Color(0xFFE8BBB6)
val AlertSubtitleLight = Color(0xFF7D3B35)
val AlertSubtitleDark = Color(0xFFC98780)

// Radar, Overlays & Avatar Tokens
val RadarDashedLight = TextSecondaryLight
val RadarDashedDark = TextSecondaryDark
val RadarLegendDashedLight = TextTertiaryLight
val RadarLegendDashedDark = TextSecondaryDark
val RadarVertexRingLight = SurfaceCardLight
val RadarVertexRingDark = SurfaceCardDark
val ScrimLight = Color(0x660F100E)
val ScrimDark = Color(0xBA000000)
val IconChipBgLight = SurfaceVariantLight
val IconChipBgDark = SurfaceVariantDark
val AvatarWarmBgLight = SurfaceContainerHighLight
val AvatarWarmBgDark = SurfaceContainerHighDark
val AvatarWarmFgLight = TextPrimaryLight
val AvatarWarmFgDark = TextPrimaryDark

// Editorial Login & Email Auth Tokens (Monochrome Mirror Light & Dark)
val LoginEditorialCanvasLight = CanvasBackgroundLight
val LoginEditorialSquareLight = SurfaceVariantLight
val LoginEditorialInkLight = TextPrimaryLight
val LoginEditorialOnInkLight = CanvasBackgroundLight
val LoginEditorialMutedLight = TextSecondaryLight

val LoginEditorialCanvasDark = CanvasBackgroundDark
val LoginEditorialSquareDark = SurfaceCardDark
val LoginEditorialInkDark = TextPrimaryDark
val LoginEditorialOnInkDark = CanvasBackgroundDark
val LoginEditorialMutedDark = TextSecondaryDark

val GoogleBrandBlue = Color(0xFF4285F4)
val GoogleBrandGreen = Color(0xFF34A853)
val GoogleBrandYellow = Color(0xFFFBBC05)
val GoogleBrandRed = Color(0xFFEA4335)
