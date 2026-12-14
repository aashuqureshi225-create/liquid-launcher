package com.example.liquidlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Accent = Color(0xFF64D2FF)
private val Ink = Color(0xFF050507)

private fun matchesLetter(label: String, letter: String): Boolean {
    if (label.isEmpty()) return letter == "#"
    return if (letter == "#") !label.first().isLetter()
    else label.startsWith(letter, ignoreCase = true)
}

// ---------------------------------------------------------------- HOME (2 pages)

@Composable
fun MinimalHomeScreen(
    favoriteApps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit
) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L)
        }
    }

    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 2 })

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            if (page == 0) MediaPage(now)
            else WidgetPage(now, favoriteApps, onLaunchApp, onOpenDrawer)
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(2) { i ->
                Box(
                    modifier = Modifier
                        .size(if (pagerState.currentPage == i) 14.dp else 5.dp, 5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (pagerState.currentPage == i) 0.8f else 0.3f))
                )
            }
        }
    }
}

// Page 0: pitch black, vertical time, corner date, media controls
@Composable
fun MediaPage(now: Date) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMMM", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(64.dp)
                .height(240.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = timeFmt.format(now),
                color = Color.White,
                fontSize = 60.sp,
                fontWeight = FontWeight.Light,
                softWrap = false,
                modifier = Modifier
                    .wrapContentSize(unbounded = true)
                    .rotate(-90f)
            )
        }

        Text(
            text = dateFmt.format(now).uppercase(Locale.getDefault()),
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 12.sp,
            letterSpacing = 1.8.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp)
        )

        MediaCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp)
        )
    }
}

@Composable
fun MediaCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
                val c = msm.getActiveSessions(ComponentName(context, MediaListener::class.java)).firstOrNull()
                controller = c
                title = c?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                artist = c?.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
                playing = c?.playbackState?.state == PlaybackState.STATE_PLAYING
                denied = false
            } catch (e: SecurityException) {
                denied = true
                controller = null
            } catch (e: Exception) {
                controller = null
            }
            delay(1500L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            denied -> {
                Text(
                    text = "ENABLE MEDIA ACCESS",
                    color = Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        .padding(8.dp)
                )
            }
            controller == null -> {
                Text(
                    text = "Nothing playing",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 13.sp
                )
            }
            else -> {
                Text(
                    text = title.ifBlank { "Unknown" },
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (artist.isNotBlank()) {
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaButton("◀◀") { controller?.transportControls?.skipToPrevious() }
                    MediaButton(if (playing) "II" else "▶", highlight = true) {
                        if (playing) controller?.transportControls?.pause()
                        else controller?.transportControls?.play()
                    }
                    MediaButton("▶▶") { controller?.transportControls?.skipToNext() }
                }
            }
        }
    }
}

@Composable
private fun MediaButton(label: String, highlight: Boolean = false, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (highlight) Accent else Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (highlight) Ink else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Page 1: wallpaper shows through, "Today's TUE" widget, greeting, favourite icons
@Composable
fun WidgetPage(
    now: Date,
    favoriteApps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit
) {
    val dayFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("dd MMMM", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        in 17..20 -> "GOOD EVENING"
        else -> "GOOD NIGHT"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            .systemBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                    startY = size.height * 0.45f,
                    endY = size.height
                )
            )
        }

        Column(modifier = Modifier.align(Alignment.TopStart).padding(top = 36.dp)) {
            Text(
                text = greeting,
                color = Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.5.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Today's",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = dayFmt.format(now).uppercase(Locale.getDefault()),
                color = Color.White,
                fontSize = 84.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 84.sp,
                letterSpacing = 2.sp
            )
            Text(
                text = dateFmt.format(now).uppercase(Locale.getDefault()) + "  •  " + timeFmt.format(now),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                letterSpacing = 1.8.sp
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            favoriteApps.take(5).forEach { app ->
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable { onLaunchApp(app) }
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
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

// ---------------------------------------------------------------- DRAWER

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
            .background(Color(0xFF060608).copy(alpha = 0.98f))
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
                    color = Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Top search bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, bottom = 12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF14161D))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 20.dp, vertical = 13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search installed apps...",
                                        color = Color.White.copy(alpha = 0.42f),
                                        fontSize = 15.sp
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Text(
                            text = "CLEAR",
                            color = Accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { searchQuery = "" }
                                .padding(start = 8.dp)
                        )
                    }
                }
            }

            // Quick-access tiles
            if (searchQuery.isBlank() && apps.size >= 4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 54.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    apps.take(4).forEach { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .clickable { onLaunchApp(app) }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(34.dp).clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 22.dp, end = 54.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isHighlighted = activeLetterIndex?.let { matchesLetter(app.label, alphabet[it]) } ?: false

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isHighlighted) Accent.copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.03f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isHighlighted) Accent.copy(alpha = 0.45f)
                                else Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(38.dp).clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = app.label,
                            color = if (isHighlighted) Accent else Color.White,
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
                .padding(end = 6.dp, top = 150.dp, bottom = 24.dp)
        )
    }
}
