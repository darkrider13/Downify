package com.downix.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay

/**
 * Lets plain helper functions (open / share / copy failures) show a message in the same island as the
 * rest of the app. If the screen is not up (no sink), it falls back to a normal system toast.
 */
internal object DownixMessages {
    @Volatile
    var sink: ((String) -> Unit)? = null

    fun show(context: Context, text: String) {
        val s = sink
        Handler(Looper.getMainLooper()).post {
            if (s != null) s(text) else Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * Small black capsule (design C) that drops down from the status bar (like a phone "island" notification), stays a
 * moment and slides back up. It lives in its own non-touchable window so it also shows above popups.
 * Only one light animation (slide + fade + a tiny scale), nothing heavy.
 */
@Composable
internal fun DownixIsland(text: String?, topInset: Dp) {
    var alive by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf("") }
    if (text != null) last = text
    LaunchedEffect(text != null) {
        if (text != null) alive = true else {
            delay(320) // let the slide-up finish, then drop the window
            alive = false
        }
    }
    if (!alive) return

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.let { w ->
                val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                w.setFlags(flags, flags)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.setDimAmount(0f)
                w.setGravity(Gravity.TOP)
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        }
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { entered = true }
        val p by animateFloatAsState(
            targetValue = if (entered && text != null) 1f else 0f,
            animationSpec = tween(if (text != null) 300 else 240, easing = FastOutSlowInEasing),
            label = "island"
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = topInset + 8.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                Modifier
                    .graphicsLayer {
                        // starts above the screen edge and settles into place; reads p only while drawing
                        translationY = -(1f - p) * (size.height + (topInset + 8.dp).toPx())
                        alpha = p
                        val k = 0.88f + 0.12f * p
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .widthIn(max = 380.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black)
                    .padding(start = 12.dp, end = 20.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // thin white ring with a small tick: light, no filled circle
                Box(
                    Modifier.size(24.dp).border(1.75.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(DownixIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.width(11.dp))
                Text(
                    last,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}
