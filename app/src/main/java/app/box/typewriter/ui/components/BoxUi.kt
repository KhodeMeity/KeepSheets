package app.box.typewriter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.util.PaperGrain
import kotlinx.coroutines.delay

/** Font used for titles and labels in the app chrome (set once in MainActivity). */
val LocalChromeFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

// ---------------------------------------------------------------------------------------------------
// Paper surfaces
// ---------------------------------------------------------------------------------------------------

/** A sheet of paper: coloured, with the same grain as the editor. */
@Composable
private fun Modifier.paperSurface(shape: Shape): Modifier {
    val c = LocalBoxColors.current
    val grain = remember(c.dark) { PaperGrain.brush(c.dark) }
    return this
        .clip(shape)
        .background(c.paper)
        .drawBehind { drawRect(grain) }
        .border(1.dp, c.outline, shape)
}

/**
 * The editor sheet: slightly arched at the top like paper bent around the platen, round at the bottom.
 */
class ArchedPaperShape(
    private val arch: Dp = 12.dp,
    private val corner: Dp = 30.dp,
    private val bottom: Dp = 20.dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = with(density) { arch.toPx() }
        val r = with(density) { corner.toPx() }
        val rb = with(density) { bottom.toPx() }
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(0f, h - rb)
            lineTo(0f, a + r)
            quadraticBezierTo(0f, a, r, a * 0.75f)
            quadraticBezierTo(w / 2f, -a * 0.5f, w - r, a * 0.75f)
            quadraticBezierTo(w, a, w, a + r)
            lineTo(w, h - rb)
            quadraticBezierTo(w, h, w - rb, h)
            lineTo(rb, h)
            quadraticBezierTo(0f, h, 0f, h - rb)
            close()
        }
        return Outline.Generic(p)
    }
}

// ---------------------------------------------------------------------------------------------------
// Dialog and bottom sheet (replace the stock Android AlertDialog / DropdownMenu)
// ---------------------------------------------------------------------------------------------------

@Composable
private fun BoxScrim(onDismiss: () -> Unit, content: @Composable BoxScope.(Float) -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val t by animateFloatAsState(if (shown) 1f else 0f, tween(220, easing = FastOutSlowInEasing), label = "scrim")
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f * t))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        ) { content(t) }
    }
}

/** Centered card on the paper, with the app's own keys as buttons. */
@Composable
fun BoxDialog(
    onDismiss: () -> Unit,
    title: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    message: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val c = LocalBoxColors.current
    val chrome = LocalChromeFont.current
    val shape = RoundedCornerShape(26.dp)
    BoxScrim(onDismiss) { t ->
        Column(
            Modifier
                .align(Alignment.Center)
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 28.dp)
                .widthIn(max = 380.dp)
                .graphicsLayer {
                    alpha = t
                    val s = 0.92f + 0.08f * t
                    scaleX = s
                    scaleY = s
                }
                .shadow(24.dp, shape)
                .paperSurface(shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(horizontal = 22.dp, vertical = 22.dp),
        ) {
            Text(
                title, fontFamily = chrome, fontWeight = FontWeight.Bold,
                fontSize = 18.sp, color = c.ink,
            )
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message, fontSize = 14.sp, lineHeight = 20.sp, color = c.ink.copy(alpha = 0.65f))
            }
            Spacer(Modifier.height(16.dp))
            content()
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                KeyCap(selected = false, onClick = onDismiss) {
                    Text(dismissLabel, fontSize = 14.sp, color = c.ink)
                }
                KeyCap(selected = true, onClick = onConfirm) {
                    Text(confirmLabel, fontSize = 14.sp, color = c.onAccent)
                }
            }
        }
    }
}

/** Bottom sheet that slides up over a dimmed screen. */
@Composable
fun BoxSheet(onDismiss: () -> Unit, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalBoxColors.current
    val chrome = LocalChromeFont.current
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    BoxScrim(onDismiss) { t ->
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = (1f - t) * 320.dp.toPx()
                    alpha = 0.3f + 0.7f * t
                }
                .shadow(20.dp, shape)
                .paperSurface(shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(c.ink.copy(alpha = 0.18f)),
            )
            Spacer(Modifier.height(14.dp))
            if (title != null) {
                Text(
                    title, fontFamily = chrome, fontSize = 12.sp, letterSpacing = 1.6.sp,
                    color = c.ink.copy(alpha = 0.45f),
                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                )
            }
            content()
        }
    }
}

@Composable
fun SheetRow(icon: BoxIcon, label: String, hint: String? = null, onClick: () -> Unit) {
    val c = LocalBoxColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) c.ink.copy(alpha = 0.07f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(c.keyFace)
                .border(1.dp, c.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) { BoxIconImage(icon, c.ink, size = 20.dp) }
        Column {
            Text(label, fontSize = 16.sp, color = c.ink)
            if (hint != null) Text(hint, fontSize = 12.sp, color = c.ink.copy(alpha = 0.45f))
        }
    }
}

// ---------------------------------------------------------------------------------------------------
// Toast (replaces android.widget.Toast)
// ---------------------------------------------------------------------------------------------------

@Stable
class ToastState {
    var message by mutableStateOf<String?>(null)
        private set
    var tick by mutableIntStateOf(0)
        private set

    fun show(text: String) {
        message = text
        tick++
    }

    fun clear() {
        message = null
    }
}

@Composable
fun rememberToastState(): ToastState = remember { ToastState() }

@Composable
fun ToastHost(state: ToastState, modifier: Modifier = Modifier) {
    val c = LocalBoxColors.current
    val chrome = LocalChromeFont.current
    val pill = RoundedCornerShape(50)
    val last = remember { arrayOf("") }
    val msg = state.message
    if (msg != null) last[0] = msg
    LaunchedEffect(state.tick) {
        if (state.tick > 0) {
            delay(1900)
            state.clear()
        }
    }
    AnimatedVisibility(
        visible = msg != null,
        modifier = modifier,
        enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { -it },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it },
    ) {
        Row(
            Modifier
                .shadow(12.dp, pill)
                .clip(pill)
                .background(c.panel)
                .border(1.dp, c.outline, pill)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxIconImage(BoxIcon.Check, c.accent, size = 16.dp, strokeWidth = 2f)
            Text(last[0], fontFamily = chrome, fontSize = 13.sp, color = c.ink)
        }
    }
}

// ---------------------------------------------------------------------------------------------------
// Inputs
// ---------------------------------------------------------------------------------------------------

@Composable
fun BoxTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onDone: () -> Unit = {},
) {
    val c = LocalBoxColors.current
    val chrome = LocalChromeFont.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused },
        singleLine = true,
        textStyle = TextStyle(color = c.ink, fontSize = 16.sp, fontFamily = chrome),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { inner ->
            Box(
                Modifier
                    .clip(shape)
                    .background(c.keyFace)
                    .border(1.5.dp, if (focused) c.accent else c.outline, shape)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 16.sp, fontFamily = chrome, color = c.ink.copy(alpha = 0.35f))
                }
                inner()
            }
        },
    )
}

@Composable
fun BoxSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val c = LocalBoxColors.current
    var widthPx by remember { mutableIntStateOf(1) }
    val thumbR = with(LocalDensity.current) { 11.dp.toPx() }
    // the gesture handlers live for the whole composition, so they read the latest callback / range
    val latestChange = rememberUpdatedState(onValueChange)
    val latestRange = rememberUpdatedState(range)
    fun fromX(x: Float): Float {
        val r = latestRange.value
        val span = (widthPx - 2 * thumbR).coerceAtLeast(1f)
        val f = ((x - thumbR) / span).coerceIn(0f, 1f)
        return r.start + f * (r.endInclusive - r.start)
    }
    val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    Canvas(
        modifier
            .height(36.dp)
            .onSizeChanged { widthPx = it.width }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(range.start, range.endInclusive), range)
                setProgress { v ->
                    latestChange.value(v.coerceIn(range.start, range.endInclusive))
                    true
                }
            }
            .pointerInput(Unit) { detectTapGestures { p -> latestChange.value(fromX(p.x)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    latestChange.value(fromX(change.position.x))
                }
            },
    ) {
        val cy = size.height / 2f
        val x0 = thumbR
        val x1 = size.width - thumbR
        val tx = x0 + (x1 - x0) * frac
        val trackH = 4.dp.toPx()
        drawRoundRect(c.ink.copy(alpha = 0.16f), Offset(x0, cy - trackH / 2), Size(x1 - x0, trackH), CornerRadius(trackH / 2))
        drawRoundRect(c.accent, Offset(x0, cy - trackH / 2), Size(tx - x0, trackH), CornerRadius(trackH / 2))
        drawCircle(Color.Black.copy(alpha = 0.18f), thumbR, Offset(tx, cy + 1.5.dp.toPx()))
        drawCircle(c.keyFace, thumbR, Offset(tx, cy))
        drawCircle(c.accent, thumbR * 0.38f, Offset(tx, cy))
    }
}

@Composable
fun BoxToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalBoxColors.current
    val knobX by animateDpAsState(if (checked) 21.dp else 3.dp, tween(160), label = "knob")
    val track by animateFloatAsState(if (checked) 1f else 0f, tween(160), label = "track")
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .width(48.dp)
            .height(28.dp)
            .clip(shape)
            .background(androidx.compose.ui.graphics.lerp(c.keySide, c.accent, track))
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ),
    ) {
        Box(
            Modifier
                .offset(x = knobX, y = 3.dp)
                .size(22.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) c.onAccent else c.keyFace),
        )
    }
}
