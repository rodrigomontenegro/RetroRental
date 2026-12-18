package com.rodrigomontenegro.retrorental.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rodrigomontenegro.retrorental.ui.onboarding.OnboardingPage
import com.rodrigomontenegro.retrorental.ui.onboarding.OnboardingScreen

@Composable
fun RetroRentalApp() {
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    val pages = remember { OnboardingPage.entries }

    Surface(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = pageIndex,
            transitionSpec = {
                val direction = if (targetState > initialState) {
                    AnimatedContentTransitionScope.SlideDirection.Left
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Right
                }
                (slideIntoContainer(direction, tween(280)) + fadeIn(tween(180)))
                    .togetherWith(slideOutOfContainer(direction, tween(280)) + fadeOut(tween(140)))
            },
            label = "onboarding-page",
        ) { index ->
            OnboardingScreen(
                page = pages[index],
                pageNumber = index + 1,
                pageCount = pages.size,
                onBack = { if (pageIndex > 0) pageIndex -= 1 },
                onNext = { if (pageIndex < pages.lastIndex) pageIndex += 1 },
            )
        }
    }
}
