package com.greatest.player.core.theme

/** ARGB tokens measured in the running TV UI; Compose modules convert them with Color(Int). */
object GreatestPalette {
    val ACCENT: Int = 0xFF2196F3.toInt()
    val ON_ACCENT: Int = 0xFF062033.toInt()
    val BACKGROUND: Int = 0xFF232629.toInt()
    val SURFACE: Int = 0xFF333639.toInt()
    val SURFACE_VARIANT: Int = 0xFF384248.toInt()
    val SELECTED: Int = 0xFFE0E2E4.toInt()
    val MUTED: Int = 0xFF5E5E5E.toInt()
    val EPG_DATE_ACTIVE: Int = 0xFF82B6E0.toInt()
    val PROGRAM_ACTIVE: Int = 0xFF747576.toInt()
}

data class AccentSwatch(val label: String, val light: Int, val primary: Int, val dim: Int)

object AccentPalette {
    val ALL: List<AccentSwatch> = listOf(
        AccentSwatch("Blue", 0xFF90CAF9.toInt(), 0xFF2196F3.toInt(), 0x602196F3.toInt()),
        AccentSwatch("LightBlue", 0xFF90CAF9.toInt(), 0xFF0288D1.toInt(), 0x600288D1.toInt()),
        AccentSwatch("Cyan", 0xFF80DEEA.toInt(), 0xFF00BCD4.toInt(), 0x6000BCD4.toInt()),
        AccentSwatch("Teal", 0xFF80CBC4.toInt(), 0xFF009688.toInt(), 0x60009688.toInt()),
        AccentSwatch("Green", 0xFFA5D6A7.toInt(), 0xFF4CAF50.toInt(), 0x604CAF50.toInt()),
        AccentSwatch("TiviMateGreen", 0xFFE6EE9C.toInt(), 0xFF86C739.toInt(), 0x6086C739.toInt()),
        AccentSwatch("Lime", 0xFFE6EE9C.toInt(), 0xFFCDDC39.toInt(), 0x60CDDC39.toInt()),
        AccentSwatch("Yellow", 0xFFFFF59D.toInt(), 0xFFFFEB3B.toInt(), 0x60FFEB3B.toInt()),
        AccentSwatch("Amber", 0xFFFFE082.toInt(), 0xFFFFC107.toInt(), 0x60FFC107.toInt()),
        AccentSwatch("Orange", 0xFFFFCC80.toInt(), 0xFFFF9800.toInt(), 0x60FF9800.toInt()),
        AccentSwatch("DeepOrange", 0xFFFFCC80.toInt(), 0xFFFF5722.toInt(), 0x60FF5722.toInt()),
        AccentSwatch("Red", 0xFFEF9A9A.toInt(), 0xFFFF44336.toInt(), 0x60F44336.toInt()),
        AccentSwatch("Pink", 0xFFF48FB1.toInt(), 0xFFE91E63.toInt(), 0x60E91E63.toInt()),
        AccentSwatch("Purple", 0xFFCE93D8.toInt(), 0xFF9C27B0.toInt(), 0x609C27B0.toInt()),
        AccentSwatch("Indigo", 0xFF9FA8DA.toInt(), 0xFF3F51B5.toInt(), 0x603F51B5.toInt()),
        AccentSwatch("Brown", 0xFFBCA9A4.toInt(), 0xFF795548.toInt(), 0x60795548.toInt()),
        AccentSwatch("BlueGrey", 0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 0x60607D8B.toInt()),
    )

    const val DEFAULT_LABEL: String = "Blue"

    fun forName(name: String): AccentSwatch =
        ALL.firstOrNull { it.label == name } ?: ALL.first()
}

data class BackgroundSwatch(val label: String, val light: Int, val primary: Int, val dim: Int)

object BackgroundPalette {
    val ALL: List<BackgroundSwatch> = listOf(
        BackgroundSwatch("TiviMate", 0xFF2C333C.toInt(), 0xFF232629.toInt(), 0xFF333639.toInt()),
        BackgroundSwatch("Blue", 0xFF1F415C.toInt(), 0xFF142B3D.toInt(), 0xFF29577B.toInt()),
        BackgroundSwatch("Cyan", 0xFF174247.toInt(), 0xFF0F2C2F.toInt(), 0xFF1F585F.toInt()),
        BackgroundSwatch("Teal", 0xFF164440.toInt(), 0xFF0E2D2A.toInt(), 0xFF1D5B55.toInt()),
        BackgroundSwatch("Green", 0xFF194C1B.toInt(), 0xFF103312.toInt(), 0xFF216624.toInt()),
        BackgroundSwatch("Lime", 0xFF575C1F.toInt(), 0xFF3A3D14.toInt(), 0xFF747B29.toInt()),
        BackgroundSwatch("Yellow", 0xFF696223.toInt(), 0xFF464117.toInt(), 0xFF8D822F.toInt()),
        BackgroundSwatch("Amber", 0xFF58491D.toInt(), 0xFF3A3113.toInt(), 0xFF756226.toInt()),
        BackgroundSwatch("Orange", 0xFF553E1C.toInt(), 0xFF392912.toInt(), 0xFF725325.toInt()),
        BackgroundSwatch("Red", 0xFF6B2523.toInt(), 0xFF471817.toInt(), 0xFF8F312F.toInt()),
        BackgroundSwatch("Pink", 0xFF642138.toInt(), 0xFF431625.toInt(), 0xFF862D4A.toInt()),
        BackgroundSwatch("Purple", 0xFF4E1D57.toInt(), 0xFF34133A.toInt(), 0xFF692674.toInt()),
        BackgroundSwatch("Indigo", 0xFF1F295F.toInt(), 0xFF151B3F.toInt(), 0xFF2A377F.toInt()),
        BackgroundSwatch("Brown", 0xFF362923.toInt(), 0xFF201913.toInt(), 0xFF4C3933.toInt()),
        BackgroundSwatch("BlueGrey", 0xFF2C333C.toInt(), 0xFF1C232C.toInt(), 0xFF3C434C.toInt()),
        BackgroundSwatch("Grey", 0xFF232629.toInt(), 0xFF131619.toInt(), 0xFF333639.toInt()),
        BackgroundSwatch("Black", 0xFF131313.toInt(), 0xFF060606.toInt(), 0xFF202020.toInt()),
    )

    const val DEFAULT_LABEL: String = "TiviMate"

    fun forName(name: String): BackgroundSwatch =
        ALL.firstOrNull { it.label == name } ?: ALL.first()
}
