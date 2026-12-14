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
                    color = Color(0xFF050507)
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
            .background(Color(0xFF050507))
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
fun MinimalHomeScreen(
    favoriteApps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit
) {
    var currentTime by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            delay(1000L)
        }
    }

    val hourFormat = remember { SimpleDateFormat("HH", Locale.getDefault()) }
    val minuteFormat = remember { SimpleDateFormat("mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, dd MMMM", Locale.getDefault()) }
    val greeting = remember(currentTime) {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            in 17..20 -> "GOOD EVENING"
            else -> "NIGHT MODE"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A2230).copy(alpha = 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.2f, size.height * 0.25f),
                    radius = size.width * 0.85f
                )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 36.dp)
        ) {
            Text(
                text = greeting,
                color = Color(0xFF64D2FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = hourFormat.format(currentTime),
                    color = Color.White,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Light,
                    lineHeight = 68.sp
                )
                Text(
                    text = ":${minuteFormat.format(currentTime)}",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 68.sp,
                    fontWeight = FontWeight.ExtraLight,
                    lineHeight = 68.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = dateFormat.format(currentTime).uppercase(Locale.getDefault()),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 13.sp,
                letterSpacing = 1.8.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(top = 80.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            favoriteApps.forEach { app ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onLaunchApp(app) }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                ) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = app.label,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.4.sp
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable { onOpenDrawer() }
                .padding(horizontal = 24.dp, vertical = 11.dp)
        ) {
            Text(
                text = "ALL APPS",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp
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

private fun matchesLetter(label: String, letter: String): Boolean {
    if (label.isEmpty()) return letter == "#"
    return if (letter == "#") !label.first().isLetter()
    else label.startsWith(letter, ignoreCase = true)
}

@Composable
fun LiquidAppDrawer(
    apps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onClose: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    val alphabet = remember { ('A'..'Z').map { it.toString() } + "#" }
    var activeLetterIndex by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060608).copy(alpha = 0.97f))
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "APPLICATIONS",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "CLOSE",
                    color = Color(0xFF64D2FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 22.dp, end = 54.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isHighlighted = activeLetterIndex?.let { idx ->
                        matchesLetter(app.label, alphabet[idx])
                    } ?: false

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isHighlighted) Color(0xFF64D2FF).copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.03f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isHighlighted) Color(0xFF64D2FF).copy(alpha = 0.45f)
                                else Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = app.label,
                            color = if (isHighlighted) Color(0xFF64D2FF) else Color.White,
                            fontSize = 15.sp,
                            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LiquidAlphabetIndex(
            alphabet = alphabet,
            activeIndex = activeLetterIndex,
            onIndexChanged = { newIndex ->
                if (newIndex != activeLetterIndex) {
                    activeLetterIndex = newIndex
                    if (newIndex != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val targetChar = alphabet[newIndex]
                        val targetPos = filteredApps.indexOfFirst { matchesLetter(it.label, targetChar) }
                        if (targetPos >= 0) {
                            coroutineScope.launch { listState.scrollToItem(targetPos) }
                        }
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp, top = 48.dp, bottom = 88.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .clip(CircleShape)
                .background(Color(0xFF14161D).copy(alpha = 0.92f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .padding(horizontal = 20.dp, vertical = 13.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(Color(0xFF64D2FF)),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        Box {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search installed apps...",
                                    color = Color.White.copy(alpha = 0.42f),
                                    fontSize = 15.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = "CLEAR",
                        color = Color(0xFF64D2FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { searchQuery = "" }
                            .padding(start = 8.dp)
                    )
                }
            }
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
