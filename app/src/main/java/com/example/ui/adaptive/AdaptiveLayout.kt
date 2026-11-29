package com.example.ui.adaptive

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AdaptiveWidthClass {
    COMPACT,   // < 600.dp (Téléphone portrait)
    MEDIUM,    // 600.dp .. < 840.dp (Tablette portrait, petit écran PC)
    EXPANDED,  // 840.dp .. < 1200.dp (Tablette paysage, fenêtre moyenne PC)
    LARGE      // >= 1200.dp (Grand écran PC / ChromeOS / grand moniteur)
}

enum class AdaptiveHeightClass {
    COMPACT,   // < 480.dp (Téléphone paysage, fenêtre très basse)
    MEDIUM,    // 480.dp .. < 900.dp
    EXPANDED   // >= 900.dp
}

enum class AdaptiveNavigationType {
    BOTTOM_BAR,
    NAVIGATION_RAIL,
    PERMANENT_DRAWER
}

@Immutable
data class AdaptiveWindowInfo(
    val widthDp: Int,
    val heightDp: Int,
    val widthClass: AdaptiveWidthClass,
    val heightClass: AdaptiveHeightClass,
    val navigationType: AdaptiveNavigationType,
    val showTwoPane: Boolean,
    val isDesktopWide: Boolean,
    val recommendedGridColumns: Int
)

object AdaptiveBreakpointCalculator {
    fun classify(widthDp: Int, heightDp: Int): AdaptiveWindowInfo {
        val widthClass = when {
            widthDp < 600 -> AdaptiveWidthClass.COMPACT
            widthDp < 840 -> AdaptiveWidthClass.MEDIUM
            widthDp < 1200 -> AdaptiveWidthClass.EXPANDED
            else -> AdaptiveWidthClass.LARGE
        }
        val heightClass = when {
            heightDp < 480 -> AdaptiveHeightClass.COMPACT
            heightDp < 900 -> AdaptiveHeightClass.MEDIUM
            else -> AdaptiveHeightClass.EXPANDED
        }
        val navigationType = when {
            widthDp >= 1080 -> AdaptiveNavigationType.PERMANENT_DRAWER
            widthDp >= 600 -> AdaptiveNavigationType.NAVIGATION_RAIL
            else -> AdaptiveNavigationType.BOTTOM_BAR
        }
        // Deux panneaux côte à côte uniquement si la largeur ET la hauteur le permettent confortablement
        val showTwoPane = widthDp >= 840 && heightDp >= 480
        val isDesktopWide = widthDp >= 1080
        val recommendedGridColumns = when {
            widthDp >= 1280 -> 3
            widthDp >= 720 -> 2
            else -> 1
        }
        return AdaptiveWindowInfo(
            widthDp = widthDp,
            heightDp = heightDp,
            widthClass = widthClass,
            heightClass = heightClass,
            navigationType = navigationType,
            showTwoPane = showTwoPane,
            isDesktopWide = isDesktopWide,
            recommendedGridColumns = recommendedGridColumns
        )
    }

    fun maxSingleColumnWidth(widthClass: AdaptiveWidthClass): Dp {
        return when (widthClass) {
            AdaptiveWidthClass.COMPACT -> Dp.Unspecified
            AdaptiveWidthClass.MEDIUM -> 760.dp
            AdaptiveWidthClass.EXPANDED -> 1080.dp
            AdaptiveWidthClass.LARGE -> 1280.dp
        }
    }
}

val LocalAdaptiveWindowInfo = compositionLocalOf {
    AdaptiveBreakpointCalculator.classify(widthDp = 411, heightDp = 891)
}

@Composable
fun AdaptiveWindowProvider(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthDp = maxWidth.value.toInt()
        val heightDp = maxHeight.value.toInt()
        val info = remember(widthDp, heightDp) {
            AdaptiveBreakpointCalculator.classify(
                widthDp = widthDp,
                heightDp = heightDp
            )
        }
        CompositionLocalProvider(LocalAdaptiveWindowInfo provides info) {
            content()
        }
    }
}

/**
 * Curseur main sur ordinateur / tablette avec souris ou pavé tactile.
 */
fun Modifier.desktopPointerHover(): Modifier = this.pointerHoverIcon(PointerIcon.Hand)
