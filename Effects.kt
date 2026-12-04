package com.kanhaiya.liquidglassdialer

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

/**
 * ColorOS 17 wala BUTTON STRETCH effect.
 *
 * Key / button dabate hi woh halka sa stretch hota hai —
 * chaudaai me thoda failta hai (scaleX badhta hai) aur
 * unchaai me thoda dabta hai (scaleY kam hota hai).
 * Zyada nahi — bilkul subtle, jaise asli ColorOS 17 me hota hai.
 * Chhodte hi spring ke saath wapas apni shape me aa jata hai (bouncy).
 *
 * bouncy = spring stiffness/damping
 * stretch = kitna stretch hoga (halka rakha hai)
 */
fun Modifier.pressStretch(
    enabled: Boolean = true,
    bouncy: Boolean = true,
    stretch: Boolean = true
): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }

    // Subtle values — zyada stretch nahi, sirf halka sa feel
    val targetX = if (pressed && enabled && stretch) 1.10f else 1f
    val targetY = if (pressed && enabled && stretch) 0.92f else 1f

    val spec = if (bouncy) spring<Float>(
        dampingRatio = 0.45f,          // bouncy spring-back
        stiffness = Spring.StiffnessMediumLow
    ) else spring<Float>(
        dampingRatio = 1f,
        stiffness = Spring.StiffnessHigh
    )

    val scaleX by animateFloatAsState(targetX, spec, label = "stretchX")
    val scaleY by animateFloatAsState(targetY, spec, label = "stretchY")

    this
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    do {
                        val event = awaitPointerEvent()
                        val up = event.changes.all { !it.pressed }
                        if (up) pressed = false
                    } while (!up)
                    pressed = false
                    down.consume()
                }
            }
        }
}
