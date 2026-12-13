package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieClipSpec
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.ghostbug.heavyLifts.R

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

    LottieAnimation(
        composition = animatable.composition,
        progress = { animatable.progress },
        modifier = modifier
    )
}