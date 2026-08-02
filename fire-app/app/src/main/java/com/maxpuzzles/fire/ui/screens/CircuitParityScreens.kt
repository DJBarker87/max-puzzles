package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
internal fun CircuitSplashBackground(
    overlayOpacity: Float = 0.35f,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = overlayOpacity)))
        content()
    }
}

@Composable
internal fun IosCircuitHome(
    musicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    onQuick: () -> Unit,
    onStory: () -> Unit,
    onMaker: () -> Unit,
    onBack: () -> Unit,
) {
    CircuitSplashBackground {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val landscape = maxWidth > maxHeight
            CircuitParityHeader(
                title = "Circuit Challenge",
                onBack = onBack,
                musicEnabled = musicEnabled,
                onMusicChanged = onMusicChanged,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            if (landscape) {
                Row(
                    Modifier.fillMaxSize().padding(top = 58.dp, start = 24.dp, end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircuitMenuHero(compact = true, modifier = Modifier.width(220.dp))
                    CircuitMenuCards(onStory, onQuick, onMaker, Modifier.weight(1f).widthIn(max = 400.dp))
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 82.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    CircuitMenuHero(compact = false)
                    CircuitMenuCards(onStory, onQuick, onMaker, Modifier.widthIn(max = 400.dp).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun CircuitMenuHero(compact: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        Image(
            painterResource(R.drawable.circuit_challenge_icon),
            contentDescription = null,
            modifier = Modifier.size(if (compact) 88.dp else 120.dp),
        )
        Text(
            "Circuit Challenge",
            color = Color.White,
            fontSize = if (compact) 22.sp else 30.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
        Text(
            "Solve the glowing hex, then follow the connector with its answer.",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = if (compact) 13.sp else 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CircuitMenuCards(
    onStory: () -> Unit,
    onQuick: () -> Unit,
    onMaker: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        IosCircuitMenuCard(
            icon = R.drawable.story_mode_icon,
            title = "Start Adventure",
            subtitle = "Begin with gentle Level 1 puzzles",
            accent = MaxColors.Primary,
            emphasized = true,
            onClick = onStory,
        )
        IosCircuitMenuCard(
            icon = R.drawable.quick_play_icon,
            title = "Quick Play",
            subtitle = "Choose a level or make your own",
            accent = MaxColors.Primary,
            onClick = onQuick,
        )
        Text("Grown-ups", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        IosCircuitMenuCard(
            icon = R.drawable.puzzle_maker_icon,
            title = "Puzzle Maker",
            subtitle = "Print worksheets for offline play",
            accent = MaxColors.Gold,
            onClick = onMaker,
        )
    }
}

@Composable
private fun IosCircuitMenuCard(
    icon: Int,
    title: String,
    subtitle: String,
    accent: Color,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (emphasized) Brush.linearGradient(listOf(MaxColors.Primary.copy(alpha = 0.30f), MaxColors.SpaceRaised.copy(alpha = 0.92f)))
                else Brush.linearGradient(listOf(MaxColors.SpaceRaised.copy(alpha = 0.86f), MaxColors.SpaceRaised.copy(alpha = 0.86f))),
            )
            .border(1.dp, accent.copy(alpha = if (emphasized) 0.75f else 0.30f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = Color.White.copy(alpha = 0.80f), fontSize = 14.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color.White.copy(alpha = 0.7f))
    }
}

@Composable
internal fun CircuitParityHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    musicEnabled: Boolean? = null,
    onMusicChanged: ((Boolean) -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Text(title, modifier = Modifier.weight(1f), color = Color.White, textAlign = TextAlign.Center, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (musicEnabled != null && onMusicChanged != null) {
            IconButton(onClick = { onMusicChanged(!musicEnabled) }, modifier = Modifier.size(48.dp)) {
                Icon(if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff, contentDescription = if (musicEnabled) "Mute music" else "Play music", tint = MaxColors.Primary)
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
internal fun IosStoryChapterPicker(
    store: PlayerStore,
    onChapter: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var drag by remember { mutableFloatStateOf(0f) }
    val totalStars = store.circuitTotalStars()
    CircuitSplashBackground {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val landscape = maxWidth > maxHeight
            val carouselHeight = maxHeight * if (landscape) 0.68f else 0.56f
            CircuitParityHeader("Story Mode", onBack, Modifier.align(Alignment.TopCenter))
            Column(
                Modifier.fillMaxSize().padding(top = 62.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Story Mode", color = Color.White, fontSize = if (landscape) 22.sp else 28.sp, fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, null, tint = MaxColors.Gold, modifier = Modifier.size(16.dp))
                        Text("$totalStars/210", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                    }
                }
                if (!landscape) Text("Help the aliens!", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.fillMaxWidth().height(carouselHeight)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (drag < -80) selected = (selected + 1).coerceAtMost(9)
                                    if (drag > 80) selected = (selected - 1).coerceAtLeast(0)
                                    drag = 0f
                                },
                                onHorizontalDrag = { _, amount -> drag += amount },
                            )
                        },
                ) {
                    circuitAliens.forEachIndexed { index, alien ->
                        val offset = index - selected
                        if (kotlin.math.abs(offset) <= 2) {
                            val unlocked = alien.chapter == 1 || store.circuitLevelRecord(alien.chapter - 1, 7).stars > 0
                            val complete = (1..7).all { store.circuitLevelRecord(alien.chapter, it).stars > 0 }
                            val levels = (1..7).count { store.circuitLevelRecord(alien.chapter, it).stars > 0 }
                            val stars = (1..7).sumOf { store.circuitLevelRecord(alien.chapter, it).stars }
                            IosChapterCard(
                                alien, unlocked, complete, levels, stars,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxHeight(if (landscape) 0.92f else 0.90f)
                                    .aspectRatio(if (landscape) 0.72f else 0.62f)
                                    .graphicsLayer {
                                        translationX = offset * size.width * 0.62f + drag
                                        rotationY = offset * 30f
                                        cameraDistance = 12f * density
                                        val factor = (1f - kotlin.math.abs(offset) * 0.12f).coerceAtLeast(0.7f)
                                        scaleX = factor
                                        scaleY = factor
                                        alpha = (1f - kotlin.math.abs(offset) * 0.25f).coerceAtLeast(0.4f)
                                    },
                                onClick = {
                                    if (index == selected && unlocked) onChapter(alien.chapter) else selected = index
                                },
                            )
                        }
                    }
                    if (selected > 0) IconButton({ selected-- }, Modifier.align(Alignment.CenterStart).padding(8.dp).size(48.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous chapter", tint = Color.White)
                    }
                    if (selected < 9) IconButton({ selected++ }, Modifier.align(Alignment.CenterEnd).padding(8.dp).size(48.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next chapter", tint = Color.White)
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(10) { index ->
                        Box(Modifier.size(if (index == selected) 14.dp else 10.dp).background(if (index <= selected) MaxColors.Primary else Color.Gray.copy(alpha = 0.35f), CircleShape))
                    }
                }
                Text("${(1..10).count { chapter -> (1..7).all { store.circuitLevelRecord(chapter, it).stars > 0 } }} of 10 chapters completed", color = MaxColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun IosChapterCard(
    alien: CircuitAlien,
    unlocked: Boolean,
    completed: Boolean,
    levels: Int,
    stars: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.clip(shape).background(MaxColors.SpaceRaised.copy(alpha = 0.95f)).border(2.dp, if (unlocked) alien.accent.copy(alpha = 0.7f) else Color.Gray.copy(alpha = 0.35f), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(150.dp).background(if (unlocked) alien.accent.copy(alpha = 0.18f) else Color.Gray.copy(alpha = 0.12f), CircleShape))
            Image(painterResource(alien.image), null, Modifier.size(150.dp).alpha(if (unlocked) 1f else 0.45f), contentScale = ContentScale.Fit)
            if (!unlocked) Icon(Icons.Rounded.Lock, "Locked", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(48.dp))
            if (completed) Box(Modifier.align(Alignment.TopEnd).size(40.dp).background(MaxColors.Primary, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, "Completed", tint = Color.White)
            }
        }
        Text("Chapter ${alien.chapter}", color = MaxColors.TextSecondary, fontSize = 14.sp)
        Text(alien.name, color = if (unlocked) Color.White else Color.Gray, fontSize = 30.sp, fontWeight = FontWeight.Black)
        Text(alien.words.joinToString(" • "), color = alien.accent, fontSize = 12.sp, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(7) { index -> Box(Modifier.weight(1f).height(6.dp).background(if (index < levels) MaxColors.Primary else Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(2.dp))) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$levels/7 levels", color = MaxColors.TextSecondary, fontSize = 11.sp)
            Text("★ $stars/21", color = MaxColors.Gold, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun IosStoryLevelPicker(
    chapter: Int,
    store: PlayerStore,
    onPlay: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val alien = circuitAlien(chapter)
    CircuitSplashBackground {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            CircuitParityHeader(alien.name, onBack, Modifier.align(Alignment.TopCenter))
            val landscape = maxWidth > maxHeight
            Column(Modifier.fillMaxSize().padding(top = 62.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaxColors.SpaceRaised.copy(alpha = 0.88f)).border(2.dp, alien.accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(painterResource(alien.image), null, Modifier.size(if (landscape) 64.dp else 78.dp))
                    Column {
                        Text("CHAPTER $chapter", color = alien.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(alien.name.uppercase(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text(alien.words.joinToString("  •  "), color = Color.White, fontSize = 11.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("★ ${(1..7).sumOf { store.circuitLevelRecord(chapter, it).stars }}/21", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    IosRadialLevelMap(chapter, alien, store, onPlay, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun IosRadialLevelMap(
    chapter: Int,
    alien: CircuitAlien,
    store: PlayerStore,
    onPlay: (Int) -> Unit,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier) {
        val diameter = min(maxWidth.value, maxHeight.value)
        val centerX = maxWidth / 2
        val centerY = maxHeight / 2
        val orbit = (diameter * 0.34f).dp
        val outer = (diameter * 0.115f).coerceIn(54f, 88f).dp
        val centerSize = (diameter * 0.16f).coerceIn(72f, 118f).dp
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = min(size.width, size.height) * 0.34f
            val points = (0 until 6).map { index ->
                val angle = -PI / 2 + index * (2 * PI / 6)
                Offset(cx + cos(angle).toFloat() * radius, cy + sin(angle).toFloat() * radius)
            }
            points.forEachIndexed { index, point ->
                val next = points[(index + 1) % points.size]
                val active = store.circuitLevelRecord(chapter, index + 1).stars > 0
                drawLine(if (active) Color(0xFF00DD77) else Color(0xFF3D3428), point, next, strokeWidth = 8f)
            }
            points.forEachIndexed { index, point ->
                val active = store.circuitLevelRecord(chapter, index + 1).stars > 0
                if (active) drawLine(Color(0xFF00DD77), point, Offset(cx, cy), strokeWidth = 8f)
            }
        }
        repeat(6) { index ->
            val angle = -PI / 2 + index * (2 * PI / 6)
            val x = centerX + orbit * cos(angle).toFloat() - outer / 2
            val y = centerY + orbit * sin(angle).toFloat() - outer / 2
            val level = index + 1
            val record = store.circuitLevelRecord(chapter, level)
            val unlocked = store.isCircuitLevelUnlocked(chapter, level)
            val current = unlocked && record.stars == 0 && (level == 1 || store.circuitLevelRecord(chapter, level - 1).stars > 0)
            IosLevelHex(level, unlocked, record.stars, current, false, outer, { onPlay(level) }, Modifier.offset(x, y))
        }
        val hiddenRecord = store.circuitLevelRecord(chapter, 7)
        IosLevelHex(
            7, store.isCircuitLevelUnlocked(chapter, 7), hiddenRecord.stars,
            store.isCircuitLevelUnlocked(chapter, 7) && hiddenRecord.stars == 0, true, centerSize,
            { onPlay(7) }, Modifier.offset(centerX - centerSize / 2, centerY - centerSize / 2), alien,
        )
    }
}

@Composable
private fun IosLevelHex(
    level: Int,
    unlocked: Boolean,
    stars: Int,
    current: Boolean,
    hidden: Boolean,
    hexSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier,
    alien: CircuitAlien? = null,
) {
    Box(
        modifier.size(hexSize).semantics { role = Role.Button; contentDescription = "Level $level${if (hidden) ", Hidden Mode" else ""}${if (!unlocked) ", locked" else ""}" }
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = parityHexPath(size.width / 2f, size.height / 2f, min(size.width, size.height) * 0.48f)
            val fill = when {
                stars > 0 -> MaxColors.Primary
                current -> Color(0xFF0D9488)
                unlocked -> MaxColors.SpaceRaised
                else -> Color.Gray.copy(alpha = 0.35f)
            }
            drawPath(path, fill)
            drawPath(path, if (current || stars > 0) Color(0xFF00FF88) else Color.White.copy(alpha = 0.3f), style = Stroke(if (current) 6f else 3f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(hexSize * 0.28f))
            else if (hidden && alien != null) Image(painterResource(alien.image), null, Modifier.size(hexSize * 0.48f))
            Text(if (hidden) "HIDDEN" else level.toString(), color = Color.White, fontSize = if (hidden) 10.sp else 22.sp, fontWeight = FontWeight.Black)
            if (stars > 0) Text("★".repeat(stars), color = MaxColors.Gold, fontSize = 10.sp)
        }
    }
}

private fun parityHexPath(cx: Float, cy: Float, radius: Float): Path {
    val halfWidth = radius * sqrt(3f) / 2f
    return Path().apply {
        moveTo(cx, cy - radius)
        lineTo(cx + halfWidth, cy - radius / 2f)
        lineTo(cx + halfWidth, cy + radius / 2f)
        lineTo(cx, cy + radius)
        lineTo(cx - halfWidth, cy + radius / 2f)
        lineTo(cx - halfWidth, cy - radius / 2f)
        close()
    }
}
