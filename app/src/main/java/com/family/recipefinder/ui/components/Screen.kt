package com.family.recipefinder.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.family.recipefinder.ui.theme.AppTheme

val PageMargin = 24.dp

/**
 * A page whose content scrolls and whose [bottomBar] stays put. [topColor] fills the strip behind the status bar,
 * so scrolled content never shows through the clock and icons.
 */
@Composable
fun Screen(
    topColor: Color,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    StatusBarIcons(dark = topColor.luminance() > 0.35f)
    // Before Android 9 the system focuses the first text field at launch, which opens the keyboard. The page takes it instead.
    Box(modifier.fillMaxSize().focusTarget().background(AppTheme.colors.background)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                content()
                if (bottomBar == null) Box(Modifier.navigationBarsPadding().height(PageMargin))
            }
            if (bottomBar != null) {
                Column(Modifier.pageWidth().navigationBarsPadding().padding(bottom = PageMargin), content = bottomBar)
            }
        }
        Box(Modifier.fillMaxWidth().height(statusBarHeight()).background(topColor))
    }
}

/** Side margins that also avoid cutouts and side navigation bars, with a comfortable width on tablets. */
@Composable
fun Modifier.pageWidth(): Modifier = this
    .fillMaxWidth()
    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal))
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = 640.dp)
    .fillMaxWidth()
    .padding(horizontal = PageMargin)

/** The design's top padding, or more when the status bar needs it. */
@Composable
fun topPadding(design: Dp, belowStatusBar: Dp = 0.dp): Dp = maxOf(design, statusBarHeight() + belowStatusBar)

@Composable
private fun statusBarHeight(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

@Composable
private fun StatusBarIcons(dark: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    LaunchedEffect(dark) { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = dark }
}
