package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppFont

@Composable
internal fun SplashExit(
    onSplashAlphaChange: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    val wordmark = remember { Animatable(0f) }
    val overlay = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Fade the actual system mascot over matching blue, preserving its size and position.
        animate(1f, 0f, animationSpec = tween(120, easing = LinearEasing)) { alpha, _ ->
            onSplashAlphaChange(alpha)
        }
        wordmark.animateTo(1f, tween(130))
        overlay.animateTo(0f, tween(190, easing = LinearEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlay.value }
            .background(colorResource(R.color.bean_background))
            .clearAndSetSemantics {}
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = stringResource(R.string.app_name),
            modifier = Modifier
                .fillMaxWidth(0.44f)
                .graphicsLayer {
                    alpha = wordmark.value
                    translationY = 6.dp.toPx() * (1f - wordmark.value)
                },
            style = TextStyle(
                color = Color.White,
                fontFamily = AppFont.FLEX.RoundedDisplay,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.8).sp,
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 48.sp, stepSize = 1.sp),
        )
    }
}
