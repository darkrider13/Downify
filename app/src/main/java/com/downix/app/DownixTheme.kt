package com.downix.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/* ------------------------------------------------------------------ */
/*  Downix UI theme: AMOLED Dark (from the Downix_Design_AI pack) */
/*  Dark only.                                                         */
/* ------------------------------------------------------------------ */

@Immutable
class DownixColors(
    val isDark: Boolean,
    val background: Color,
    val text: Color,
    val textSecondary: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val green: Color,        // "Completed", speed, percent, Download button
    val greenBar: Color,     // progress bar
    val onGreen: Color,
    val red: Color,          // delete, cancel, clear finished
    val onRed: Color,
    val track: Color,        // progress track
    val paused: Color,       // paused bar / knob
    val divider: Color,
    val sheetFill: Color,    // bottom sheets, toast, dialogs
    val scrim: Color,        // dialog / sheet scrim
    val plusOverlay: Color,  // overlay behind the + menu
    val whiteBorder: Color,  // border of the white buttons
    val toggleOffTrack: Color,
    val toggleOffBorder: Color,
    val selected: Color,     // selected chip / segment (Day: deep ink, Dark: white)
    val onSelected: Color    // text on the selected chip / segment
)

private val White = Color(0xFFFFFFFF)
private val Black = Color(0xFF000000)

/**
 * true  = pure black background (no colored glows) and cards made to match it.
 * false = the old look (soft colored glows, glass cards).
 * To go back to the old design, change this one word to false.
 */
private const val PURE_BLACK = true

val DownixDark = DownixColors(
    isDark = true,
    background = Black,
    text = Color(0xFFF5F5F5),
    textSecondary = Color(0xFFA6A6AA),
    glassFill = White.copy(alpha = if (PURE_BLACK) 0.075f else 0.06f),
    glassBorder = White.copy(alpha = if (PURE_BLACK) 0.10f else 0.13f),
    glassHighlight = White.copy(alpha = if (PURE_BLACK) 0.05f else 0.06f),
    green = Color(0xFF00FF00),
    greenBar = Color(0xFF00FF00),
    onGreen = Black,
    red = Color(0xFFFF0000),
    onRed = Black,
    track = White.copy(alpha = 0.14f),
    paused = Color(0xFF7A7A80),
    divider = White.copy(alpha = 0.10f),
    sheetFill = if (PURE_BLACK) Color(0xFF141414) else Color(0xFF1A1A1F), // fully solid: nothing behind a popup / toast shows through
    scrim = Black.copy(alpha = 0.70f),
    plusOverlay = Black.copy(alpha = 0.70f),
    whiteBorder = White,
    toggleOffTrack = White.copy(alpha = 0.14f),
    toggleOffBorder = White.copy(alpha = 0.10f),
    selected = White,
    onSelected = Black
)

val LocalDownixColors = staticCompositionLocalOf { DownixDark }

/** Short access: `val c = Downix.colors` inside any composable. */
object Downix {
    val colors: DownixColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDownixColors.current
}

@Composable
fun DownixTheme(content: @Composable () -> Unit) {
    val colors = DownixDark
    val scheme = darkColorScheme(
        primary = colors.text,
        onPrimary = colors.background,
        background = colors.background,
        surface = colors.background,
        onSurface = colors.text
    )
    CompositionLocalProvider(LocalDownixColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/* ------------------------------------------------------------------ */
/*  Background: very soft radial glows (ellipses, fade out at 70 %)    */
/* ------------------------------------------------------------------ */

private fun DrawScope.glow(color: Color, cxFrac: Float, cyFrac: Float, rxDp: Float, ryDp: Float) {
    val rx = rxDp.dp.toPx()
    val ry = ryDp.dp.toPx()
    val center = Offset(size.width * cxFrac, size.height * cyFrac)
    withTransform({ scale(1f, ry / rx, center) }) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to color,
                0.7f to color.copy(alpha = 0f),
                center = center,
                radius = rx
            ),
            radius = rx,
            center = center
        )
    }
}

@Composable
fun DownixBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Downix.colors
    // Dark mode: the top and bottom of the screen fade to black (under the status bar and the navigation bar),
    // so the system bars blend into the app and never look like separate strips.
    val topFade = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 72.dp
    val bottomFade = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 230.dp
    Box(
        modifier
            .fillMaxSize()
            .background(c.background)
            .drawBehind {
                if (c.isDark && !PURE_BLACK) {
                    glow(Color(0xFF28D2C8).copy(alpha = 0.18f), 0f, 0f, 420f, 340f)
                    glow(Color(0xFF826EFF).copy(alpha = 0.18f), 1f, 0.24f, 400f, 400f)
                    glow(Color(0xFF4682FF).copy(alpha = 0.10f), 0.20f, 0.58f, 360f, 320f)
                    glow(Color(0xFF28D2C8).copy(alpha = 0.10f), 1f, 0.80f, 360f, 340f)
                    glow(Color(0xFFFF6EA5).copy(alpha = 0.13f), 0.08f, 1f, 480f, 400f)
                    val top = topFade.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.92f),
                            0.55f to Color.Black.copy(alpha = 0.45f),
                            1f to Color.Transparent,
                            startY = 0f,
                            endY = top
                        ),
                        size = Size(size.width, top)
                    )
                    val bottom = bottomFade.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.35f to Color.Black.copy(alpha = 0.55f),
                            0.70f to Color.Black.copy(alpha = 0.9f),
                            1f to Color.Black,
                            startY = size.height - bottom,
                            endY = size.height
                        ),
                        topLeft = Offset(0f, size.height - bottom),
                        size = Size(size.width, bottom)
                    )
                } else if (!c.isDark) {
                    glow(Color(0xFF9FEDE2), 0.05f, 0f, 430f, 360f)
                    glow(Color(0xFFC8C0F8), 1f, 0.20f, 400f, 430f)
                    glow(Color(0xFFF0C6D3), 0.08f, 1f, 520f, 460f)
                }
            },
        content = content
    )
}

/* ------------------------------------------------------------------ */
/*  Surfaces and press feedback                                        */
/* ------------------------------------------------------------------ */

/** Soft glass surface. strong = the more opaque sheet / dialog fill. */
internal fun Modifier.glass(
    shape: Shape = RoundedCornerShape(16.dp),
    strong: Boolean = false,
    flat: Boolean = false
): Modifier = composed {
    val c = Downix.colors
    val fill = if (strong) c.sheetFill else c.glassFill
    this
        .then(
            if (c.isDark || flat) Modifier else Modifier.shadow(
                elevation = 4.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0xFF37416E).copy(alpha = 0.10f),
                spotColor = Color(0xFF37416E).copy(alpha = 0.10f)
            )
        )
        .clip(shape)
        .background(fill, shape)
        .drawBehind {
            if (c.isDark) {
                val inset = 14.dp.toPx()
                drawLine(
                    color = c.glassHighlight,
                    start = Offset(inset, 0.5f),
                    end = Offset(size.width - inset, 0.5f),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
        .border(1.dp, c.glassBorder, shape)
}

/**
 * Cheap edge fade for a lazy list: each card gets its own alpha depending on how far it has slid past the top
 * or bottom edge. No full-screen offscreen layer and no mask, so scrolling stays smooth. Cards in the middle
 * keep alpha 1 (no extra layer at all). The lookup is read only while drawing, so nothing recomposes.
 */
internal fun Modifier.fadeAtListEdges(state: LazyListState, key: Any, reach: Float = 1.3f): Modifier = this.graphicsLayer {
    val info = state.layoutInfo
    val it = info.visibleItemsInfo.firstOrNull { v -> v.key == key }
    if (it == null || it.size <= 0) {
        alpha = 1f
        scaleX = 1f
        scaleY = 1f
    } else {
        val size = it.size.toFloat()
        val top = info.viewportStartOffset.toFloat()
        val bottom = info.viewportEndOffset.toFloat()
        // longer fade distance (1.3 card heights) + smoothstep curve = a deeper, softer fade
        val leaving = ((it.offset + size - top) / (size * reach)).coerceIn(0f, 1f)
        val entering = ((bottom - it.offset) / (size * reach)).coerceIn(0f, 1f)
        val t = minOf(leaving, entering)
        val eased = t * t * (3f - 2f * t)
        alpha = eased
        // Light scroll animation: a card that slides out of / into the screen also shrinks a little
        // (to 93%) toward the side that stays on screen, then grows to full size. Same graphicsLayer, so it is
        // free: no extra layer, no recomposition.
        val s = 0.93f + 0.07f * eased
        scaleX = s
        scaleY = s
        transformOrigin = TransformOrigin(0.5f, if (leaving < entering) 1f else 0f)
    }
}

private val EDGE_CURVE = floatArrayOf(1f, 0.92f, 0.72f, 0.42f, 0.16f, 0f)

/**
 * Draws the content with a soft top / bottom fade (gradient mask) WITHOUT one big offscreen layer.
 * The old way put the WHOLE scrolling area into an offscreen buffer that was redrawn on every scroll frame
 * (heavy on mid-range phones: this was the main reason scrolling felt "sticky"). Now the middle part is drawn
 * normally and only the two thin edge strips get a small offscreen layer with the mask. Same look, far less
 * GPU work. Strip edges are rounded to whole pixels, so there is no seam between the parts.
 */
private fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.drawWithEdgeMask(
    topPx: Float,
    bottomPx: Float,
    topStrength: Float,
    bottomStrength: Float
) {
    val scope = this
    val w = size.width
    val h = size.height
    val topH = if (topStrength > 0.001f) kotlin.math.round(topPx).coerceIn(0f, h) else 0f
    val botH = if (bottomStrength > 0.001f) kotlin.math.round(bottomPx).coerceIn(0f, h - topH) else 0f
    if (topH <= 0f && botH <= 0f) {
        drawContent()
        return
    }
    fun faded(strength: Float, a: Float) = Color.Black.copy(alpha = 1f - strength * (1f - a))

    // middle: plain drawing, no extra layer
    clipRect(0f, topH, w, h - botH) { scope.drawContent() }

    if (topH > 0f) {
        clipRect(0f, 0f, w, topH) {
            drawIntoCanvas {
                it.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, w, topH), androidx.compose.ui.graphics.Paint())
            }
            scope.drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = EDGE_CURVE.reversed().map { faded(topStrength, it) },
                    startY = 0f,
                    endY = topH
                ),
                size = Size(w, topH),
                blendMode = BlendMode.DstIn
            )
            drawIntoCanvas { it.restore() }
        }
    }
    if (botH > 0f) {
        clipRect(0f, h - botH, w, h) {
            drawIntoCanvas {
                it.saveLayer(androidx.compose.ui.geometry.Rect(0f, h - botH, w, h), androidx.compose.ui.graphics.Paint())
            }
            scope.drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = EDGE_CURVE.map { faded(bottomStrength, it) },
                    startY = h - botH,
                    endY = h
                ),
                topLeft = Offset(0f, h - botH),
                size = Size(w, botH),
                blendMode = BlendMode.DstIn
            )
            drawIntoCanvas { it.restore() }
        }
    }
}

/**
 * Soft fade at the top and bottom edge of a scrolling lazy list, for Day and Night alike.
 * The top fade appears only once the list is scrolled away from the start, the bottom fade only while more
 * cards wait below. Read only while drawing, so scrolling never recomposes anything.
 */
internal fun Modifier.listEdgeFade(
    state: LazyListState,
    top: Dp = 30.dp,
    bottom: Dp = 120.dp
): Modifier = this.drawWithContent {
    val ramp = 48.dp.toPx() // how far a card must travel past the edge for the fade to be at full strength
    val info = state.layoutInfo
    val topStrength =
        if (state.firstVisibleItemIndex > 0) 1f
        else (state.firstVisibleItemScrollOffset / ramp).coerceIn(0f, 1f)
    val last = info.visibleItemsInfo.lastOrNull()
    val bottomStrength =
        if (last == null) 0f
        else if (last.index < info.totalItemsCount - 1) 1f
        else {
            val contentEnd = (last.offset + last.size).toFloat()
            val restLine = (info.viewportEndOffset - info.afterContentPadding).toFloat()
            ((contentEnd - restLine) / ramp).coerceIn(0f, 1f)
        }
    drawWithEdgeMask(top.toPx(), bottom.toPx(), topStrength, bottomStrength)
}

/**
 * Same soft top / bottom edge fade as [listEdgeFade], for a normal scrolling Column (Settings page).
 * Put it BEFORE verticalScroll in the modifier chain, so the fade sits on the viewport. The top fade grows once
 * the page is scrolled down, the bottom fade stays while more settings wait below. Read only while drawing.
 */
internal fun Modifier.scrollEdgeFade(
    state: androidx.compose.foundation.ScrollState,
    top: Dp = 28.dp,
    bottom: Dp = 90.dp
): Modifier = this.drawWithContent {
    val ramp = 48.dp.toPx()
    val topStrength = (state.value / ramp).coerceIn(0f, 1f)
    val bottomStrength = ((state.maxValue - state.value) / ramp).coerceIn(0f, 1f)
    drawWithEdgeMask(top.toPx(), bottom.toPx(), topStrength, bottomStrength)
}

/** WHITE button surface: the default look for normal actions. */
internal fun Modifier.whiteButton(shape: Shape = CircleShape): Modifier = composed {
    val c = Downix.colors
    this
        .shadow(
            elevation = 2.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.12f),
            spotColor = Color.Black.copy(alpha = 0.12f)
        )
        .clip(shape)
        .background(White, shape)
        .border(1.dp, c.whiteBorder, shape)
}

/** Surface of a SELECTED chip / segment: the white pill. */
internal fun Modifier.selectedSurface(shape: Shape): Modifier = this.whiteButton(shape)

/** Soft press feedback (spring scale) for every tappable element. */
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.pressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    bounce: Float = 0.55f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = bounce, stiffness = 600f),
        label = "press"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .then(
            if (onLongClick == null) {
                Modifier.clickable(
                    interactionSource = source,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
            } else {
                Modifier.combinedClickable(
                    interactionSource = source,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                    onClick = onClick
                )
            }
        )
}

/**
 * Swipe a card to the LEFT to delete it. The card follows the finger over a red strip with a trash icon.
 * Past 1/3 of the width (or a fast flick) it slides out, then [onSwiped] opens the delete popup. While that
 * popup is open ([parked] = true) the card stays out of sight; when the popup closes without deleting,
 * the card slides back by itself. A short swipe just springs back.
 */
@Composable
internal fun SwipeToDeleteBox(
    enabled: Boolean,
    parked: Boolean,
    onSwiped: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = Downix.colors
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    // x: how far the card is pulled to the left (0 or negative). Read only while drawing / placing.
    var x by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var leaving by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    val currentOnSwiped by rememberUpdatedState(onSwiped)
    // soft red while dragging, full red once the delete point is passed; the trash icon pops a little then
    val panelColor by animateColorAsState(
        if (armed) c.red else c.red.copy(alpha = 0.7f),
        tween(160, easing = FastOutSlowInEasing),
        label = "swipePanel"
    )
    val iconPop by animateFloatAsState(
        if (armed) 1.2f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "swipeIconPop"
    )

    LaunchedEffect(parked) {
        if (!parked && !leaving && x != 0f) {
            animate(x, 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { v, _ -> x = v }
            armed = false
        }
    }

    val dragState = rememberDraggableState { delta ->
        if (!leaving) {
            x = (x + delta).coerceIn(-widthPx, 0f)
            val past = -x > widthPx * 0.33f
            if (past != armed) {
                armed = past
                if (past) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    Box(
        modifier
            .onSizeChanged { widthPx = it.width.toFloat() }
            .drawBehind {
                val reveal = -x
                if (reveal > 0.5f) {
                    // a small gap keeps the card edge and the red panel clearly apart (no merged corners)
                    val gap = 6.dp.toPx()
                    val w = (reveal - gap).coerceAtLeast(0f)
                    val fade = (reveal / 32.dp.toPx()).coerceIn(0f, 1f)
                    if (w > 0f) {
                        drawRoundRect(
                            color = panelColor.copy(alpha = panelColor.alpha * fade),
                            topLeft = Offset(size.width - w, 0f),
                            size = Size(w, size.height),
                            cornerRadius = CornerRadius(16.dp.toPx())
                        )
                    }
                }
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                enabled = enabled && !leaving,
                onDragStopped = { velocity ->
                    val shouldDelete = -x > widthPx * 0.33f || (velocity < -1400f && -x > widthPx * 0.12f)
                    if (shouldDelete) {
                        leaving = true
                        scope.launch {
                            animate(x, -widthPx, animationSpec = tween(200, easing = FastOutLinearInEasing)) { v, _ -> x = v }
                            currentOnSwiped()
                            leaving = false
                        }
                    } else {
                        scope.launch {
                            animate(x, 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)) { v, _ -> x = v }
                            armed = false
                        }
                    }
                }
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Icon(
            DownixIcons.Trash,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .padding(end = 22.dp)
                .size(22.dp)
                .graphicsLayer {
                    val reveal = -x
                    val t = ((reveal - 24.dp.toPx()) / 40.dp.toPx()).coerceIn(0f, 1f)
                    alpha = t
                    val k = (0.6f + 0.4f * t) * iconPop
                    scaleX = k
                    scaleY = k
                    translationX = (1f - t) * 14.dp.toPx()
                }
        )
        Box(
            Modifier.fillMaxWidth().graphicsLayer {
                translationX = x
                // the card eases back a little while it is pulled: slightly smaller and softer
                val p = if (widthPx > 0f) (-x / (widthPx * 0.33f)).coerceIn(0f, 1f) else 0f
                val k = 1f - 0.02f * p
                scaleX = k
                scaleY = k
                alpha = 1f - 0.12f * p
            }
        ) { content() }
    }
}

/* ------------------------------------------------------------------ */
/*  Buttons                                                            */
/* ------------------------------------------------------------------ */

/**
 * Round WHITE icon button (pause / play / open / + / -). Default size 34.
 * The tap area is always at least 40 dp, the circle itself keeps [size].
 */
@Composable
internal fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    enabled: Boolean = true
) {
    val touch = if (size < 40.dp) 40.dp else size
    Box(
        modifier
            .size(touch)
            .alpha(if (enabled) 1f else 0.4f)
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(size).whiteButton(CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = Color.Black, modifier = Modifier.size(if (size >= 42.dp) 22.dp else 18.dp))
        }
    }
}

/**
 * Icon-only action button for the home screen (pause all, pause, resume, retry, open): no background circle.
 * 40 dp tap area, 22 dp icon. Pressing squeezes it a little. When [icon] changes (pause <-> play) the old
 * icon fades out and the new one fades in slowly and smoothly (soft crossfade, small scale, no bounce / spin),
 * so the change is gentle and does not flash.
 */
@Composable
internal fun AnimatedIconButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optimisticIcon: ImageVector? = null,
    animateSwap: Boolean = true
) {
    val alpha by animateFloatAsState(if (enabled) 1f else 0.35f, tween(200), label = "iconButtonAlpha")
    // The play / pause icon swaps at once on tap (does not wait for the engine) and goes back to the
    // real icon when the state changes.
    var tapped by remember(icon) { mutableStateOf(false) }
    LaunchedEffect(tapped) {
        if (tapped) {
            delay(1500)
            tapped = false
        }
    }
    val shown = if (tapped && optimisticIcon != null) optimisticIcon else icon
    Box(
        modifier
            .size(40.dp)
            .alpha(alpha)
            .pressable(
                enabled = enabled,
                pressedScale = 0.92f,
                onClick = {
                    if (optimisticIcon != null) tapped = true
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!animateSwap) {
            // list cards: instant swap, no AnimatedContent per card (lighter while scrolling)
            Icon(shown, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
        } else {
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    (fadeIn(tween(320, delayMillis = 120, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.88f, animationSpec = tween(320, delayMillis = 120, easing = FastOutSlowInEasing))
                        ) togetherWith
                        (fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.88f, animationSpec = tween(240, easing = FastOutSlowInEasing)))
                },
                label = "iconSwap"
            ) { icn ->
                Icon(
                    icn,
                    contentDescription = description,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/** Plain icon without a background (search, settings, red cancel / trash). 40 dp tap area, 18 dp icon. */
@Composable
internal fun PlainIconButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp
) {
    Box(
        modifier
            .size(40.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .pressable(
                enabled = enabled || onDisabledClick != null,
                onClick = if (enabled) onClick else (onDisabledClick ?: {})
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/**
 * Pill button, 42 dp high, 13 sp bold.
 *  - default            : WHITE (normal actions)
 *  - green = true       : only the main "Download" button
 *  - danger = true      : RED filled ("Delete")
 *  - outlineRed = true  : RED outline ("Cancel")
 *  - small = true       : 32 dp high, 12 sp semibold
 * [primary] is kept only so old calls still compile; it no longer changes the look.
 */
@Composable
internal fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    danger: Boolean = false,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    green: Boolean = false,
    outlineRed: Boolean = false,
    small: Boolean = false
) {
    val c = Downix.colors
    val shape = CircleShape
    val fill: Color
    val content: Color
    val border: Color
    when {
        green -> { fill = c.green; content = c.onGreen; border = c.green }
        danger -> { fill = c.red; content = c.onRed; border = c.red }
        outlineRed -> { fill = c.red; content = c.onRed; border = c.red }
        else -> { fill = White; content = Color.Black; border = c.whiteBorder }
    }
    val look = if (fill == White) {
        Modifier.whiteButton(shape)
    } else {
        Modifier.clip(shape).background(fill, shape).border(1.dp, border, shape)
    }
    Row(
        modifier
            .pressable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .then(look)
            .heightIn(min = if (small) 32.dp else 42.dp)
            .padding(horizontal = if (small) 14.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            color = content,
            fontSize = if (small) 12.sp else 13.sp,
            fontWeight = if (small) FontWeight.SemiBold else FontWeight.Bold
        )
    }
}

/** Pop-up container (still used by the dialogs that get their bottom-sheet look in the next steps). */
@Composable
internal fun GlassDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
            )
        ) {
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(24.dp), strong = true)
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                content = content
            )
        }
    }
}


/**
 * Which popups are open right now. Every popup registers itself here, so the app screen can blur while any
 * popup is open, and a popup that has ANOTHER popup opened above it blurs too.
 */
internal object PopupLayers {
    var count by mutableIntStateOf(0)
    /** Number of open popups that must appear / disappear with no animation (the blur behind them snaps too). */
    var instant by mutableIntStateOf(0)
}

/**
 * Blur behind popups, no dark dim. It is a GPU RenderEffect on the layer (Android 12+; older phones simply show
 * the app un-blurred). It is applied in the app screen ([MainActivity]) on a layer that fills the real screen, so
 * the blur reaches the status bar and the navigation bar area too. [active] fades the blur in and out; the value
 * is read only while drawing, so nothing recomposes.
 */
internal fun Modifier.blurWhen(active: Boolean, maxRadius: Dp = 14.dp): Modifier = composed {
    val maxPx = with(LocalDensity.current) { maxRadius.toPx() }
    this.graphicsLayer {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            renderEffect = if (active) BlurEffect(maxPx, maxPx, TileMode.Clamp) else null
        }
    }
}

/**
 * Call inside a popup. Registers the popup in [PopupLayers] and returns whether another popup is open above this
 * one (then this popup should blur). Popups are drawn INSIDE the app window now (no separate Dialog window), so
 * there is no window to configure, no focus change and no inset change when popups open / close on top of each
 * other: that was the cause of the jolts.
 */
@Composable
internal fun rememberPopupCovered(closing: Boolean = false): Boolean {
    val level = remember { Snapshot.withoutReadObservation { PopupLayers.count } }
    // true while this popup is counted in PopupLayers. A popup that starts closing lets go of its count at once,
    // so the blur behind it ends together with the close.
    val registered = remember { booleanArrayOf(false) }
    DisposableEffect(Unit) {
        PopupLayers.count++
        registered[0] = true
        onDispose {
            if (registered[0]) {
                registered[0] = false
                PopupLayers.count--
            }
        }
    }
    SideEffect {
        if (closing && registered[0]) {
            registered[0] = false
            PopupLayers.count--
        }
    }
    return PopupLayers.count > level + 1
}

/**
 * No bottom sheets any more: every old "sheet" (Delete, Update, Details, Cancel, Clear...) now opens as the same
 * centred popup as "Add link". The name is kept so every existing call site keeps working unchanged.
 */
@Composable
internal fun GlassBottomSheet(
    onDismiss: () -> Unit,
    title: String,
    instant: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCenterDialog(onDismiss = onDismiss, title = title, instant = instant, content = content)
}

/**
 * Centered pop-up: glass card locked in the exact middle of the screen. It is drawn as an overlay inside the app
 * window (NOT a separate Dialog window), so stacking popups, copy overlays or focus changes can never move it.
 * Only the keyboard lifts it, and it follows the keyboard frame by frame. Tap outside or Back closes it.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun GlassCenterDialog(
    onDismiss: () -> Unit,
    title: String,
    instant: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Downix.colors
    BackHandler(onBack = onDismiss)

    val progress = remember { Animatable(if (instant) 1f else 0f) }
    if (instant) {
        DisposableEffect(Unit) {
            PopupLayers.instant++
            onDispose { PopupLayers.instant-- }
        }
    }
    val covered = rememberPopupCovered()
    LaunchedEffect(Unit) {
        if (instant) return@LaunchedEffect
        withFrameNanos { }
        progress.animateTo(1f, tween(150, easing = FastOutSlowInEasing))
    }

    // The keyboard goes down together with the popup (the text field inside it leaves the screen).
    val view = LocalView.current
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                (view.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                    as android.view.inputmethod.InputMethodManager)
                    .hideSoftInputFromWindow(view.windowToken, 0)
            }
        }
    }

    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    // Stable bar sizes (they do not change when a bar hides for a moment).
    val navStable = WindowInsets.navigationBarsIgnoringVisibility
    val statusStable = WindowInsets.statusBarsIgnoringVisibility
    // Keyboard lift (Android 11+; older phones resize the whole window instead). The system animates the keyboard
    // itself, so its per-frame value is followed 1:1 with no second animation on top (that made the card lag).
    // Only a sudden big jump (some keyboards) glides.
    val lift = remember { Animatable(0f) }
    LaunchedEffect(density) {
        if (android.os.Build.VERSION.SDK_INT < 30) return@LaunchedEffect
        val jumpPx = with(density) { 96.dp.toPx() }
        snapshotFlow {
            (imeInsets.getBottom(density) - navStable.getBottom(density)).coerceAtLeast(0).toFloat()
        }.collectLatest { target ->
            if (kotlin.math.abs(target - lift.value) <= jumpPx) {
                lift.snapTo(target)
            } else {
                lift.animateTo(target, tween(240, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .blurWhen(covered)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                // Read only in the layout phase: no recomposition on every keyboard frame.
                .layout { measurable, constraints ->
                    // Same safe margin at the top and the bottom, so the centre is exactly the screen centre.
                    val pad = maxOf(statusStable.getTop(density), navStable.getBottom(density))
                    val h = (constraints.maxHeight - lift.value.toInt() - 2 * pad).coerceAtLeast(0)
                    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, pad) }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .graphicsLayer { alpha = progress.value }
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(24.dp), strong = true, flat = true)
                    // swallow taps so they do not reach the scrim
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    title,
                    color = c.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

/** Single-line glass input, height 44, radius 12 (design: "File link"). */
@Composable
internal fun GlassField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = Downix.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(c.glassFill, shape)
            .border(1.dp, if (isError) c.red else c.glassBorder, shape)
            .padding(start = 14.dp, end = if (trailing != null) 2.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = c.textSecondary, fontSize = 13.sp, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 13.sp),
                cursorBrush = SolidColor(c.text),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = if (focusRequester != null) Modifier.fillMaxWidth().focusRequester(focusRequester) else Modifier.fillMaxWidth()
            )
        }
        if (trailing != null) trailing()
    }
}


/** Checkbox from the design: 22 dp, radius 7. Unchecked = 2 dp gray border, checked = white box with a black tick. */
@Composable
internal fun DownixCheckbox(checked: Boolean, modifier: Modifier = Modifier) {
    val c = Downix.colors
    val shape = RoundedCornerShape(7.dp)
    val spec = tween<Float>(180, easing = FastOutSlowInEasing)
    val t by animateFloatAsState(if (checked) 1f else 0f, spec, label = "checkboxT")
    val fill by animateColorAsState(
        if (checked) Color.White else Color.White.copy(alpha = 0f),
        tween(180, easing = FastOutSlowInEasing),
        label = "checkboxFill"
    )
    val borderColor by animateColorAsState(
        if (checked) c.whiteBorder else c.paused,
        tween(180, easing = FastOutSlowInEasing),
        label = "checkboxBorder"
    )
    val borderWidth by animateDpAsState(if (checked) 1.dp else 2.dp, tween(180, easing = FastOutSlowInEasing), label = "checkboxBorderW")
    Box(
        modifier
            .size(22.dp)
            .clip(shape)
            .background(fill, shape)
            .border(width = borderWidth, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            DownixIcons.Check,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier
                .size(15.dp)
                .graphicsLayer {
                    alpha = t
                    val k = 0.5f + 0.5f * t
                    scaleX = k
                    scaleY = k
                }
        )
    }
}

/** Pill toast from the design: glass, height 48, 28 white circle with a black tick + 13sp text. */
@Composable
internal fun DownixToast(text: String, modifier: Modifier = Modifier) {
    val c = Downix.colors
    Row(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(24.dp), strong = true, flat = true)
            .heightIn(min = 48.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(DownixIcons.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 3)
    }
}

/* ------------------------------------------------------------------ */
/*  Icons: thin 1.8 stroke, same paths as the design pack (24x24)      */
/* ------------------------------------------------------------------ */

internal object DownixIcons {
    private fun icon(name: String, vararg paths: String): ImageVector = iconW(name, 1.8f, *paths)

    /** Same as [icon] but with its own stroke width (the pause bars are a little bolder). */
    private fun iconW(name: String, strokeWidth: Float, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }.build()

    val Search by lazy { icon("Search", "M5 11a6 6 0 1 0 12 0a6 6 0 1 0-12 0", "M20 20l-4.5-4.5") }
    val Pause by lazy { iconW("Pause", 2.8f, "M9 6v12M15 6v12") }
    val SelectAll by lazy {
        icon("SelectAll", "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M8 12l3 3 5-6")
    }
    val ClearAll by lazy { icon("ClearAll", "M4 7h16M4 12h11M4 17h7") }
    /** Classic cog: toothed outline + centre ring. */
    val Settings by lazy {
        icon(
            "Settings",
            "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
            "M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0"
        )
    }
    /** Official WhatsApp logo shape (filled, one colour: takes the tint of the icon button). */
    val WhatsApp by lazy {
        ImageVector.Builder(
            name = "WhatsApp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = PathParser().parsePathString("M17.472 14.382c-.297-.149-1.758-.867-2.03-.967-.273-.099-.471-.148-.67.15-.197.297-.767.966-.94 1.164-.173.199-.347.223-.644.075-.297-.15-1.255-.463-2.39-1.475-.883-.788-1.48-1.761-1.653-2.059-.173-.297-.018-.458.13-.606.134-.133.298-.347.446-.52.149-.174.198-.298.298-.497.099-.198.05-.371-.025-.52-.075-.149-.669-1.612-.916-2.207-.242-.579-.487-.5-.669-.51-.173-.008-.371-.01-.57-.01-.198 0-.52.074-.792.372-.272.297-1.04 1.016-1.04 2.479 0 1.462 1.065 2.875 1.213 3.074.149.198 2.096 3.2 5.077 4.487.709.306 1.262.489 1.694.625.712.227 1.36.195 1.871.118.571-.085 1.758-.719 2.006-1.413.248-.694.248-1.289.173-1.413-.074-.124-.272-.198-.57-.347m-5.421 7.403h-.004a9.87 9.87 0 0 1 -5.031-1.378l-.361-.214-3.741.982.998-3.648-.235-.374a9.86 9.86 0 0 1 -1.51-5.26c.001-5.45 4.436-9.884 9.888-9.884 2.64 0 5.122 1.03 6.988 2.898a9.825 9.825 0 0 1 2.893 6.994c-.003 5.45-4.437 9.884-9.885 9.884m8.413-18.297A11.815 11.815 0 0 0 12.05 0C5.495 0 .16 5.335.157 11.892c0 2.096.547 4.142 1.588 5.945L.057 24l6.305-1.654a11.882 11.882 0 0 0 5.683 1.448h.005c6.554 0 11.89-5.335 11.893-11.893a11.821 11.821 0 0 0-3.48-8.413z").toNodes(),
                fill = SolidColor(Color.Black)
            )
        }.build()
    }
    val Instagram by lazy {
        icon(
            "Instagram",
            "M7 2h10a5 5 0 0 1 5 5v10a5 5 0 0 1-5 5H7a5 5 0 0 1-5-5V7a5 5 0 0 1 5-5z",
            "M16 11.4A4 4 0 1 1 12.6 8 4 4 0 0 1 16 11.4z",
            "M17.5 6.5h.01"
        )
    }
    val Telegram by lazy { icon("Telegram", "M22 2L11 13", "M22 2l-7 20-4-9-9-4 20-7z") }
    val Play by lazy { icon("Play", "M8 5l11 7-11 7z") }
    val Close by lazy { icon("Close", "M6 6l12 12M18 6L6 18") }
    /** Thick cross (same stroke weight as the pause bars) for the "cancel / remove" button on download cards. */
    val CloseBold by lazy { iconW("CloseBold", 2.8f, "M6 6l12 12M18 6L6 18") }
    val OpenFile by lazy { icon("OpenFile", "M14 4h6v6M20 4l-9 9M18 14v6H4V6h6") }
    val Trash by lazy { icon("Trash", "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13") }
    val Plus by lazy { icon("Plus", "M12 5v14M5 12h14") }
    val Minus by lazy { icon("Minus", "M5 12h14") }
    val Square by lazy { icon("Square", "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z") }
    val Check by lazy { icon("Check", "M5 12l5 5 9-10") }
    val Back by lazy { icon("Back", "M15 5l-7 7 7 7") }
    val Link by lazy {
        icon(
            "Link",
            "M10 14a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-1 1M14 10a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l1-1"
        )
    }
    /** Two overlapping rounded squares ("copy"). */
    val Copy by lazy {
        icon(
            "Copy",
            "M4 10a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z",
            "M8 8V6a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2"
        )
    }
    val Clipboard by lazy { icon("Clipboard", "M9 4h6v3H9zM9 5H6v16h12V5h-3M9 14l2 2 4-4") }
    // U-shaped magnet with two pole bands: the torrent button in the + menu
    val Magnet by lazy { icon("Magnet", "M6 3h4v8a2 2 0 0 0 4 0V3h4v8a6 6 0 0 1-12 0zM6 8h4M14 8h4") }
    val Retry by lazy { icon("Retry", "M20 12a8 8 0 1 1-2.5-5.8M20 4v5h-5") }
    /** Two arrows chasing each other in a circle: "Download again" (start the same link over from the beginning). */
    val Restart by lazy { icon("Restart", "M20 11a8.1 8.1 0 0 0-15.5-2M4.5 5v4h4", "M4 13a8.1 8.1 0 0 0 15.5 2M19.5 19v-4h-4") }
    val Clock by lazy { icon("Clock", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0", "M12 7v5l3 2") }
    /** Clock with two small pause bars: the timer of a paused download. */
    val ClockPause by lazy { icon("ClockPause", "M20.9 13A9 9 0 1 1 11 3.1", "M12 7v5l3 2", "M18 16v4M21 16v4") }
    val Gauge by lazy { icon("Gauge", "M4.9 18a9 9 0 1 1 14.2 0", "M12 14l3.6-5", "M12 14h.01") }
    val CheckCircle by lazy { icon("CheckCircle", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0", "M8 12.5l3 3 5-6") }

    // File type tiles (video / zip / document come from the design, the rest follow the same style)
    val FileVideo by lazy { icon("FileVideo", "M4 5h16v14H4zM8 5v14M16 5v14M4 12h16") }
    val FileZip by lazy { icon("FileZip", "M5 3h14v18H5zM12 3v10M10 6h4M10 9h4") }
    val FileDoc by lazy { icon("FileDoc", "M6 3h8l4 4v14H6zM9 12h6M9 16h6") }
    val FileImage by lazy { icon("FileImage", "M4 5h16v14H4zM4 16l5-5 4 4 3-3 4 4M15 9.5h.01") }
    val FileAudio by lazy {
        icon("FileAudio", "M9 18V6l10-2v12M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0M19 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0")
    }
    val FileApp by lazy { icon("FileApp", "M12 3l8 4.5v9L12 21l-8-4.5v-9zM4 7.5l8 4.5 8-4.5M12 12v9") }
    val FileOther by lazy { icon("FileOther", "M6 3h8l4 4v14H6zM14 3v4h4") }
}
