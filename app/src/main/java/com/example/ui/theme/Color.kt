package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Archival Editorial Palette
val IvoryPaper = Color(0xFFFAF7F2)
val WarmParchment = Color(0xFFF2ECE1)
val SoftLinen = Color(0xFFE7DEC9)
val ForestEmerald = Color(0xFF1E4D3B)
val DeepPine = Color(0xFF133326)
val SageTint = Color(0xFFD6E5DD)
val OnSageTint = Color(0xFF0E2C20)
val BurnishedOchre = Color(0xFFB45309)
val OchreContainer = Color(0xFFF8E3CE)
val OnOchreContainer = Color(0xFF431D03)
val EspressoInk = Color(0xFF1C1917)
val MutedUmber = Color(0xFF57534E)
val HairlineStone = Color(0xFFDAD0C1)
val CrimsonError = Color(0xFFB3261E)
val CrimsonContainer = Color(0xFFF9DEDC)

// Dark Midnight Library Palette
val CharcoalNight = Color(0xFF141210)
val DarkSlate = Color(0xFF1E1B18)
val ElevatedUmber = Color(0xFF2A2520)
val MintSage = Color(0xFF7CC4A5)
val DarkForestContainer = Color(0xFF173A2C)
val WarmAmber = Color(0xFFE5A952)
val DarkAmberContainer = Color(0xFF4B3314)
val CreamText = Color(0xFFF5EFE6)
val StoneSubtle = Color(0xFFA8A29E)
val DarkOutline = Color(0xFF3E3831)
val DarkCrimson = Color(0xFFF2B8B5)
val DarkCrimsonContainer = Color(0xFF8C1D18)

// Curated Folio Spine Swatches
val FolioSwatchPalette = listOf(
    "#1E4D3B", // Forest Emerald
    "#B45309", // Burnished Ochre
    "#2D4A6E", // Archival Navy
    "#6D3F7B", // Plum Cloth
    "#8B3A3A", // Oxblood Leather
    "#3B5E4F", // Moss Linen
)

fun parseHexColorOrDefault(hex: String, fallback: Color = ForestEmerald): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length == 6) {
            Color(("FF$cleaned").toLong(16))
        } else if (cleaned.length == 8) {
            Color(cleaned.toLong(16))
        } else {
            fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
