package dev.benedek.sael.ui.reusable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo

@Composable
fun isLandscape(): Boolean {
	val windowInfo = LocalWindowInfo.current
	val isLandscape by remember(windowInfo) {
		derivedStateOf {
			windowInfo.containerSize.width > windowInfo.containerSize.height
		}
	}
	return isLandscape
}

@Composable
fun isPortrait(): Boolean {
	return !isLandscape()
}