package com.example.ecopilot.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val EcoGreen = Color(0xFF45B96B)
val EcoGreenMid = Color(0xFF62AA77)
val EcoGreenSoft = Color(0xFF72D58F)
val EcoGreenLight = Color(0xFFA5E9B7)
val EcoGreenDark = Color(0xFF28583A)
val EcoBackground = Color(0xFF0C1410)
val EcoBackgroundMid = Color(0xFF17231B)
val EcoBackgroundEnd = Color(0xFF203329)
val EcoSurface = Color(0xFF151D18)
val EcoPanel = Color(0xFF26382D)
val EcoPanelDark = Color(0xFF18251D)
val EcoInput = Color(0xFF101B14)
val EcoText = Color(0xFFF2F5F1)
val EcoMuted = Color(0xFFBBC5BD)
val EcoBorder = Color(0xFF35483A)
val EcoError = Color(0xFFFFB4AB)
val EcoErrorContainer = Color(0xFF5C2525)
val EcoOnErrorContainer = Color(0xFFFFDAD6)

val EcoBackgroundGradient = Brush.verticalGradient(
    listOf(EcoBackground, EcoBackgroundMid, EcoBackgroundEnd)
)

val EcoCardGradient = Brush.linearGradient(
    listOf(EcoPanel, EcoPanelDark)
)
