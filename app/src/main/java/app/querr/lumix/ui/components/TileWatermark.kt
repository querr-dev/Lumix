package app.querr.lumix.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.querr.lumix.ui.theme.LumixTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Pure abstract, puffy, solid-fill Material 3 Expressive shapes (1:1 parity with macOS Desktop).
 * Zero strokes, zero wireframes, zero literal iconography.
 */
enum class TileWatermarkKind {
    NONE,
    COOKIE_4,
    COOKIE_6,
    COOKIE_7,
    COOKIE_9,
    COOKIE_12,
    CLOVER_4,
    CLOVER_8,
    FLOWER,
    SUNNY,
    SOFT_BURST,
    SOFT_STAR_5,
    PUFFY_DIAMOND,
    PENTAGON,
    GEM,
    ARCH,
    SQUIRCLE_TILTED,
    BUN,
    PUFFY,
}

@Composable
fun rememberAndroidAnimationsActive(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val systemScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    var resumed by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            resumed = event == Lifecycle.Event.ON_RESUME ||
                (event != Lifecycle.Event.ON_PAUSE && event != Lifecycle.Event.ON_STOP && resumed)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return resumed && systemScale > 0f
}

/**
 * Crisp 1px iOS-style directional bevel rim (NO blur / NO glassmorphism).
 */
@Composable
fun rememberTactileBevelBrush(
    baseBorder: Color,
    isFocused: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    isAccentSurface: Boolean = false,
): Brush {
    if (!LumixTheme.appleTactileUi) {
        return SolidColor(if (isFocused) accent else baseBorder)
    }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val topHighlight = when {
        isAccentSurface && isDark -> Color.White.copy(alpha = if (isFocused) 0.36f else 0.24f)
        isAccentSurface -> Color.White.copy(alpha = if (isFocused) 0.90f else 0.72f)
        isDark -> Color.White.copy(alpha = if (isFocused) 0.26f else 0.14f)
        else -> Color.White.copy(alpha = if (isFocused) 0.92f else 0.76f)
    }
    val bottomEdge = if (isFocused) accent else baseBorder
    return Brush.verticalGradient(listOf(topHighlight, bottomEdge))
}

/**
 * Directional solid surface gradient (4–8% brighter top-left, deeper bottom-right).
 */
@Composable
fun rememberTactileSurfaceBrush(
    containerColor: Color,
    isFocused: Boolean = false,
    isPressed: Boolean = false,
    enabled: Boolean = true,
): Brush {
    if (!LumixTheme.appleTactileUi) {
        val flat = when {
            !enabled -> containerColor.copy(alpha = 0.55f)
            isFocused -> lerp(containerColor, MaterialTheme.colorScheme.onSurface, 0.06f)
            else -> containerColor
        }
        return SolidColor(flat)
    }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val base = when {
        !enabled -> containerColor.copy(alpha = 0.55f)
        isPressed -> lerp(containerColor, if (isDark) Color.Black else MaterialTheme.colorScheme.onSurface, 0.08f)
        isFocused -> lerp(containerColor, Color.White, if (isDark) 0.06f else 0.08f)
        else -> containerColor
    }
    val topLeft = lerp(base, Color.White, if (isDark) 0.065f else 0.22f)
    val bottomRight = lerp(base, Color.Black, if (isDark) 0.08f else 0.03f)
    return Brush.linearGradient(listOf(topLeft, base, bottomRight))
}

/**
 * Compact tonal squircle icon badge with micro-animation on press/focus (1:1 parity with macOS).
 */
@Composable
fun TactileIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 12.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.primary,
    isActive: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.68f)
    val animsEnabled = rememberAndroidAnimationsActive()

    val iconScale: Float
    if (animsEnabled && isActive) {
        val inf = rememberInfiniteTransition(label = "badgePulse")
        val p by inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
            label = "badgeScale",
        )
        iconScale = p
    } else {
        iconScale = 1f
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        lerp(containerColor, Color.White, if (isDark) 0.08f else 0.24f),
                        containerColor,
                    ),
                ),
            )
            .border(BorderStroke(1.dp, rimColor), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
    }
}

/**
 * Animated GPU-only Material 3 Expressive corner watermark clipped inside a tactile tile.
 * Automatically mirrors to bottom-left in RTL (`ar`) via `Alignment.BottomEnd`.
 */
@Composable
fun BoxScope.TileWatermarkShape(
    kind: TileWatermarkKind,
    color: Color = MaterialTheme.colorScheme.onSurface,
    isAccent: Boolean = false,
    isFocused: Boolean = false,
    isPressed: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 84.dp,
    modifier: Modifier = Modifier,
) {
    if (kind == TileWatermarkKind.NONE) return

    val animationsEnabled = rememberAndroidAnimationsActive()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val seed = abs((phaseKey?.hashCode() ?: 0) * 31 + kind.ordinal * 19) % 100
    val phaseFraction = seed / 100f

    val isRotatingSym = when (kind) {
        TileWatermarkKind.COOKIE_4,
        TileWatermarkKind.COOKIE_6,
        TileWatermarkKind.COOKIE_7,
        TileWatermarkKind.COOKIE_9,
        TileWatermarkKind.COOKIE_12,
        TileWatermarkKind.CLOVER_4,
        TileWatermarkKind.CLOVER_8,
        TileWatermarkKind.FLOWER,
        TileWatermarkKind.SUNNY,
        TileWatermarkKind.SOFT_BURST,
        TileWatermarkKind.SOFT_STAR_5,
        -> true
        else -> false
    }

    val idleRotation: Float
    val idleScale: Float
    val idleShiftX: Float
    val idleShiftY: Float

    if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "m3e_${kind.name}")
        val rotProg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isRotatingSym) 36000 + (seed % 7) * 2000 else 11000 + (seed % 5) * 900,
                    easing = LinearEasing,
                ),
                repeatMode = if (isRotatingSym) RepeatMode.Restart else RepeatMode.Reverse,
            ),
            label = "m3eRot_${kind.name}",
        )
        val breathProg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200 + (seed % 5) * 800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "m3eBreath_${kind.name}",
        )

        val rp = (rotProg + phaseFraction) % 1f
        val bp = (breathProg + phaseFraction) % 1f
        val wave = sin(bp * 2.0 * PI).toFloat()

        if (isRotatingSym) {
            idleRotation = rp * 360f
            idleScale = 1.0f + wave * 0.04f
            idleShiftX = 0f
            idleShiftY = 0f
        } else {
            idleRotation = sin(rp * 2.0 * PI).toFloat() * 8f
            idleScale = 1.0f + wave * 0.04f
            idleShiftX = wave * 2.8f
            idleShiftY = -wave * 2.8f
        }
    } else {
        idleRotation = 0f
        idleScale = 1f
        idleShiftX = 0f
        idleShiftY = 0f
    }

    val reactScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.93f
            isFocused -> 1.12f
            isActive -> 1.05f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "m3eReactScale",
    )
    val reactRot by animateFloatAsState(
        targetValue = if (isFocused) 18f else if (isPressed) -6f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f),
        label = "m3eReactRot",
    )
    val reactShift by animateFloatAsState(
        targetValue = if (isFocused) -4.5f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 360f),
        label = "m3eReactShift",
    )

    val baseAlpha = when {
        isAccent -> if (isDark) 0.14f else 0.12f
        isActive -> if (isDark) 0.13f else 0.10f
        else -> if (isDark) 0.085f else 0.07f
    }
    val reactAlpha by animateFloatAsState(
        targetValue = (baseAlpha + if (isFocused) 0.05f else 0f).coerceIn(0f, 0.24f),
        animationSpec = tween(180),
        label = "m3eReactAlpha",
    )

    val dirSign = if (isRtl) -1f else 1f

    Box(
        modifier = modifier
            .align(Alignment.BottomEnd)
            .size(watermarkSize)
            .graphicsLayer {
                translationX = (size.width * 0.20f + (idleShiftX + reactShift) * density) * dirSign
                translationY = size.height * 0.20f + (idleShiftY + reactShift) * density
                scaleX = idleScale * reactScale * dirSign
                scaleY = idleScale * reactScale
                rotationZ = (idleRotation + reactRot) * dirSign
                alpha = reactAlpha
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawExpressiveFill(kind, color)
        }
    }
}

private fun DrawScope.drawExpressiveFill(kind: TileWatermarkKind, color: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(size.width, size.height) * 0.46f

    when (kind) {
        TileWatermarkKind.NONE -> Unit

        TileWatermarkKind.COOKIE_4 -> drawPath(polarPath(cx, cy, r, lobes = 4, amp = 0.16f, exponent = 1.0f), color)
        TileWatermarkKind.COOKIE_6 -> drawPath(polarPath(cx, cy, r, lobes = 6, amp = 0.15f, exponent = 1.0f), color)
        TileWatermarkKind.COOKIE_7 -> drawPath(polarPath(cx, cy, r, lobes = 7, amp = 0.14f, exponent = 1.0f, phase = 0.2f), color)
        TileWatermarkKind.COOKIE_9 -> drawPath(polarPath(cx, cy, r, lobes = 9, amp = 0.068f, exponent = 0.72f, steps = 180), color)
        TileWatermarkKind.COOKIE_12 -> drawPath(polarPath(cx, cy, r, lobes = 12, amp = 0.048f, exponent = 0.78f, steps = 200), color)

        TileWatermarkKind.CLOVER_4 -> drawPath(polarPath(cx, cy, r * 0.96f, lobes = 4, amp = 0.28f, exponent = 0.72f, phase = PI.toFloat() / 4f), color)
        TileWatermarkKind.CLOVER_8 -> drawPath(polarPath(cx, cy, r * 0.96f, lobes = 8, amp = 0.20f, exponent = 0.85f), color)

        TileWatermarkKind.FLOWER -> drawPath(polarPath(cx, cy, r * 0.96f, lobes = 5, amp = 0.27f, exponent = 0.80f), color)
        TileWatermarkKind.SUNNY -> drawPath(polarPath(cx, cy, r * 0.96f, lobes = 7, amp = 0.115f, exponent = 0.62f, steps = 160), color)

        TileWatermarkKind.SOFT_BURST -> {
            val path = Path()
            val steps = 160
            for (i in 0..steps) {
                val theta = (i.toDouble() / steps) * 2.0 * PI
                val rad = r * (0.85f + 0.085f * cos(6.0 * theta).toFloat() + 0.055f * sin(2.0 * theta).toFloat())
                val x = cx + (rad * cos(theta)).toFloat()
                val y = cy + (rad * sin(theta)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }

        TileWatermarkKind.SOFT_STAR_5 -> drawPath(polarPath(cx, cy, r * 0.98f, lobes = 5, amp = 0.30f, exponent = 1.15f, phase = -PI.toFloat() / 2f), color)
        TileWatermarkKind.PUFFY_DIAMOND -> drawPath(superellipsePath(cx, cy, r * 0.96f, r * 0.96f, power = 2.6f, rotDeg = 45f), color)
        TileWatermarkKind.PENTAGON -> drawPath(roundedPolygonPath(cx, cy, r * 0.94f, sides = 5, roundness = 0.38f, phase = -PI.toFloat() / 2f + 0.22f), color)
        TileWatermarkKind.GEM -> drawPath(roundedPolygonPath(cx, cy, r * 0.95f, sides = 6, roundness = 0.36f, phase = PI.toFloat() / 6f), color)

        TileWatermarkKind.ARCH -> {
            val archW = r * 1.62f
            val archH = r * 1.78f
            val left = cx - archW / 2f
            val top = cy - archH / 2f
            val path = Path().apply {
                moveTo(left, top + archH * 0.92f)
                lineTo(left, top + archW / 2f)
                cubicTo(left, top, left + archW, top, left + archW, top + archW / 2f)
                lineTo(left + archW, top + archH * 0.92f)
                quadraticTo(left + archW, top + archH, left + archW * 0.85f, top + archH)
                lineTo(left + archW * 0.15f, top + archH)
                quadraticTo(left, top + archH, left, top + archH * 0.92f)
                close()
            }
            drawPath(path, color)
        }

        TileWatermarkKind.SQUIRCLE_TILTED -> {
            val s = r * 1.60f
            rotate(22f, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - s / 2f, cy - s / 2f),
                    size = Size(s, s),
                    cornerRadius = CornerRadius(s * 0.34f, s * 0.34f),
                )
            }
        }

        TileWatermarkKind.BUN -> {
            val path = Path()
            val steps = 100
            for (i in 0..steps) {
                val theta = (i.toDouble() / steps) * 2.0 * PI
                val rad = r * (0.76f + 0.24f * cos(2.0 * theta).toFloat())
                val x = cx + (rad * cos(theta)).toFloat()
                val y = cy + (rad * sin(theta)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            rotate(-24f, pivot = Offset(cx, cy)) {
                drawPath(path, color)
            }
        }

        TileWatermarkKind.PUFFY -> {
            val path = Path()
            val steps = 120
            for (i in 0..steps) {
                val theta = (i.toDouble() / steps) * 2.0 * PI
                val rad = r * (
                    0.82f +
                        0.13f * cos(3.0 * theta + 0.5).toFloat() +
                        0.08f * sin(2.0 * theta - 0.3).toFloat()
                    )
                val x = cx + (rad * cos(theta)).toFloat()
                val y = cy + (rad * sin(theta)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
    }
}

private fun polarPath(
    cx: Float,
    cy: Float,
    maxR: Float,
    lobes: Int,
    amp: Float,
    exponent: Float = 1.0f,
    phase: Float = 0f,
    steps: Int = 120,
): Path {
    val path = Path()
    for (i in 0..steps) {
        val theta = (i.toDouble() / steps) * 2.0 * PI
        val c = cos(lobes * (theta - phase))
        val shaped = sign(c) * abs(c).pow(exponent.toDouble())
        val rad = maxR * (1f - amp + amp * shaped.toFloat())
        val x = cx + (rad * cos(theta)).toFloat()
        val y = cy + (rad * sin(theta)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun superellipsePath(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    power: Float,
    rotDeg: Float = 0f,
    steps: Int = 100,
): Path {
    val rot = rotDeg * PI / 180.0
    val cr = cos(rot).toFloat()
    val sr = sin(rot).toFloat()
    val path = Path()
    val p = 2.0 / power.toDouble()
    for (i in 0..steps) {
        val t = (i.toDouble() / steps) * 2.0 * PI
        val ct = cos(t)
        val st = sin(t)
        val lx = (rx * sign(ct) * abs(ct).pow(p)).toFloat()
        val ly = (ry * sign(st) * abs(st).pow(p)).toFloat()
        val x = cx + lx * cr - ly * sr
        val y = cy + lx * sr + ly * cr
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun roundedPolygonPath(
    cx: Float,
    cy: Float,
    r: Float,
    sides: Int,
    roundness: Float,
    phase: Float = 0f,
): Path {
    val pts = Array(sides) { i ->
        val a = phase + i * (2.0 * PI / sides)
        Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
    }
    val path = Path()
    for (i in 0 until sides) {
        val prev = pts[(i - 1 + sides) % sides]
        val curr = pts[i]
        val next = pts[(i + 1) % sides]
        val start = Offset(
            curr.x + (prev.x - curr.x) * roundness,
            curr.y + (prev.y - curr.y) * roundness,
        )
        val end = Offset(
            curr.x + (next.x - curr.x) * roundness,
            curr.y + (next.y - curr.y) * roundness,
        )
        if (i == 0) path.moveTo(start.x, start.y) else path.lineTo(start.x, start.y)
        path.quadraticTo(curr.x, curr.y, end.x, end.y)
    }
    path.close()
    return path
}
