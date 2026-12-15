package com.equilibrio.model

enum class CosmeticType {
  THEME_ACCENT,
  AVATAR_FRAME
}

data class CosmeticItem(
  val id: String,
  val type: CosmeticType,
  val title: String,
  val subtitle: String,
  val expCost: Int,
  val previewHex: Long,
  val isDefault: Boolean = false
)

object CosmeticCatalog {
  const val DEFAULT_THEME_ID = "theme_default"
  const val THEME_OCRE_SOL = "theme_ocre_sol"
  const val THEME_CIRUELA_CALMA = "theme_ciruela_calma"

  const val DEFAULT_FRAME_ID = "frame_none"
  const val FRAME_ARO_OCRE = "frame_aro_ocre"
  const val FRAME_SALVIA_BOTANICA = "frame_salvia_botanica"

  val items: List<CosmeticItem> = listOf(
    CosmeticItem(
      id = DEFAULT_THEME_ID,
      type = CosmeticType.THEME_ACCENT,
      title = "Salvia Clásica",
      subtitle = "Acento original de Equilibrio",
      expCost = 0,
      previewHex = 0xFF7E9F84L,
      isDefault = true
    ),
    CosmeticItem(
      id = THEME_OCRE_SOL,
      type = CosmeticType.THEME_ACCENT,
      title = "Ocre Sol",
      subtitle = "Acento cálido para botones y logros",
      expCost = 60,
      previewHex = 0xFFC8A15EL
    ),
    CosmeticItem(
      id = THEME_CIRUELA_CALMA,
      type = CosmeticType.THEME_ACCENT,
      title = "Ciruela Calma",
      subtitle = "Acento sereno para tu día",
      expCost = 90,
      previewHex = 0xFFA77F9EL
    ),
    CosmeticItem(
      id = DEFAULT_FRAME_ID,
      type = CosmeticType.AVATAR_FRAME,
      title = "Sin marco",
      subtitle = "Perfil limpio",
      expCost = 0,
      previewHex = 0xFF8B847CL,
      isDefault = true
    ),
    CosmeticItem(
      id = FRAME_ARO_OCRE,
      type = CosmeticType.AVATAR_FRAME,
      title = "Aro Ocre",
      subtitle = "Doble anillo cálido en tu avatar",
      expCost = 75,
      previewHex = 0xFFC8A15EL
    ),
    CosmeticItem(
      id = FRAME_SALVIA_BOTANICA,
      type = CosmeticType.AVATAR_FRAME,
      title = "Marco Salvia",
      subtitle = "Trazo botánico alrededor de tu foto",
      expCost = 110,
      previewHex = 0xFF7E9F84L
    )
  )

  fun findById(id: String?): CosmeticItem? = items.firstOrNull { it.id == id }

  fun themes(): List<CosmeticItem> = items.filter { it.type == CosmeticType.THEME_ACCENT }

  fun frames(): List<CosmeticItem> = items.filter { it.type == CosmeticType.AVATAR_FRAME }

  fun unlockableItems(): List<CosmeticItem> = items.filter { !it.isDefault }
}
