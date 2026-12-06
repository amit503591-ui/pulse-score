package com.example.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PulseWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

fun widthClassFor(maxWidth: Dp): PulseWidthClass = when {
    maxWidth < 600.dp -> PulseWidthClass.COMPACT
    maxWidth < 840.dp -> PulseWidthClass.MEDIUM
    else -> PulseWidthClass.EXPANDED
}

fun gridColumnsFor(maxWidth: Dp): Int = when {
    maxWidth >= 1020.dp -> 3
    maxWidth >= 620.dp -> 2
    else -> 1
}

fun horizontalContentPaddingFor(maxWidth: Dp): Dp = when {
    maxWidth >= 840.dp -> 24.dp
    maxWidth >= 600.dp -> 20.dp
    else -> 16.dp
}

@Composable
fun Modifier.safeDetailHeaderInsets(): Modifier =
    this.windowInsetsPadding(
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    )

@Composable
fun Modifier.safeCutoutHorizontalInsets(): Modifier =
    this.windowInsetsPadding(
        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    )

@Composable
fun Modifier.safeBottomInset(): Modifier =
    this.windowInsetsPadding(
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
    )
