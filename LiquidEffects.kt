package com.kanhaiya.liquidglassdialer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * LIQUID GLASS FLOATING HOVER effect — ColorOS 17 style.
 *
 * - Button/control par touch/hover aate hi woh halka sa UPAR uthta hai
 *   (slight lift, sirf -3dp — zyada nahi, bilkul gentle)
 * - Saath me soft liquid-glass GLOW aata hai (halki safed chamak)
 * - Chhodte hi spring ke saath naram tareeke se wapas baith jata hai
 * - Jab idle ho, ek bahut halki si "saans" jaisi float animation hai
 *   taaki poora dialer zinda / liquid lage — amplitude sirf 1dp hai
 */
fun Modifier.liquidFloat(enabled: Boolean = true): Modifier = composed {
    var hovering by remember { mutableStateOf(false) }

    val lift by animateFloatAsState(
        targetValue = if (hovering && enabled) -3f else 0f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquidLift"
    )
    val glow by animateFloatAsState(
        targetValue = if (hovering && enabled) 0.28f else 0.10f,
        animationSpec = tween(250),
        label = "liquidGlow"
    )
    // Idle gentle float — bahut halka, 1dp up-down
    val idle = rememberInfiniteTransition(label = "idleFloat")
    val idleY by idle.animateFloat(
        initialValue = 0f, targetValue = -1f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "idleY"
    )

    this
        .graphicsLayer {
            translationY = (lift + if (enabled) idleY else 0f) * density
            alpha = 0.92f + glow * 0.3f
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Enter, PointerEventType.Press -> hovering = true
                        PointerEventType.Exit, PointerEventType.Release -> hovering = false
                        else -> Unit
                    }
                }
            }
        }
}

/** Liquid glass surface: halka transparent safed, upar shine wali kinari, soft shadow. */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(28.dp),
    dark: Boolean = false,
    alpha: Float = 0.45f
): Modifier = this
    .shadow(14.dp, shape, spotColor = Color.Black.copy(alpha = 0.18f))
    .background(
        if (dark) Color.White.copy(alpha = alpha * 0.45f)
        else Color.White.copy(alpha = alpha),
        shape
    )
    .border(
        1.dp,
        Color.White.copy(alpha = if (dark) 0.28f else 0.65f),
        shape
    )
