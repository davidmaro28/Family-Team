package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Warm Organic Home Harmony palette
val SagePrimaryLight = Color(0xFF2B6B62)
val SageOnPrimaryLight = Color(0xFFFFFFFF)
val SageContainerLight = Color(0xFFCDE9E3)
val SageOnContainerLight = Color(0xFF0A3731)

val TerracottaSecondaryLight = Color(0xFFD47353)
val TerracottaOnSecondaryLight = Color(0xFFFFFFFF)
val TerracottaContainerLight = Color(0xFFFFDFD3)
val TerracottaOnContainerLight = Color(0xFF4F1A0B)

val OchreTertiaryLight = Color(0xFFD99B38)
val OchreOnTertiaryLight = Color(0xFFFFFFFF)
val OchreContainerLight = Color(0xFFFDEBC8)
val OchreOnContainerLight = Color(0xFF422C00)

val AlabasterBgLight = Color(0xFFFBF9F5)
val LinenSurfaceVariantLight = Color(0xFFF4EFE6)
val SurfaceContainerLowLight = Color(0xFFF7F3EC)
val SurfaceContainerLight = Color(0xFFF1ECE3)
val SurfaceContainerHighLight = Color(0xFFEBE4D9)
val PaperElevatedLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF1E2422)
val OnSurfaceVariantLight = Color(0xFF56605C)
val OutlineLight = Color(0xFFC7C0B5)
val OutlineVariantLight = Color(0xFFE3DDD3)

val BalanceGood = Color(0xFF3E8E63)
val BalanceWarning = Color(0xFFD98A2B)
val NeutralSelfCare = Color(0xFF5E7CA6)
val NeutralSelfCareContainer = Color(0xFFE2EBF7)

// Dark theme palette
val SagePrimaryDark = Color(0xFF72C2B4)
val SageOnPrimaryDark = Color(0xFF003731)
val SageContainerDark = Color(0xFF164F47)
val SageOnContainerDark = Color(0xFFCDE9E3)

val TerracottaSecondaryDark = Color(0xFFF0A287)
val TerracottaOnSecondaryDark = Color(0xFF541F0E)
val TerracottaContainerDark = Color(0xFF77341E)
val TerracottaOnContainerDark = Color(0xFFFFDFD3)

val OchreTertiaryDark = Color(0xFFF2C26B)
val OchreOnTertiaryDark = Color(0xFF432C00)
val OchreContainerDark = Color(0xFF614208)
val OchreOnContainerDark = Color(0xFFFDEBC8)

val PineBgDark = Color(0xFF141A18)
val PineSurfaceDark = Color(0xFF1B2320)
val PineSurfaceContainerLowDark = Color(0xFF1E2724)
val PineSurfaceContainerDark = Color(0xFF232D29)
val PineSurfaceContainerHighDark = Color(0xFF2A3631)
val OnSurfaceDark = Color(0xFFE6ECE9)
val OnSurfaceVariantDark = Color(0xFFB3BEB9)
val OutlineDark = Color(0xFF49544F)
val OutlineVariantDark = Color(0xFF313B37)

// Gender-neutral member & kid avatar swatches (earthy/mineral tones)
val MemberColorPalette = listOf(
    "#2E7D6F",
    "#B56245",
    "#6A7F3E",
    "#6E567C",
    "#C27D2E",
    "#3D6E70",
)

val KidColorPalette = listOf(
    "#C27D2E",
    "#B56245",
    "#2E7D6F",
    "#6A7F3E",
    "#6E567C",
    "#3D6E70",
)

const val WORK_COLOR_KEY = "TRABAJO"

// Distinct, gender-neutral default palette for work and each task category
val DefaultCategoryColors: Map<String, String> = mapOf(
    WORK_COLOR_KEY to "#6B7280",          // Gris pizarra neutro (Trabajo)
    "COCINA" to "#C27D2E",                // Ámbar ocre
    "LIMPIEZA" to "#2E7D6F",              // Verde salvia mineral
    "ROPA" to "#B56245",                  // Terracota arcilla
    "COMPRAS_GESTION" to "#6A7F3E",       // Oliva suave
    "CARGA_MENTAL" to "#6E567C",          // Ciruela mineral
    "CUIDADO_FAMILIAR" to "#A66A38",      // Cobre cálido
    "HOGAR_MASCOTAS" to "#3D6E70",        // Petróleo bosque
    "NEUTRA_AUTOCUIDADO" to "#64748B",    // Pizarra bruma
)

// Editable gender-neutral swatch choices for any task type or work
val NeutralCategorySwatchPalette: List<String> = listOf(
    "#6B7280", // Gris pizarra
    "#4B5563", // Gris carbón
    "#64748B", // Pizarra bruma
    "#2E7D6F", // Verde salvia
    "#44624A", // Verde bosque
    "#6A7F3E", // Oliva
    "#B8860B", // Mostaza
    "#C27D2E", // Ámbar ocre
    "#A66A38", // Cobre
    "#B56245", // Terracota
    "#8C7355", // Arena tostada
    "#6E567C", // Ciruela mineral
    "#3D6E70", // Petróleo
)

fun categoryColorHex(key: String, customColors: Map<String, String> = emptyMap()): String =
    customColors[key]?.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
        ?: DefaultCategoryColors[key]
        ?: "#6B7280"

fun categoryColor(key: String, customColors: Map<String, String> = emptyMap()): Color =
    parseHexColor(categoryColorHex(key, customColors))

fun parseHexColor(hex: String, fallback: Color = SagePrimaryLight): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        Color(0xFF000000L or value)
    } catch (_: Exception) {
        fallback
    }
}
