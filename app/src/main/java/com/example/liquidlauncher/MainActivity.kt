package com.example.liquidlauncher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF050507),
                    surface = Color(0xFF111216),
                    primary = Color(0xFF64D2FF),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    LiquidMinimalLauncher()
                }
            }
        }
    }
}

@Composable
fun LiquidMinimalLauncher() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var isDrawerOpen by remember { mutableStateOf(false) }
    var isEdgeArcOpen by remember { mutableStateOf(false) }
    var edgeTouchYRatio by remember { mutableFloatStateOf(0.55f) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadInstalledApps(context) }
    }

    BackHandler(enabled = isDrawerOpen || isEdgeArcOpen) {
        if (isEdgeArcOpen) isEdgeArcOpen = false
        else if (isDrawerOpen) isDrawerOpen = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // key = isDrawerOpen so the gesture lambda never sees a stale value
            .pointerInput(isDrawerOpen) {
                var dragAccum = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum < -90f && !isDrawerOpen) {
                            isDrawerOpen = true
                            isEdgeArcOpen = false
                        } else if (dragAccum > 110f && isDrawerOpen) {
                            isDrawerOpen = false
                        }
                    }
                )
            }
    ) {
        MinimalHomeScreen(
            favoriteApps = apps.take(6),
            onLaunchApp = { launchApp(context, it.packageName) },
            onOpenDrawer = { isDrawerOpen = true }
        )

        if (!isDrawerOpen) {
            EdgeArcOverlay(
                apps = apps.take(7),
                isOpen = isEdgeArcOpen,
                centerYRatio = edgeTouchYRatio,
                onTriggerDrag = { ratio ->
                    edgeTouchYRatio = ratio.coerceIn(0.28f, 0.75f)
                    isEdgeArcOpen = true
                },
                onDismiss = { isEdgeArcOpen = false },
                onLaunchApp = {
                    isEdgeArcOpen = false
                    launchApp(context, it.packageName)
                }
            )
        }

        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
        ) {
            LiquidAppDrawer(
                apps = apps,
                onLaunchApp = { launchApp(context, it.packageName) },
                onClose = { isDrawerOpen = false }
            )
        }
    }
}

@Composable
fun EdgeArcOverlay(
    apps: List<AppEntry>,
    isOpen: Boolean,
    centerYRatio: Float,
    onTriggerDrag: (Float) -> Unit,
    onDismiss: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit
) {
    val density = LocalDensity.current
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val arcProgress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arcProgress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        if (arcProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f * arcProgress))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            )
        }

        if (arcProgress > 0.01f && containerSize.width > 0 && apps.isNotEmpty()) {
            val centerY = containerSize.height * centerYRatio
            val arcRadiusPx = with(density) { 155.dp.toPx() }
            val startAngle = -68.0
            val endAngle = 68.0

            Canvas(modifier = Modifier.fillMaxSize()) {
                val railCenter = Offset(size.width + 24.dp.toPx(), centerY)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF64D2FF).copy(alpha = 0.16f * arcProgress),
                            Color.Transparent
                        ),
                        center = railCenter,
                        radius = arcRadiusPx * 1.45f
                    ),
                    center = railCenter,
                    radius = arcRadiusPx * 1.45f
                )
            }

            apps.forEachIndexed { index, app ->
                val fraction = if (apps.size == 1) 0.5 else index.toDouble() / (apps.size - 1)
                val angleRad = Math.toRadians(startAngle + fraction * (endAngle - startAngle))
                val currentRadius = arcRadiusPx * arcProgress

                val xPx = containerSize.width - (cos(angleRad) * currentRadius).toFloat() -
                    with(density) { 52.dp.toPx() }
                val yPx = centerY + (sin(angleRad) * currentRadius).toFloat() -
                    with(density) { 24.dp.toPx() }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF151820).copy(alpha = 0.92f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onLaunchApp(app) }
                ) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(26.dp)
                .height(220.dp)
                .pointerInput(containerSize) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (containerSize.height > 0) {
                                val globalY = (containerSize.height / 2f) - 110.dp.toPx() + offset.y
                                onTriggerDrag(globalY / containerSize.height)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (containerSize.height > 0) {
                                val globalY = (containerSize.height / 2f) - 110.dp.toPx() + change.position.y
                                onTriggerDrag(globalY / containerSize.height)
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { onTriggerDrag(0.55f) }
                },
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 3.dp)
                    .width(4.dp)
                    .height(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
    }
}

@Composable
fun LiquidAlphabetIndex(
    alphabet: List<String>,
    activeIndex: Int?,
    onIndexChanged: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var railHeightPx by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current

    val animatedIndex by animateFloatAsState(
        targetValue = activeIndex?.toFloat() ?: -10f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidBulge"
    )
    val bulgeStrength by animateFloatAsState(
        targetValue = if (activeIndex != null) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bulgeStrength"
    )

    Box(
        modifier = modifier
            .width(78.dp)
            .fillMaxHeight()
            .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(alphabet) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val idx = ((offset.y / railHeightPx) * alphabet.size)
                            .toInt().coerceIn(0, alphabet.lastIndex)
                        onIndexChanged(idx)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val idx = ((change.position.y / railHeightPx) * alphabet.size)
                            .toInt().coerceIn(0, alphabet.lastIndex)
                        onIndexChanged(idx)
                    },
                    onDragEnd = { onIndexChanged(null) },
                    onDragCancel = { onIndexChanged(null) }
                )
            }
            .pointerInput(alphabet) {
                detectTapGestures(
                    onPress = { offset ->
                        val idx = ((offset.y / railHeightPx) * alphabet.size)
                            .toInt().coerceIn(0, alphabet.lastIndex)
                        onIndexChanged(idx)
                        tryAwaitRelease()
                        onIndexChanged(null)
                    }
                )
            }
    ) {
        if (bulgeStrength > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val itemHeight = size.height / alphabet.size
                val centerY = (animatedIndex + 0.5f) * itemHeight
                val maxBulgePx = 46.dp.toPx() * bulgeStrength
                val spreadPx = itemHeight * 2.6f
                val baseX = size.width - 18.dp.toPx()

                val path = Path().apply {
                    moveTo(size.width, 0f)
                    val steps = 80
                    for (i in 0..steps) {
                        val y = (i.toFloat() / steps) * size.height
                        val dist = (y - centerY) / spreadPx
                        val gaussian = exp(-0.5f * dist * dist)
                        lineTo(baseX - (maxBulgePx * gaussian), y)
                    }
                    lineTo(size.width, size.height)
                    close()
                }

                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF64D2FF).copy(alpha = 0.24f * bulgeStrength),
                            Color(0xFF141822).copy(alpha = 0.85f * bulgeStrength)
                        )
                    )
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.End
        ) {
            alphabet.forEachIndexed { index, letter ->
                val distance = abs(index - animatedIndex)
                val gaussian = if (bulgeStrength > 0.01f) {
                    exp(-0.45f * distance * distance) * bulgeStrength
                } else 0f

                val offsetX = (-38f * gaussian).dp
                val isSelected = activeIndex == index

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = offsetX)
                        .size(if (isSelected) 28.dp else 18.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) Color(0xFF64D2FF) else Color.Transparent)
                ) {
                    Text(
                        text = letter,
                        color = when {
                            isSelected -> Color(0xFF050507)
                            gaussian > 0.25f -> Color.White
                            else -> Color.White.copy(alpha = 0.45f)
                        },
                        fontSize = if (isSelected) 13.sp else (10f + 2f * gaussian).sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

private fun loadInstalledApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    val myPackage = context.packageName

    return resolveInfos
        .filter { it.activityInfo.packageName != myPackage }
        .map { info ->
            AppEntry(
                label = info.loadLabel(pm).toString(),
                packageName = info.activityInfo.packageName,
                icon = drawableToImageBitmap(info.loadIcon(pm))
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(
        width.coerceAtMost(128),
        height.coerceAtMost(128),
        Bitmap.Config.ARGB_8888
    )
    val canvas = AndroidCanvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}

private fun launchApp(context: Context, packageName: String) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
    }
}
