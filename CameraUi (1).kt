package com.example.camui

import androidx.compose.foundation.layout.fillMaxWidth

// =====================================================================
//  GIAO DIỆN CHỤP MỚI (theo hình 105342.png) - BƯỚC 2
//  - File này CHỈ vẽ giao diện, chưa nối camera thật (nối ở Bước 3).
//  - Chỉ dùng Compose ui + foundation, không cần thư viện thêm.
//  - Mọi vị trí tính theo hình gốc 1846x852 px, tự co giãn theo màn.
// =====================================================================

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

// ---------------------------------------------------------------------
// 1. DỮ LIỆU + SỰ KIỆN
// ---------------------------------------------------------------------

enum class BatteryLook { NORMAL, LOW, CRITICAL, EMPTY, CHARGING, SAVER }
enum class AfState { IDLE, FOCUSING, LOCKED, FAILED }

data class CameraUiState(
    val ss: String = "SS100",
    val fNumber: String = "F 1.5",
    val iso: String = "ISO 2500",
    val kelvin: String = "5500K",
    val activeFilterId: String = "None",
    val filterExpanded: Boolean = false,
    val filterRows: List<Pair<String, String>> = emptyList(),
    val filterCount: Int = 46,
    val lightUi: Boolean = false,
    val torchEnabled: Boolean = false,
    val flashPulseEnabled: Boolean = false,
    val shutter01: Float = 0.5f,
    val iso01: Float = 0.5f,
    val kelvin01: Float = 0.44f,
    val lunaSummary: String = "Original",
    val cameraSummary: List<String> = listOf("1080P", "30FPS"),
    val ev: Float = 0f,
    val evMin: Float = -3f,
    val evMax: Float = 3f,
    val batteryPct: Int = 100,
    val batteryLook: BatteryLook = BatteryLook.NORMAL,
    val batteryText: String = "GOOD",
    val tempC: Int = 34,
    val aspect: String = "4:3",
    val dr: String = "DR100",
    val focus01: Float = 0f,          // vị trí thanh Focus 0..1
    val focusText: String = "0.0",
    val zoom01: Float = 0f,           // vị trí thanh zoom 0..1
    val zoomText: String = "1.0x",
    val aeLocked: Boolean = false,
    val afLocked: Boolean = false,
    val hideOsd: Boolean = false,
    val filterOn: Boolean = false,
    val lunaLabel: String? = null,    // ví dụ "3.0"; null = chưa bật
    val busy: Boolean = false,        // đang xử lý -> vòng quay ở nút chụp
    val leafOn: Boolean = false,      // biểu tượng lá (tiết kiệm pin)
    val afX: Float = 0.5f,
    val afY: Float = 0.5f,
    val afState: AfState = AfState.IDLE,
    val timerSeconds: Int = 0,
    val timerMenuVisible: Boolean = false,
    val countdown: Int = 0,
    val levelVisible: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val batteryLow: Boolean = false,
    val batteryBlinkOn: Boolean = true,
    val fullscreenPreview: Boolean = false,
    val nightShotEnabled: Boolean = false,
    val nightShotDurationSeconds: Int = 5,
    val zoomBarVisible: Boolean = false,
)

class CameraUiActions(
    val onMenu: () -> Unit = {},
    val onLeaf: () -> Unit = {},
    val onAeL: () -> Unit = {},
    val onAfL: (Float, Float) -> Unit = { _, _ -> },
    val onFocusChange: (Float) -> Unit = {},
    val onEvChange: (Float) -> Unit = {},
    val onShutterFraction: (Float) -> Unit = {},
    val onIsoFraction: (Float) -> Unit = {},
    val onKelvinFraction: (Float) -> Unit = {},
    val onShutterAuto: () -> Unit = {},
    val onIsoAuto: () -> Unit = {},
    val onKelvinAuto: () -> Unit = {},
    val onTimerMenu: () -> Unit = {},
    val onTimerSelect: (Int) -> Unit = {},
    val onFullscreenPreview: () -> Unit = {},
    val onCycleNightShot: () -> Unit = {},
    val onZoomFinished: () -> Unit = {},
    val onFocusFinished: () -> Unit = {},
    val onEvFinished: () -> Unit = {},
    val onSensorFinished: () -> Unit = {},
    val onZoomStepTap: (Int) -> Unit = {},
    val onTheme: () -> Unit = {},
    val onFlash: () -> Unit = {},
    val onFilterSelect: (String) -> Unit = {},
    val onZoomFraction: (Float) -> Unit = {},
    val onZoomStep: (Int) -> Unit = {},          // -1 = W (ra), +1 = T (vào)
    val onPinch: (Float) -> Unit = {},
    val onTapFocus: (Float, Float) -> Unit = { _, _ -> },
    val onAlbum: () -> Unit = {},
    val onFilter: () -> Unit = {},
    val onLuna: () -> Unit = {},
    val onSetting: () -> Unit = {},
    val onShutter: () -> Unit = {},              // chạm = chụp 1 khung
    val onHoldStart: () -> Unit = {},            // giữ = chụp liên tục
    val onHoldEnd: () -> Unit = {},
)

// ---------------------------------------------------------------------
// 2. MÀU + TIỆN ÍCH BỐ CỤC
// ---------------------------------------------------------------------

private object C {
    val White = Color(0xFFF4F4F4)
    val Blue = Color(0xFF2A8CFF)
    val Orange = Color(0xFFF0A030)
    val Red = Color(0xFFE0303F)
    val Green = Color(0xFF5ED08A)
    val Yellow = Color(0xFFF2C230)
    val Line = Color(0xFF45474A)
}

private const val RW = 1846f
private const val RH = 852f
private const val VIEWFINDER_BEZEL_OUTER_RADIUS = 108f
private const val VIEWFINDER_BEZEL_THICKNESS = 11f
private const val VIEWFINDER_PREVIEW_RADIUS = VIEWFINDER_BEZEL_OUTER_RADIUS - VIEWFINDER_BEZEL_THICKNESS

private fun BoxWithConstraintsScope.r(x: Float, y: Float, w: Float, h: Float): Modifier =
    Modifier
        .absoluteOffset(maxWidth * (x / RW), maxHeight * (y / RH))
        .size(maxWidth * (w / RW), maxHeight * (h / RH))

@Composable
private fun fs(px: Float): TextUnit = (px * LocalConfiguration.current.screenWidthDp.toFloat() / RW).sp
@Composable
private fun d(px: Float): Dp = (LocalConfiguration.current.screenWidthDp.toFloat() * (px / RW)).dp

@Composable
private fun Tx(
    text: String,
    size: TextUnit,
    color: Color = C.White,
    bold: Boolean = true,
    align: TextAlign = TextAlign.Center,
    italic: Boolean = false,
    modifier: Modifier = Modifier,
    family: FontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.SansSerif,
    shadow: Shadow? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = family,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textAlign = align,
            shadow = shadow,
        ),
    )
}

@Composable
private fun TxFitSingleLine(
    text: String,
    size: TextUnit,
    minSize: TextUnit,
    color: Color = C.White,
    bold: Boolean = true,
    align: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier,
) {
    var fittedSize by remember(text, size, minSize) { mutableStateOf(size) }
    BasicText(
        text = text,
        modifier = modifier,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && fittedSize.value > minSize.value) {
                fittedSize = (fittedSize.value - 0.5f).coerceAtLeast(minSize.value).sp
            }
        },
        style = TextStyle(
            color = color,
            fontSize = fittedSize,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = FontFamily.SansSerif,
            textAlign = align,
        ),
    )
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
    ) { onClick() }

private fun batteryColor(l: BatteryLook): Color = when (l) {
    BatteryLook.NORMAL -> C.White
    BatteryLook.LOW, BatteryLook.CRITICAL, BatteryLook.EMPTY -> C.Red
    BatteryLook.CHARGING -> C.Green
    BatteryLook.SAVER -> C.Yellow
}

// ---------------------------------------------------------------------
// 3. NÚT KIM LOẠI (nhấn: tối đi + scale 0.96 + rung nhẹ; giữ: lặp)
// ---------------------------------------------------------------------

@Composable
private fun MetalButton(
    modifier: Modifier,
    corner: Dp,
    accent: Color? = null,
    onHold: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val click by rememberUpdatedState(onClick)
    val hold by rememberUpdatedState(onHold)
    val holdEnd by rememberUpdatedState(onHoldEnd)
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(80), label = "mb")
    val shape = RoundedCornerShape(corner)
    val fired = remember { booleanArrayOf(false) }
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(6.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(Color(0xFF1F2022), Color(0xFF101112))
                    else listOf(Color(0xFF343639), Color(0xFF18191B))
                )
            )
            .drawBehind {
                drawLine(
                    Color(0x24FFFFFF),
                    Offset(size.width * 0.12f, 1.5f),
                    Offset(size.width * 0.88f, 1.5f),
                    2.5f,
                )
            }
            .border(1.dp, accent ?: C.Line, shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        fired[0] = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val h = hold
                        val job = if (h != null) scope.launch {
                            delay(350)
                            while (true) { fired[0] = true; h(); delay(70) }
                        } else null
                        tryAwaitRelease()
                        job?.cancel()
                        if (h != null) holdEnd?.invoke()
                        pressed = false
                    },
                    onTap = { if (!fired[0]) click() },
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

// ---------------------------------------------------------------------
// 4. ICON VẼ TAY (không cần thư viện icon)
// ---------------------------------------------------------------------

@Composable
private fun IconMenu(m: Modifier, c: Color) = Canvas(m) {
    for (i in 0..2) {
        val y = size.height * (0.15f + 0.35f * i)
        drawLine(c, Offset(0f, y), Offset(size.width, y), size.height * 0.1f, StrokeCap.Round)
    }
}

@Composable
private fun IconFlash(m: Modifier, c: Color) = Canvas(m) {
    val p = Path().apply {
        moveTo(size.width * 0.56f, size.height * 0.03f)
        lineTo(size.width * 0.20f, size.height * 0.56f)
        lineTo(size.width * 0.47f, size.height * 0.56f)
        lineTo(size.width * 0.39f, size.height * 0.97f)
        lineTo(size.width * 0.83f, size.height * 0.40f)
        lineTo(size.width * 0.56f, size.height * 0.40f)
        close()
    }
    drawPath(p, c)
}

@Composable
private fun IconTorch(m: Modifier, c: Color) = Canvas(m) {
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val inner = size.minDimension * 0.16f
    val outerStart = size.minDimension * 0.29f
    val outerEnd = size.minDimension * 0.43f
    drawCircle(c, inner, center)
    for (i in 0..7) {
        val angle = i * Math.PI / 4.0
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(
            c,
            Offset(center.x + dx * outerStart, center.y + dy * outerStart),
            Offset(center.x + dx * outerEnd, center.y + dy * outerEnd),
            size.minDimension * 0.075f,
            StrokeCap.Round
        )
    }
}

@Composable
private fun IconLeaf(m: Modifier, c: Color) = Canvas(m) {
    val w = size.width; val h = size.height
    val p = Path().apply {
        moveTo(w * .12f, h * .88f)
        cubicTo(w * -0.05f, h * .3f, w * .5f, h * .05f, w * .92f, h * .1f)
        cubicTo(w * .95f, h * .55f, w * .6f, h * .95f, w * .12f, h * .88f)
        close()
    }
    drawPath(p, c, style = Stroke(width = w * .08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(c, Offset(w * .12f, h * .88f), Offset(w * .55f, h * .45f), w * .06f, StrokeCap.Round)
}

@Composable
private fun IconSunMoon(m: Modifier, lightMode: Boolean) = Canvas(m) {
    val c = if (lightMode) Color(0xFF252525) else C.White
    val ctr = center
    val r = size.minDimension * 0.23f
    if (!lightMode) {
        drawCircle(c, r, ctr, style = Stroke(size.minDimension * 0.06f))
        for (i in 0 until 8) rotate(i * 45f, ctr) {
            drawLine(c, Offset(ctr.x, ctr.y - r * 1.5f), Offset(ctr.x, ctr.y - r * 2.15f), size.minDimension * 0.055f, StrokeCap.Round)
        }
    } else {
        val moon = Path().apply {
            moveTo(ctr.x + r * 0.82f, ctr.y - r * 0.82f)
            cubicTo(ctr.x - r * 0.30f, ctr.y - r * 1.22f, ctr.x - r * 1.18f, ctr.y - r * 0.28f, ctr.x - r * 0.78f, ctr.y + r * 0.62f)
            cubicTo(ctr.x - r * 0.34f, ctr.y + r * 1.28f, ctr.x + r * 0.63f, ctr.y + r * 1.08f, ctr.x + r * 0.95f, ctr.y + r * 0.30f)
            cubicTo(ctr.x + r * 0.22f, ctr.y + r * 0.62f, ctr.x - r * 0.28f, ctr.y + r * 0.10f, ctr.x - r * 0.20f, ctr.y - r * 0.45f)
            cubicTo(ctr.x - r * 0.14f, ctr.y - r * 0.76f, ctr.x + r * 0.26f, ctr.y - r * 0.95f, ctr.x + r * 0.82f, ctr.y - r * 0.82f)
            close()
        }
        drawPath(moon, c)
    }
}

@Composable
private fun IconGear(m: Modifier, c: Color) = Canvas(m) {
    val ctr = center
    val rad = size.minDimension / 2f
    for (i in 0 until 8) {
        rotate(i * 45f, ctr) {
            drawLine(c, Offset(ctr.x, ctr.y - rad), Offset(ctr.x, ctr.y - rad * 0.7f), rad * 0.3f)
        }
    }
    drawCircle(c, rad * 0.62f, ctr, style = Stroke(rad * 0.26f))
}

@Composable
private fun IconAlbum(m: Modifier, c: Color) = Canvas(m) {
    val w = size.width; val h = size.height; val sw = w * .06f
    drawRoundRect(c, Offset(sw, sw), Size(w - 2 * sw, h - 2 * sw), CornerRadius(w * .12f), style = Stroke(sw))
    drawCircle(c, w * .08f, Offset(w * .35f, h * .35f))
    val p = Path().apply {
        moveTo(sw * 2.5f, h * .8f); lineTo(w * .4f, h * .55f); lineTo(w * .58f, h * .7f)
        lineTo(w * .72f, h * .5f); lineTo(w - sw * 2.5f, h * .8f)
    }
    drawPath(p, c, style = Stroke(sw, join = StrokeJoin.Round))
}

@Composable
private fun IconFilter(m: Modifier, selected: Boolean = false) = Canvas(m) {
    val w = size.width; val hh = size.height; val rd = w * .27f; val sw = w * .055f
    val top = if (selected) C.Yellow else C.White
    val left = if (selected) C.Yellow else C.White
    val right = if (selected) C.Yellow else C.White
    drawCircle(top, rd, Offset(w * .5f, hh * .30f), style = Stroke(sw))
    drawCircle(left, rd, Offset(w * .30f, hh * .64f), style = Stroke(sw))
    drawCircle(right, rd, Offset(w * .70f, hh * .64f), style = Stroke(sw))
}

@Composable
private fun IconLuna(m: Modifier, c: Color) = Canvas(m) {
    val w = size.width; val h = size.height; val sw = w * .06f
    drawRoundRect(c, Offset(sw, h * .12f), Size(w * .8f, h * .8f), CornerRadius(w * .1f), style = Stroke(sw))
    for (i in 0..2) {
        val y = h * (.38f + .17f * i)
        drawLine(c, Offset(w * .2f, y), Offset(w * .62f, y), sw, StrokeCap.Round)
    }
    val sx = w * .84f; val sy = h * .16f; val rs = w * .13f
    drawLine(c, Offset(sx, sy - rs), Offset(sx, sy + rs), sw * .8f, StrokeCap.Round)
    drawLine(c, Offset(sx - rs, sy), Offset(sx + rs, sy), sw * .8f, StrokeCap.Round)
}

@Composable
private fun IconThermo(m: Modifier, c: Color) = Canvas(m) {
    val w = size.width; val h = size.height
    drawRoundRect(c, Offset(w * .38f, 0f), Size(w * .24f, h * .68f), CornerRadius(w * .12f), style = Stroke(w * .08f))
    drawCircle(c, w * .24f, Offset(w * .5f, h * .8f), style = Stroke(w * .08f))
}

@Composable
private fun BatteryIcon(m: Modifier, pct: Int, look: BatteryLook) {
    val blink by rememberInfiniteTransition(label = "bat").animateFloat(
        1f, 0.15f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "batA",
    )
    val col = batteryColor(look)
    val a = if (look == BatteryLook.CRITICAL || look == BatteryLook.EMPTY) blink else 1f
    Canvas(m) {
        val w = size.width; val h = size.height; val bw = w * 0.92f; val sw = h * 0.09f
        val c = col.copy(alpha = a)
        drawRoundRect(c, Offset(sw / 2, sw / 2), Size(bw - sw, h - sw), CornerRadius(h * .14f), style = Stroke(sw))
        val fillW = (bw - sw * 3f) * (pct.coerceIn(0, 100) / 100f)
        drawRoundRect(c, Offset(sw * 1.5f, sw * 1.5f), Size(fillW, h - sw * 3f), CornerRadius(h * .08f))
        drawRoundRect(c, Offset(bw, h * .3f), Size(w - bw, h * .4f), CornerRadius(h * .1f))
        if (look == BatteryLook.EMPTY) {
            drawLine(C.Red.copy(alpha = a), Offset(0f, h), Offset(w, 0f), sw * 1.4f, StrokeCap.Round)
        }
    }
}

// ---------------------------------------------------------------------
// 5. THƯỚC KÉO (EV, Focus) + THANH ZOOM
// ---------------------------------------------------------------------

@Composable
private fun TickRuler(modifier: Modifier, fraction: Float, ticks: Int, onChange: (Float) -> Unit, onFinished: () -> Unit = {}) {
    var w by remember { mutableStateOf(1f) }
    val cb by rememberUpdatedState(onChange)
    fun map(x: Float) = (((x / w) - 0.06f) / 0.88f).coerceIn(0f, 1f)
    Box(
        modifier
            .onSizeChanged { w = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = onFinished, onDragCancel = onFinished) { ch, _ -> ch.consume(); cb(map(ch.position.x)) } }
            .pointerInput(Unit) { detectTapGestures { cb(map(it.x)); onFinished() } }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val hh = size.height; val rr = hh * 0.3f
            drawRoundRect(Color(0xAA000000), Offset(0f, hh * 0.10f), Size(size.width, hh * 0.82f), CornerRadius(rr))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF56595C), Color(0xFF202224), Color(0xFF111315))),
                cornerRadius = CornerRadius(rr),
            )
            drawLine(Color.White.copy(alpha = 0.22f), Offset(rr, hh * 0.18f), Offset(size.width - rr, hh * 0.18f), hh * 0.05f, StrokeCap.Round)
            drawRoundRect(Color(0xFF7A7C80), cornerRadius = CornerRadius(rr), style = Stroke(hh * 0.06f))
            for (i in 0..ticks) {
                val x = size.width * 0.06f + size.width * 0.88f * i / ticks
                val long = i % 2 == 0
                drawLine(
                    Color(0xFFDADADA),
                    Offset(x, hh * if (long) 0.22f else 0.34f),
                    Offset(x, hh * if (long) 0.78f else 0.66f),
                    hh * 0.06f,
                )
            }
            val ix = size.width * 0.06f + size.width * 0.88f * fraction.coerceIn(0f, 1f)
            drawLine(Color.Black.copy(alpha = 0.42f), Offset(ix + hh * 0.035f, hh * 0.12f), Offset(ix + hh * 0.035f, hh * 0.95f), hh * 0.16f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.96f), Offset(ix, hh * 0.06f), Offset(ix, hh * 0.94f), hh * 0.10f, StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = 0.72f), hh * 0.035f, Offset(ix - hh * 0.02f, hh * 0.27f))
        }
    }
}

@Composable
private fun ZoomBar(modifier: Modifier, fraction: Float, label: String, labelSize: TextUnit, onChange: (Float) -> Unit, onFinished: () -> Unit) {
    var w by remember { mutableStateOf(1f) }
    var hgt by remember { mutableStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onChange)
    Box(
        modifier
            .onSizeChanged { w = it.width.toFloat().coerceAtLeast(1f); hgt = it.height.toFloat() }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false; onFinished() },
                    onDragCancel = { dragging = false; onFinished() },
                ) { ch, _ -> ch.consume(); cb((ch.position.x / w).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) { detectTapGestures { cb((it.x / w).coerceIn(0f, 1f)); onFinished() } }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val hh = size.height; val rr = hh * 0.25f
            drawRoundRect(Color(0xFF050506), cornerRadius = CornerRadius(rr))
            drawRoundRect(Color(0xFFCFCFCF), cornerRadius = CornerRadius(rr), style = Stroke(hh * 0.1f))
            val kw = size.width * 0.035f
            val kx = (size.width - kw) * fraction.coerceIn(0f, 1f)
            drawRoundRect(Color.White, Offset(kx, hh * 0.18f), Size(kw, hh * 0.64f), CornerRadius(kw * 0.3f))
        }
        if (dragging) {
            Tx(
                label, labelSize,
                modifier = Modifier.offset { IntOffset((w * fraction - w * 0.04f).toInt(), (-hgt * 1.6f).toInt()) },
            )
        }
    }
}

@Composable
private fun CameraFilterRow(
    id: String,
    name: String,
    selected: Boolean,
    lightUi: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(d(56f)).padding(vertical = d(3f))
            .background(
                if (selected) Color(0xFF3A3429) else if (lightUi) Color(0xFFE2E2E2) else Color(0xFF36383A),
                RoundedCornerShape(d(7f))
            )
            .border(if (selected) d(2f) else d(1f), if (selected) C.Orange else Color(0xFF606265), RoundedCornerShape(d(7f)))
            .tap(onClick).padding(horizontal = d(8f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tx(
            name,
            fs(15f),
            if (lightUi) Color.Black else Color.White,
            align = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.CameraValueSlider(
    modifier: Modifier,
    label: String,
    valueText: String,
    fraction: Float,
    rightText: String,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
    onAuto: () -> Unit = {},
    themeMix: Float = 0f,
) {
    val current by rememberUpdatedState(onChange)
    var trackWidth by remember { mutableStateOf(1f) }
    var dragFraction by remember { mutableStateOf(fraction.coerceIn(0f, 1f)) }
    var isDragging by remember { mutableStateOf(false) }
    val valueColor = lerp(Color.White, Color(0xFF202326), themeMix)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(d(31f)), Alignment.CenterStart) { Tx(label, fs(19f), valueColor, align = TextAlign.Start) }
        Box(
            Modifier.weight(1f).height(d(30f))
                .onSizeChanged { trackWidth = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isDragging = true
                            dragFraction = (start.x / trackWidth).coerceIn(0f, 1f)
                            current(dragFraction)
                        },
                        onDragEnd = { isDragging = false; onFinished() },
                        onDragCancel = { isDragging = false; onFinished() }
                    ) { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / trackWidth).coerceIn(0f, 1f)
                        current(dragFraction)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        val selected = (it.x / trackWidth).coerceIn(0f, 1f)
                        dragFraction = selected
                        current(selected)
                        onFinished()
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cy = size.height * 0.5f
                drawLine(Color.Black.copy(alpha = 0.58f), Offset(0f, cy + size.height * 0.04f), Offset(size.width, cy + size.height * 0.04f), size.height * 0.28f, StrokeCap.Round)
                drawLine(Color(0xFF686D70), Offset(0f, cy), Offset(size.width, cy), size.height * 0.22f, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.34f), Offset(0f, cy - size.height * 0.07f), Offset(size.width, cy - size.height * 0.07f), size.height * 0.035f, StrokeCap.Round)
                val knob = Offset(size.width * (if (isDragging) dragFraction else fraction).coerceIn(0f, 1f), cy)
                drawCircle(Color.Black.copy(alpha = 0.55f), size.height * 0.49f, knob + Offset(0f, size.height * 0.07f))
                drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFBFC4C6), Color(0xFF666B6E)), knob, size.height * 0.47f), size.height * 0.43f, knob)
                drawCircle(Color.White.copy(alpha = 0.8f), size.height * 0.09f, knob + Offset(-size.height * 0.11f, -size.height * 0.12f))
            }
        }
        Box(Modifier.width(d(66f)), Alignment.CenterEnd) {
            TxFitSingleLine(
                if (valueText == "AUTO" || valueText == "ISO AUTO") "--" else valueText,
                fs(14f), fs(9f), valueColor, align = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(d(8f)))
        Box(
            Modifier.width(d(57f)).height(d(30f))
                .clip(RoundedCornerShape(d(9f)))
                .background(Brush.verticalGradient(listOf(lerp(Color(0xFF35434A), Color(0xFFE9EFF0), themeMix), lerp(Color(0xFF1E2B30), Color(0xFFCDD5D8), themeMix))))
                .border(d(1f), lerp(Color(0xFF55DCE8), Color(0xFF8E9A9F), themeMix), RoundedCornerShape(d(9f)))
                .clickable(onClick = onAuto),
            Alignment.Center
        ) { Tx(rightText, fs(14f), lerp(Color(0xFF7CF4F4), Color(0xFF233136), themeMix)) }
    }
}

// ---------------------------------------------------------------------
// 6. NÚT CHỤP (vòm kim loại): chạm = chụp, giữ = chụp liên tục
// ---------------------------------------------------------------------

@Composable
private fun Shutter(modifier: Modifier, busy: Boolean, actions: CameraUiActions) {
    var pressed by remember { mutableStateOf(false) }
    val a by rememberUpdatedState(actions)
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(80), label = "sh")
    val rot by rememberInfiniteTransition(label = "rot").animateFloat(
        0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "rotA",
    )
    Canvas(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true
                    val released = withTimeoutOrNull(350L) { tryAwaitRelease() }
                    when (released) {
                        true -> a.onShutter()
                        false -> Unit
                        null -> {
                            a.onHoldStart()
                            tryAwaitRelease()
                            a.onHoldEnd()
                        }
                    }
                    pressed = false
                })
            }
    ) {
        val c = center
        val rad = size.minDimension / 2f
        drawCircle(Color(0x66000000), rad, c + Offset(0f, rad * 0.05f))
        drawCircle(
            Brush.sweepGradient(
                listOf(
                    Color(0xFF8E9094), Color(0xFFF2F2F2), Color(0xFF55575A), Color(0xFFE8E8E8),
                    Color(0xFF6C6E71), Color(0xFFF2F2F2), Color(0xFF8E9094),
                ),
                c,
            ),
            rad * 0.98f, c,
        )
        drawCircle(Color(0xFF17181A), rad * 0.88f, c)
        drawCircle(Color(0xFF3A3B3E), rad * 0.80f, c, style = Stroke(rad * 0.035f))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF151617), Color(0xFF040405)), c, rad * 0.7f),
            rad * 0.70f, c,
        )
        if (busy) {
            drawArc(
                C.Orange, rot, 100f, false,
                Offset(c.x - rad * 0.93f, c.y - rad * 0.93f), Size(rad * 1.86f, rad * 1.86f),
                style = Stroke(rad * 0.06f, cap = StrokeCap.Round),
            )
        }
    }
}

// ---------------------------------------------------------------------
// 7. KHUNG NỀN (vẽ bằng Canvas)
// ---------------------------------------------------------------------

@Composable
private fun BoxWithConstraintsScope.Chrome(themeMix: Float) {
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val sx = size.width / RW
        val sy = size.height / RH
        val u = minOf(sx, sy)
        val bodyTop = lerp(Color(0xFF18191B), Color(0xFFF0F1F2), themeMix)
        val bodyMid = lerp(Color(0xFF111214), Color(0xFFD7DADD), themeMix)
        val bodyBottom = lerp(Color(0xFF08090A), Color(0xFFB7BDC1), themeMix)
        val bodyBrush = Brush.verticalGradient(listOf(bodyTop, bodyMid, bodyBottom), 24f * sy, 809f * sy)
        val canvasBrush = Brush.verticalGradient(
            listOf(lerp(Color(0xFF080809), Color(0xFFE7E9EA), themeMix), lerp(Color(0xFF171819), Color(0xFFC8CDD0), themeMix))
        )
        val bodyRect = androidx.compose.ui.geometry.Offset(92f * sx, 24f * sy)
        val bodySize = androidx.compose.ui.geometry.Size(1072f * sx, 785f * sy)
        val bodyRadius = 72f * u
        val bezelRect = androidx.compose.ui.geometry.Offset(118f * sx, 49f * sy)
        val bezelSize = androidx.compose.ui.geometry.Size(922f * sx, 702f * sy)
        val bezelRadius = VIEWFINDER_BEZEL_OUTER_RADIUS * u
        onDrawBehind {
            drawRect(canvasBrush)
            // Layered low-cost shadow (no blur / RenderEffect on the preview).
            drawRoundRect(Color.Black.copy(alpha = 0.38f * (1f - themeMix * 0.35f)), bodyRect + Offset(0f, 5f * u), bodySize, CornerRadius(bodyRadius + 3f * u))
            drawRoundRect(Color.Black.copy(alpha = 0.16f), bodyRect + Offset(0f, 2f * u), bodySize, CornerRadius(bodyRadius + 2f * u))
            drawRoundRect(bodyBrush, bodyRect, bodySize, CornerRadius(bodyRadius))
            // Thin top/left highlight and lower/right bevel.
            drawRoundRect(Color.White.copy(alpha = 0.25f * (1f - themeMix * 0.25f)), bodyRect, bodySize, CornerRadius(bodyRadius), style = Stroke(1.1f * u))
            drawLine(Color.White.copy(alpha = 0.30f), Offset(bodyRect.x + 22f * u, bodyRect.y + 1.2f * u), Offset(bodyRect.x + bodySize.width - 70f * u, bodyRect.y + 1.2f * u), 1.1f * u)
            drawLine(Color.White.copy(alpha = 0.18f), Offset(bodyRect.x + 1.2f * u, bodyRect.y + 70f * u), Offset(bodyRect.x + 1.2f * u, bodyRect.y + bodySize.height - 75f * u), 1.1f * u)
            drawLine(Color.Black.copy(alpha = 0.42f), Offset(bodyRect.x + 70f * u, bodyRect.y + bodySize.height - 1.2f * u), Offset(bodyRect.x + bodySize.width - 70f * u, bodyRect.y + bodySize.height - 1.2f * u), 1.2f * u)
            drawLine(Color.Black.copy(alpha = 0.35f), Offset(bodyRect.x + bodySize.width - 1.2f * u, bodyRect.y + 70f * u), Offset(bodyRect.x + bodySize.width - 1.2f * u, bodyRect.y + bodySize.height - 70f * u), 1.2f * u)
            // Bezel ring with an inner dark bevel and upper-left glint.
            drawRoundRect(Color.Black.copy(alpha = 0.28f), bezelRect + Offset(0f, 2.2f * u), bezelSize, CornerRadius(bezelRadius), style = Stroke(6f * u))
            drawRoundRect(lerp(Color(0xFF747B80), Color(0xFF8D969B), themeMix), bezelRect, bezelSize, CornerRadius(bezelRadius), style = Stroke(5f * u))
            drawRoundRect(Color.White.copy(alpha = 0.22f), bezelRect + Offset(1.2f * u, 0.4f * u), bezelSize, CornerRadius(bezelRadius), style = Stroke(1.25f * u))
            drawRoundRect(Color.Black.copy(alpha = 0.32f), bezelRect - Offset(1.2f * u, 1.2f * u), bezelSize, CornerRadius(bezelRadius), style = Stroke(1.1f * u))
            // Inner preview edge / small inset reflection line.
            drawRoundRect(Color.Black.copy(alpha = 0.34f), Offset(129f * sx, 60f * sy), androidx.compose.ui.geometry.Size(900f * sx, 680f * sy), CornerRadius(VIEWFINDER_PREVIEW_RADIUS * u), style = Stroke(2.3f * u))
            drawRoundRect(Color.White.copy(alpha = 0.10f), Offset(130f * sx, 61f * sy), androidx.compose.ui.geometry.Size(898f * sx, 678f * sy), CornerRadius(VIEWFINDER_PREVIEW_RADIUS * u), style = Stroke(1f * u))
            val ly = 770f * sy
            val footerLine = Color.White.copy(alpha = if (themeMix > 0.5f) 0.36f else 0.54f)
            drawLine(footerLine, Offset(130f * sx, ly), Offset(490f * sx, ly), 2f * u)
            drawLine(footerLine, Offset(760f * sx, ly), Offset(1138f * sx, ly), 2f * u)
        }
    })
}

/**
 * Vân da dự phòng: sinh MỘT LẦN (256x256, lát liền mạch, seed cố định) khi chưa có bg_leather.png.
 * Chạy ở luồng nền, kết quả được cache; không vẽ lại / không sinh lại mỗi frame.
 */
private fun buildLeatherTile(n: Int = 256): ImageBitmap {
    val cells = 14
    val cs = n.toFloat() / cells
    val rnd = java.util.Random(20261129L)
    val fx = FloatArray(cells * cells) { rnd.nextFloat() }
    val fy = FloatArray(cells * cells) { rnd.nextFloat() }
    val px = IntArray(n * n)
    for (y in 0 until n) {
        for (x in 0 until n) {
            val gx = (x / cs).toInt()
            val gy = (y / cs).toInt()
            var d1 = Float.MAX_VALUE
            var d2 = Float.MAX_VALUE
            for (oy in -1..1) {
                for (ox in -1..1) {
                    val cx = ((gx + ox) % cells + cells) % cells
                    val cy = ((gy + oy) % cells + cells) % cells
                    val i = cy * cells + cx
                    val dx = (gx + ox + fx[i]) * cs - x
                    val dy = (gy + oy + fy[i]) * cs - y
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (dist < d1) { d2 = d1; d1 = dist } else if (dist < d2) { d2 = dist }
                }
            }
            val edge = ((d2 - d1) / cs).coerceIn(0f, 1f)
            val groove = 1f - kotlin.math.min(1f, edge / 0.22f)          // 1 tại rãnh giữa các hạt
            val dome = 1f - (d1 / (cs * 0.75f)).coerceIn(0f, 1f)          // 1 tại tâm hạt
            val h = (x * 73856093) xor (y * 19349663)
            val pore = if ((h and 31) == 0) 9 else 0                       // lỗ chân da li ti
            val g = (0x25 + (dome * 15f).toInt() - (groove * 30f).toInt() - pore).coerceIn(0, 255)
            px[y * n + x] = (0xFF shl 24) or (g shl 16) or (g shl 8) or (g + 1).coerceAtMost(255)
        }
    }
    return android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun BoxWithConstraintsScope.Leather(leather: Painter?, themeMix: Float) {
    val shape = RoundedCornerShape(d(60f))
    val fallbackTile by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) { buildLeatherTile() }
    }
    Box(
        r(1218f, 94f, 570f, 652f)
            .clip(shape)
            .drawWithCache {
                val vignette = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f * (1f - themeMix))),
                    center = Offset(size.width * 0.50f, size.height * 0.46f),
                    radius = size.maxDimension * 0.78f,
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(vignette)
                    drawLine(Color.White.copy(alpha = 0.11f), Offset(18f, 1f), Offset(size.width - 18f, 1f), 1.1f)
                    drawLine(Color.Black.copy(alpha = 0.22f), Offset(18f, size.height - 1f), Offset(size.width - 18f, size.height - 1f), 1.2f)
                }
            }
            .border(1.dp, Color(0x33FFFFFF), shape)
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        lerp(Color(0xFF1D1D1E), Color(0xFFE8EAEB), themeMix),
                        lerp(Color(0xFF151617), Color(0xFFD1D5D7), themeMix),
                        lerp(Color(0xFF0D0D0E), Color(0xFFB9BEC1), themeMix),
                    )
                )
            )
        )
        if (leather != null && themeMix < 0.98f) {
            Image(leather, null, Modifier.fillMaxSize().graphicsLayer { alpha = 1f - themeMix }, contentScale = ContentScale.Crop)
        }
        if (themeMix < 0.98f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.34f * (1f - themeMix))))
        }
        // Chưa có bg_leather.png -> dùng vân da sinh sẵn (đặt SAU lớp tối để vân vẫn rõ).
        val tile = fallbackTile
        if (leather == null && tile != null && themeMix < 0.98f) {
            Spacer(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = 1f - themeMix }
                    .drawWithCache {
                        val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
                        onDrawBehind { drawRect(brush) }
                    }
            )
        }
    }
}

// ---------------------------------------------------------------------
// 8. THANH TRÊN
// ---------------------------------------------------------------------

@Composable
private fun BoxWithConstraintsScope.TopBar(s: CameraUiState, a: CameraUiActions) {
    IconMenu(r(45f, 20f, 40f, 36f).tap { a.onMenu() }, C.White)
    Box(r(129f, 18f, 1.5f, 40f).background(Color(0x88FFFFFF)))
    IconSunMoon(r(182f, 18f, 38f, 40f).tap { a.onTheme() }, s.lightUi)

    MetalButton(r(1317f, 6f, 80f, 80f), d(40f), if (s.aeLocked) C.Orange else null, onClick = a.onAeL) {
        Tx("AE-L", fs(27f), if (s.aeLocked) C.Orange else C.White)
    }
    Box(r(1437f, 6f, 220f, 34f), contentAlignment = Alignment.CenterStart) {
        Tx("Focus : ${s.focusText}", fs(24f), align = TextAlign.Start)
    }
    TickRuler(r(1437f, 42f, 216f, 30f), s.focus01, 14, a.onFocusChange, a.onFocusFinished)
    MetalButton(r(1695f, 8f, 76f, 76f), d(38f), if (s.afLocked) C.Orange else null, onClick = { a.onAfL(0.5f, 0.5f) }) {
        Tx("AF-L", fs(27f), if (s.afLocked) C.Orange else C.White)
    }
}

// ---------------------------------------------------------------------
// 9. THANG EV BÊN TRÁI + HUD
// ---------------------------------------------------------------------

@Composable
private fun BoxWithConstraintsScope.ExposureScale(ev: Float) {
    val c0 = 410f
    val step = 50f
    Canvas(Modifier.fillMaxSize()) {
        val sx = size.width / RW; val sy = size.height / RH
        for (i in -3..3) {
            val y = (c0 - i * step) * sy
            drawLine(Color.White, Offset(40f * sx, y), Offset(56f * sx, y), 2.5f * sx)
            if (i < 3) for (k in 1..3) {
                val ym = (c0 - (i + k / 4f) * step) * sy
                drawLine(Color(0xAAFFFFFF), Offset(40f * sx, ym), Offset(48f * sx, ym), 1.5f * sx)
            }
        }
        val ye = (c0 - ev.coerceIn(-3f, 3f) * step) * sy
        val p = Path().apply {
            moveTo(22f * sx, ye - 9f * sy); lineTo(38f * sx, ye); lineTo(22f * sx, ye + 9f * sy); close()
        }
        drawPath(p, Color.White)
    }
    val labels = listOf("+3", "+2", "+1", "0", "-1", "-2", "-3")
    for ((idx, t) in labels.withIndex()) {
        Box(r(62f, c0 - (3 - idx) * step - 15f, 60f, 30f), contentAlignment = Alignment.CenterStart) {
            Tx(t, fs(24f), align = TextAlign.Start)
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.Hud(s: CameraUiState, themeMix: Float) {
    val dateTime = java.text.SimpleDateFormat("dd/MM/yyyy | HH:mm:ss", Locale.getDefault()).format(java.util.Date())
    val textColor = lerp(Color.White, Color(0xFF202326), themeMix)
    val hudShadow = Shadow(Color.Black.copy(alpha = 0.48f * (1f - themeMix * 0.68f)), Offset(0f, 1.2f), 1.8f)
    Row(
        r(184f, 608f, 500f, 32f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(8f))
    ) {
        BatteryIcon(Modifier.width(d(56f)).height(d(25f)), s.batteryPct, s.batteryLook)
        if (s.nightShotEnabled) {
            FujiIconGlyph("moon", Modifier.size(d(19f)), Color(0xFF9DECF4))
            Tx(s.nightShotDurationSeconds.toString() + "s", fs(14f), Color(0xFF9DECF4), family = FontFamily.SansSerif, shadow = hudShadow)
        }
        Box(
            Modifier.width(d(30f)).height(d(27f))
                .clip(RoundedCornerShape(d(4f)))
                .background(Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x883E464B))))
                .border(d(1f), Color.White.copy(alpha = 0.72f), RoundedCornerShape(d(4f))),
            Alignment.Center
        ) { Tx("AF-L", fs(15f), textColor, family = FontFamily.SansSerif, shadow = hudShadow) }
        Box(Modifier.width(d(1f)).height(d(22f)).background(textColor.copy(alpha = 0.55f)))
        Box(
            Modifier.width(d(78f)).height(d(27f))
                .clip(RoundedCornerShape(d(4f)))
                .background(Brush.verticalGradient(listOf(Color(0xAAFFFFFF), Color(0x553E464B))))
                .border(d(1f), Color.White.copy(alpha = 0.40f), RoundedCornerShape(d(4f))),
            Alignment.Center
        ) { Tx("1080P/30FPS", fs(12f), textColor, family = FontFamily.SansSerif, shadow = hudShadow) }
        Box(Modifier.width(d(210f)).height(d(27f)), Alignment.CenterStart) {
            Tx("EV : " + String.format(Locale.US, "%.1f", s.ev) + when {
                s.countdown > 0 -> "  ·  " + s.countdown + "s"
                s.timerSeconds > 0 -> "  ·  TMR " + s.timerSeconds + "s"
                else -> ""
            }, fs(21f), textColor, align = TextAlign.Start, family = FontFamily.SansSerif, shadow = hudShadow)
        }
    }
    if (s.batteryLow && s.batteryBlinkOn) {
        Box(r(184f, 580f, 155f, 23f), Alignment.CenterStart) {
            Tx("BATTERY LOW", fs(13f), C.Red, align = TextAlign.Start, family = FontFamily.SansSerif, shadow = hudShadow)
        }
    }
    Row(
        r(184f, 650f, 790f, 32f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(20f))
    ) {
        Tx(s.ss, fs(26f), textColor, family = FontFamily.SansSerif, shadow = hudShadow)
        Tx(s.iso, fs(26f), textColor, family = FontFamily.SansSerif, shadow = hudShadow)
        Tx(s.kelvin, fs(26f), textColor, family = FontFamily.SansSerif, shadow = hudShadow)
        Box(Modifier.width(d(1.5f)).height(d(25f)).background(textColor.copy(alpha = 0.72f)))
        Tx(dateTime, fs(24f), textColor, family = FontFamily.SansSerif, shadow = hudShadow)
    }
}

// ---------------------------------------------------------------------
// 10. MÀN CHỤP HOÀN CHỈNH
// ---------------------------------------------------------------------

private fun DrawScope.drawReticle(c: Offset, u: Float, color: Color) {
    val hw = 51f * u; val hh = 43f * u; val len = 26f * u; val sw = 4f * u
    fun corner(sx: Float, sy: Float) {
        val p = Offset(c.x + sx * hw, c.y + sy * hh)
        drawLine(color, p, Offset(p.x - sx * len, p.y), sw, StrokeCap.Round)
        drawLine(color, p, Offset(p.x, p.y - sy * len), sw, StrokeCap.Round)
    }
    corner(-1f, -1f); corner(1f, -1f); corner(-1f, 1f); corner(1f, 1f)
    val thin = 2f * u
    val cl = color.copy(alpha = 0.7f)
    drawLine(cl, Offset(c.x - 120f * u, c.y), Offset(c.x - 76f * u, c.y), thin)
    drawLine(cl, Offset(c.x + 76f * u, c.y), Offset(c.x + 120f * u, c.y), thin)
    drawLine(cl, Offset(c.x, c.y - 110f * u), Offset(c.x, c.y - 66f * u), thin)
    drawLine(cl, Offset(c.x, c.y + 66f * u), Offset(c.x, c.y + 114f * u), thin)
}

@Composable
fun CameraUi(
    state: CameraUiState,
    actions: CameraUiActions = CameraUiActions(),
    modifier: Modifier = Modifier,
    leather: Painter? = null,        // res/drawable-nodpi/bg_leather.png nếu có
    logo: Painter? = null,           // logo FUJIFILM (tuỳ chọn)
    albumThumb: ImageBitmap? = null, // ảnh vừa chụp
    preview: @Composable BoxScope.() -> Unit = {}, // nhét PreviewView của camera vào đây (Bước 3)
) {
    val a by rememberUpdatedState(actions)
    val themeMix by animateFloatAsState(if (state.lightUi) 1f else 0f, tween(280), label = "cameraTheme")
    val rootColor = lerp(Color(0xFF080809), Color(0xFFE6E8E9), themeMix)
    val hidePreviewHud = state.hideOsd || state.fullscreenPreview
    BoxWithConstraints(modifier.fillMaxSize().background(rootColor)) {
        Chrome(themeMix)
        
        MetalButton(
            r(18f, 48f, 52f, 52f),
            d(26f),
            when {
                state.torchEnabled -> C.Yellow
                state.flashPulseEnabled -> Color(0xFF48C7F0)
                else -> null
            },
            onClick = actions.onFlash
        ) {
            if (state.torchEnabled) {
                IconTorch(Modifier.size(d(30f)), C.Yellow)
            } else {
                IconFlash(
                    Modifier.size(d(30f)),
                    if (state.flashPulseEnabled) Color(0xFF48C7F0)
                    else if (state.lightUi) Color.Black else Color.White
                )
            }
        }

        MetalButton(r(18f, 110f, 52f, 52f), d(26f), if (state.timerSeconds > 0) C.Blue else null, onClick = actions.onTimerMenu) {
            Tx(if (state.timerSeconds > 0) state.timerSeconds.toString() + "s" else "TMR", fs(20f))
        }
        if (state.timerMenuVisible) {
            Row(
                Modifier.absoluteOffset(maxWidth * (78f / RW), maxHeight * (110f / RH))
                    .size(maxWidth * (300f / RW), maxHeight * (52f / RH))
                    .clip(RoundedCornerShape(d(12f)))
                    .background(Color(0xE91C252B))
                    .border(d(1.5f), Color(0xFF42D9EA), RoundedCornerShape(d(12f)))
                    .padding(d(4f)),
                horizontalArrangement = Arrangement.spacedBy(d(5f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(3, 5, 10, 0).forEach { seconds ->
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .clip(RoundedCornerShape(d(8f)))
                            .background(if (state.timerSeconds == seconds) Color(0xFF17616C) else Color(0xFF30383D))
                            .clickable { actions.onTimerSelect(seconds) },
                        contentAlignment = Alignment.Center
                    ) {
                        Tx(if (seconds == 0) "OFF" else seconds.toString() + "s", fs(18f), C.White)
                    }
                }
            }
        }
        MetalButton(
            r(18f, 234f, 52f, 52f),
            d(26f),
            if (state.nightShotEnabled) Color(0xFF315D72) else null,
            onClick = actions.onCycleNightShot
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                FujiIconGlyph("moon", Modifier.size(d(22f)), if (state.nightShotEnabled) Color(0xFF9DECF4) else C.White)
                Tx(if (state.nightShotEnabled) state.nightShotDurationSeconds.toString() + "s" else "NIGHT", fs(10f), C.White)
            }
        }
        MetalButton(r(18f, 172f, 52f, 52f), d(26f), onClick = actions.onFullscreenPreview) {
            Canvas(Modifier.size(d(30f))) {
                val w = size.width
                val a = w * 0.16f
                val b = w * 0.42f
                val c = w * 0.58f
                val far = w * 0.84f
                val stroke = w * 0.075f
                drawLine(C.White, Offset(a, b), Offset(a, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, a), Offset(b, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, a), Offset(far, a), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, a), Offset(far, b), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, c), Offset(a, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(a, far), Offset(b, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(c, far), Offset(far, far), stroke, StrokeCap.Round)
                drawLine(C.White, Offset(far, c), Offset(far, far), stroke, StrokeCap.Round)
            }
        }
        // MÀN HÌNH PREVIEW
        val previewDesignUnit = minOf(maxWidth / RW, maxHeight / RH)
        val previewShape = RoundedCornerShape(previewDesignUnit * VIEWFINDER_PREVIEW_RADIUS)
        Box(
            r(129f, 60f, 900f, 680f)
                .shadow(d(5f), previewShape)
                .clip(previewShape)
                .background(Color.Black)
        ) {
            preview()
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { point ->
                                a.onTapFocus(
                                    (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            },
                            onLongPress = { point ->
                                a.onAfL(
                                    (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            }
                        )
                    }
            )
            // Static, low-alpha glass glint; drawn above the preview without intercepting touch.
            Spacer(Modifier.fillMaxSize().drawWithCache {
                val reflection = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.055f), Color.White.copy(alpha = 0.018f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(size.width * 0.68f, size.height * 0.50f),
                )
                val reflectionRadius = minOf(size.width / RW, size.height / RH) * 92f
                val previewRadius = minOf(size.width / RW, size.height / RH) * VIEWFINDER_PREVIEW_RADIUS
                val u = minOf(size.width / RW, size.height / RH)
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(Color.Black.copy(alpha = 0.36f), Offset.Zero, size, CornerRadius(previewRadius), style = Stroke(2.6f * u))
                    drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(1f * u, 1f * u), Size(size.width - 2f * u, size.height - 2f * u), CornerRadius(previewRadius), style = Stroke(1.1f * u))
                    drawRoundRect(reflection, Offset.Zero, Size(size.width * 0.58f, size.height * 0.34f), CornerRadius(reflectionRadius))
                }
            })
        }

        if (state.zoomBarVisible && !hidePreviewHud) {
            ZoomBar(
                r(402f, 115f, 385f, 25f),
                state.zoom01,
                state.zoomText,
                fs(24f),
                actions.onZoomFraction,
                actions.onZoomFinished
            )
        }
        // AF reticle and horizon level
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / RW; val sy = size.height / RH
            val u = minOf(sx, sy)
            if (!hidePreviewHud) {
                val col = when (state.afState) {
                    AfState.LOCKED -> C.Green
                    AfState.FAILED -> C.Red
                    else -> Color.White
                }
                val cx = (129f + state.afX * 900f) * sx
                val cy = (60f + state.afY * 680f) * sy
                drawReticle(Offset(cx, cy), u, col)
            }
            if (!hidePreviewHud && state.levelVisible) {
                val centerX = (129f + 900f * 0.5f) * sx
                val centerY = (60f + 680f * 0.5f) * sy
                rotate(state.horizonRollDegrees, Offset(centerX, centerY)) {
                    val levelColor = if (kotlin.math.abs(state.horizonRollDegrees) <= 0.5f) C.Green else C.Yellow
                    drawLine(levelColor.copy(alpha = 0.85f), Offset(150f * sx, centerY), Offset(1008f * sx, centerY), 2.2f * u, StrokeCap.Round)
                    drawCircle(levelColor, 4f * u, Offset(centerX, centerY))
                }
            }
        }

        

        if (!hidePreviewHud) {
            Hud(state, themeMix)
        }

        // CỘT GIỮA
        MetalButton(r(1080f, 94f, 88f, 88f), d(22f), onClick = actions.onAlbum) {
            if (albumThumb != null) {
                Image(
                    albumThumb, null,
                    Modifier.fillMaxSize().padding(d(8f)).clip(RoundedCornerShape(d(14f))),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    IconAlbum(Modifier.size(d(58f)), C.White)
                }
            }
        }
        MetalButton(
            r(1080f, 250f, 88f, 88f), d(22f),
            if (state.filterOn) C.Orange else null, onClick = actions.onFilter,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                IconFilter(Modifier.size(d(64f)), state.filterOn)
            }
        }
        MetalButton(r(1080f, 406f, 88f, 88f), d(22f), onClick = actions.onSetting) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                IconMenu(Modifier.size(d(58f)), C.White)
            }
        }
        MetalButton(r(1080f, 562f, 88f, 88f), d(22f), onClick = actions.onTheme) {
            IconSunMoon(Modifier.size(d(52f)), state.lightUi)
        }

        // VÙNG DA BÊN PHẢI — tỉ lệ/khoảng cách được cố định theo canvas 1846×852 của hình gốc.
        Leather(leather, themeMix)
        CameraValueSlider(
            r(1230f, 145f, 276f, 52f), "SS", state.ss, state.shutter01, "AUTO", actions.onShutterFraction, actions.onSensorFinished,
            onAuto = actions.onShutterAuto, themeMix = themeMix
        )
        CameraValueSlider(
            r(1230f, 205f, 276f, 52f), "ISO", state.iso, state.iso01, "AUTO", actions.onIsoFraction, actions.onSensorFinished,
            onAuto = actions.onIsoAuto, themeMix = themeMix
        )
        CameraValueSlider(
            r(1230f, 265f, 276f, 52f), "K", state.kelvin, state.kelvin01, "AUTO", actions.onKelvinFraction, actions.onSensorFinished,
            onAuto = actions.onKelvinAuto, themeMix = themeMix
        )
        Box(r(1525f, 123f, 245f, 250f)
            .background(if (state.lightUi) Color(0xFFF6F6F6) else Color(0xFF262729), RoundedCornerShape(d(24f)))
            .border(d(3f), if (state.lightUi) Color(0xFF4A4A4A) else Color.Black, RoundedCornerShape(d(24f)))) {
            if (!state.filterExpanded) {
                Column(Modifier.fillMaxSize().padding(d(16f)), verticalArrangement = Arrangement.spacedBy(d(6f))) {
                    Tx(state.lunaSummary, fs(21f), if (state.lightUi) Color.Black else C.White, align = TextAlign.Start)
                    state.cameraSummary.take(5).forEach { line ->
                        Tx(line, fs(18f), if (state.lightUi) Color(0xFF262626) else C.White, align = TextAlign.Start)
                    }
                }
            }
            AnimatedVisibility(
                visible = state.filterExpanded,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140))
            ) {
                Column(Modifier.fillMaxSize().padding(d(10f)).verticalScroll(rememberScrollState())) {
                    Row(Modifier.fillMaxWidth().padding(bottom = d(8f)), verticalAlignment = Alignment.CenterVertically) {
                        Tx("FUJIFILM", fs(19f), if (state.lightUi) Color.Black else Color.White, align = TextAlign.Start)
                        Spacer(Modifier.weight(1f))
                        Tx("${state.filterCount}/${state.filterCount}", fs(16f), C.White)
                    }
                    state.filterRows.forEach { row ->
                        CameraFilterRow(row.first, row.second, state.activeFilterId == row.first, state.lightUi) { a.onFilterSelect(row.first) }
                    }
                }
            }
        }
        // EV ruler under the SS/ISO/K controls.
        val evText = if (state.ev == 0f) "0" else String.format(Locale.US, "%+.1f", state.ev)
        val rightTextColor = lerp(Color.White, Color(0xFF202326), themeMix)
        Box(r(1230f, 326f, 45f, 38f), Alignment.CenterStart) { Tx("EV", fs(22f), rightTextColor, align = TextAlign.Start) }
        TickRuler(
            r(1277f, 327f, 200f, 36f),
            (state.ev - state.evMin) / (state.evMax - state.evMin), 14,
            onChange = { f ->
                val v = state.evMin + f * (state.evMax - state.evMin)
                actions.onEvChange((Math.round(v * 10f) / 10f).coerceIn(state.evMin, state.evMax))
            },
            onFinished = actions.onEvFinished
        )
        Box(r(1485f, 326f, 62f, 38f), Alignment.CenterStart) { Tx(evText, fs(22f), rightTextColor, align = TextAlign.Start) }

        MetalButton(r(1218f, 405f, 150f, 42f), d(10f), if (state.lunaLabel != null) C.Orange else null, onClick = actions.onLuna) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = d(7f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                IconLuna(Modifier.size(d(23f)), if (state.lightUi) Color(0xFF202326) else C.White)
                Spacer(Modifier.width(d(6f)))
                TxFitSingleLine(
                    if (state.lunaLabel == null) "ORIGINAL" else "LUNADREAM ${state.lunaLabel}",
                    fs(19f), fs(8f), if (state.lightUi) Color(0xFF202326) else C.White,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Box(r(1382f, 405f, 225f, 42f).background(Color(0xFF303234), RoundedCornerShape(d(10f))).border(d(2f), Color(0xFF65676A), RoundedCornerShape(d(10f))))
        Box(r(1390f, 405f, 210f, 20f), Alignment.CenterStart) {
            Tx("Focus : ${state.focusText}", fs(17f), rightTextColor, align = TextAlign.Start)
        }
        TickRuler(r(1390f, 425f, 210f, 18f), state.focus01, 16, actions.onFocusChange, actions.onFocusFinished)

        MetalButton(
            r(1630f, 417f, 150f, 155f), d(22f),
            onHold = { actions.onZoomStep(1) }, onHoldEnd = actions.onZoomFinished,
            onClick = { actions.onZoomStepTap(1) },
        ) { Tx("T", fs(66f), rightTextColor) }
        MetalButton(
            r(1630f, 581f, 150f, 154f), d(22f),
            onHold = { actions.onZoomStep(-1) }, onHoldEnd = actions.onZoomFinished,
            onClick = { actions.onZoomStepTap(-1) },
        ) { Tx("W", fs(66f), rightTextColor) }

        Shutter(r(1290f, 502f, 244f, 244f), state.busy, actions)

        // LOGO CHÂN TRANG
        if (logo != null) {
            Image(logo, null, r(508f, 754f, 235f, 43f), contentScale = ContentScale.Fit)
        } else {
            Box(r(508f, 754f, 235f, 43f), Alignment.Center) { Tx("FUJIFILM", fs(44f), italic = true) }
        }
    }
}

// ---------------------------------------------------------------------
// 11. BẢN THỬ: gọi CameraUiDemo() để xem giao diện chạy được chưa
// ---------------------------------------------------------------------

@Composable
fun CameraUiDemo() {
    var s by remember { mutableStateOf(CameraUiState()) }
    CameraUi(
        state = s,
        actions = CameraUiActions(
            onAeL = { s = s.copy(aeLocked = !s.aeLocked) },
            onAfL = { _, _ -> s = s.copy(afLocked = !s.afLocked) },
            onFocusChange = { s = s.copy(focus01 = it, focusText = String.format(Locale.US, "%.1f", it * 10f)) },
            onEvChange = { s = s.copy(ev = it) },
            onZoomFraction = { s = s.copy(zoom01 = it, zoomText = String.format(Locale.US, "%.1fx", 1f + it * 9f)) },
            onZoomStep = { d ->
                val z = (s.zoom01 + d * 0.03f).coerceIn(0f, 1f)
                s = s.copy(zoom01 = z, zoomText = String.format(Locale.US, "%.1fx", 1f + z * 9f))
            },
            onTapFocus = { x, y -> s = s.copy(afX = x, afY = y, afState = AfState.LOCKED) },
            onFilter = { s = s.copy(filterOn = !s.filterOn) },
            onLuna = { s = s.copy(lunaLabel = if (s.lunaLabel == null) "3.0" else null) },
            onLeaf = { s = s.copy(leafOn = !s.leafOn) },
            onShutter = { s = s.copy(busy = true) },
            onHoldEnd = { s = s.copy(busy = false) },
            onMenu = { s = s.copy(hideOsd = !s.hideOsd) },
        ),
    )
}
