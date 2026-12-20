package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieClipSpec
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors

@Composable
fun BeanMascot(
    modifier: Modifier = Modifier
) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(
            R.raw.heavylifts_bean
        )
    )

    val animatable = rememberLottieAnimatable()

    LaunchedEffect(composition) {
        val animation = composition
            ?: return@LaunchedEffect

        // Play the introduction only once
        animatable.animate(
            composition = animation,
            iteration = 1,
            iterations = 1,
            clipSpec = LottieClipSpec.Marker(
                "Welcome"
            )
        )

        // Repeat only the shoulder press
        animatable.animate(
            composition = animation,
            iteration = 1,
            iterations = LottieConstants.IterateForever,
            clipSpec = LottieClipSpec.Marker(
                "ShoulderPressLoop"
            )
        )
    }

    // The animation's original pale limb strokes are designed for a dark background.
    val limbColors = if (HeavyLiftsColors.Bg.luminance() > 0.5f) {
        val ink = HeavyLiftsColors.Fg1.toArgb()
        rememberLottieDynamicProperties(
            rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, ink, "left hand", "**", "Stroke"),
            rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, ink, "right hand", "**", "Stroke"),
            rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, ink, "left stick arm", "**", "Stroke"),
            rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, ink, "right stick arm", "**", "Stroke"),
            rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, ink, "Legs", "**", "Stroke"),
        )
    } else null

    LottieAnimation(
        composition = animatable.composition,
        progress = { animatable.progress },
        modifier = modifier,
        dynamicProperties = limbColors
    )
}