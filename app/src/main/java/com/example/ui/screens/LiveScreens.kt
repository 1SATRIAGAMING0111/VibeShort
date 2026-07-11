package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.VibeViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

fun getCameraColorFilter(filterName: String?): ColorFilter? {
    val matrix = when (filterName) {
        "Vintage" -> floatArrayOf(
            0.9f, 0f, 0f, 0f, 20f,
            0f, 0.8f, 0f, 0f, 15f,
            0f, 0f, 0.7f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
        "Mono" -> floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, 0f,
            0.33f, 0.59f, 0.11f, 0f, 0f,
            0.33f, 0.59f, 0.11f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        "Cinematic" -> floatArrayOf(
            1.2f, 0f, 0f, 0f, -10f,
            0f, 0.9f, 0f, 0f, -5f,
            0f, 0f, 0.8f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
        "Cool" -> floatArrayOf(
            0.8f, 0f, 0f, 0f, 0f,
            0f, 0.9f, 0f, 0f, 10f,
            0f, 0f, 1.2f, 0f, 25f,
            0f, 0f, 0f, 1f, 0f
        )
        "Warm" -> floatArrayOf(
            1.2f, 0f, 0f, 0f, 25f,
            0f, 0.9f, 0f, 0f, 10f,
            0f, 0f, 0.7f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
        else -> return null
    }
    return ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(matrix))
}

// Sealed Navigation state within Live tab
sealed class LiveNavState {
    object Discovery : LiveNavState()
    object StartSetup : LiveNavState()
    data class Room(val sessionId: String, val isHost: Boolean) : LiveNavState()
    data class HistorySummary(val streamTitle: String, val duration: String, val totalCoins: Int, val totalViewers: Int) : LiveNavState()
}

@Composable
fun LiveTabsSection(
    viewModel: VibeViewModel,
    modifier: Modifier = Modifier
) {
    var navState by remember { mutableStateOf<LiveNavState>(LiveNavState.Discovery) }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (val state = navState) {
            is LiveNavState.Discovery -> {
                LiveDiscoveryScreen(
                    viewModel = viewModel,
                    onStartLiveClick = { navState = LiveNavState.StartSetup },
                    onJoinRoomClick = { sessionId ->
                        viewModel.selectLiveSession(sessionId)
                        viewModel.joinLive(sessionId)
                        navState = LiveNavState.Room(sessionId, isHost = false)
                    }
                )
            }
            is LiveNavState.StartSetup -> {
                StartLiveSetupScreen(
                    viewModel = viewModel,
                    onBackClick = { navState = LiveNavState.Discovery },
                    onLiveStarted = { session ->
                        navState = LiveNavState.Room(session.id, isHost = true)
                    }
                )
            }
            is LiveNavState.Room -> {
                LiveRoomScreen(
                    viewModel = viewModel,
                    sessionId = state.sessionId,
                    isHost = state.isHost,
                    onCloseClick = {
                        viewModel.leaveLive(state.sessionId)
                        if (state.isHost) {
                            viewModel.endLive(state.sessionId)
                            navState = LiveNavState.HistorySummary(
                                streamTitle = "Siaran Langsung Saya",
                                duration = "05:24",
                                totalCoins = 320,
                                totalViewers = 145
                            )
                        } else {
                            navState = LiveNavState.Discovery
                        }
                    }
                )
            }
            is LiveNavState.HistorySummary -> {
                LiveHistoryScreen(
                    viewModel = viewModel,
                    title = state.streamTitle,
                    duration = state.duration,
                    totalCoins = state.totalCoins,
                    totalViewers = state.totalViewers,
                    onDoneClick = { navState = LiveNavState.Discovery }
                )
            }
        }
    }
}

// ----------------- 1. LIVE DISCOVERY SCREEN -----------------
@Composable
fun LiveDiscoveryScreen(
    viewModel: VibeViewModel,
    onStartLiveClick: () -> Unit,
    onJoinRoomClick: (String) -> Unit
) {
    val activeSessions by viewModel.activeLiveSessions.collectAsState()

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(PrimaryNeon)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VIBE LIVE",
                        color = White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Button(
                    onClick = onStartLiveClick,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp).testTag("start_live_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Mulai Live",
                        tint = White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mulai Live", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        containerColor = Color.Black
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Category Quick Row Filters
            val categories = listOf("Semua", "Sembang", "Gaming", "Musik", "Petualangan", "Kuliner", "Edukasi")
            var selectedCategory by remember { mutableStateOf("Semua") }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) PrimaryNeon else DarkSurface)
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = category,
                            color = if (isSelected) White else GrayText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val filteredSessions = if (selectedCategory == "Semua") {
                activeSessions
            } else {
                activeSessions.filter { it.category == selectedCategory }
            }

            if (filteredSessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LiveTv,
                            contentDescription = "No Live",
                            tint = GrayText.copy(alpha = 0.5f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Belum Ada Siaran Langsung",
                            color = White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Jadilah yang pertama memulai siaran langsung dan berinteraksi secara real-time!",
                            color = GrayText,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onStartLiveClick,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                        ) {
                            Text("Mulai Siaran Sekarang", color = White)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSessions) { session ->
                        LiveSessionGridItem(
                            session = session,
                            onClick = { onJoinRoomClick(session.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveSessionGridItem(
    session: LiveSessionEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clickable(onClick = onClick)
            .testTag("live_room_${session.id}"),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live cover background photo
            AsyncImage(
                model = session.thumbnail,
                contentDescription = session.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Dark vignette overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.4f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.8f)
                            )
                        )
                    )
            )

            // Top overlay layout: LIVE badge & Viewer counter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PrimaryNeon)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LIVE",
                        color = White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Viewer count badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "ViewersCount",
                            tint = White,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${session.viewersCount}",
                            color = White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom overlay layout: Host name & Title
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                // Host info row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    AsyncImage(
                        model = session.hostAvatarUrl,
                        contentDescription = session.hostUsername,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(1.dp, SecondaryNeon, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "@${session.hostUsername}",
                        color = White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Title
                Text(
                    text = session.title,
                    color = White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Category chip
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SecondaryNeon.copy(alpha = 0.3f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = session.category,
                        color = SecondaryNeon,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Helper LazyVerticalGrid since standard grid isn't always direct in some Compose libraries
@Composable
fun LazyVerticalGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyGridScope.() -> Unit
) {
    val scope = remember { LazyGridScopeImpl() }
    scope.content()
    val items = scope.items

    val columnsCount = when (columns) {
        is GridCells.Fixed -> columns.count
        else -> 2
    }

    val rows = (items.size + columnsCount - 1) / columnsCount

    LazyColumn(
        modifier = modifier,
        verticalArrangement = verticalArrangement
    ) {
        items(rows) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = horizontalArrangement
            ) {
                for (colIndex in 0 until columnsCount) {
                    val itemIndex = rowIndex * columnsCount + colIndex
                    if (itemIndex < items.size) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                        ) {
                            items[itemIndex]()
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

sealed class GridCells {
    data class Fixed(val count: Int) : GridCells()
}

class LazyGridScopeImpl : LazyGridScope {
    val items = mutableListOf<@Composable () -> Unit>()

    override fun items(count: Int, itemContent: @Composable (index: Int) -> Unit) {
        for (i in 0 until count) {
            items.add { itemContent(i) }
        }
    }
}

interface LazyGridScope {
    fun items(count: Int, itemContent: @Composable (index: Int) -> Unit)
}

fun <T> LazyGridScope.items(list: List<T>, itemContent: @Composable (item: T) -> Unit) {
    items(list.size) { index -> itemContent(list[index]) }
}


// ----------------- 2. START LIVE SETUP / CAMERA PREVIEW SCREEN -----------------
@Composable
fun StartLiveSetupScreen(
    viewModel: VibeViewModel,
    onBackClick: () -> Unit,
    onLiveStarted: (LiveSessionEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Sembang") }
    var isCommentsEnabled by remember { mutableStateOf(true) }
    var isFollowersOnly by remember { mutableStateOf(false) }

    // Camera State
    var isFrontCamera by remember { mutableStateOf(true) }
    var isFlashOn by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf("None") }
    var beautyLevel by remember { mutableStateOf(0.5f) }
    var isBgBlurActive by remember { mutableStateOf(false) }

    val categories = listOf("Sembang", "Gaming", "Musik", "Petualangan", "Kuliner", "Edukasi")
    val filters = listOf("None", "Vintage", "Cinematic", "Mono", "Cool", "Warm")

    // Dynamic rotation animation for switching camera
    val cameraRotation = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    // Preselected Mock thumbnails list
    val thumbnails = listOf(
        "https://images.unsplash.com/photo-1543269865-cbf427effbad?auto=format&fit=crop&w=800&q=80",
        "https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=800&q=80",
        "https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?auto=format&fit=crop&w=800&q=80"
    )
    var selectedThumbnailIndex by remember { mutableStateOf(0) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Fullscreen Active Simulated Viewfinder (uses Unsplash mock dynamically changed with filters)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Apply visual background blur if enabled
                }
                .blur(if (isBgBlurActive) 16.dp else 0.dp)
        ) {
            AsyncImage(
                model = if (isFrontCamera) {
                    "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=1000&q=80" // front
                } else {
                    "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=1000&q=80" // back
                },
                contentDescription = "Camera Viewfinder",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                colorFilter = getCameraColorFilter(activeFilter)
            )

            // Flash screen illumination simulation
            if (isFlashOn) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.15f))
                )
            }
        }

        // Setup Overlay controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
                .systemBarsPadding()
                .padding(16.dp)
        ) {
            // Top action buttons: Close, Flash, Switch Camera
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup", tint = White)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Flash Toggle
                    IconButton(
                        onClick = { isFlashOn = !isFlashOn },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isFlashOn) PrimaryNeon else Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash",
                            tint = if (isFlashOn) White else GrayText
                        )
                    }

                    // Switch Camera Front/Back
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                cameraRotation.animateTo(
                                    targetValue = cameraRotation.value + 180f,
                                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                                )
                            }
                            isFrontCamera = !isFrontCamera
                        },
                        modifier = Modifier
                            .graphicsLayer { rotationY = cameraRotation.value }
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlipCameraAndroid,
                            contentDescription = "Balik Kamera",
                            tint = White
                        )
                    }
                }
            }

            // Central Setup Info Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Large transparent background card for setup values
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Title Textfield
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 40) title = it },
                            placeholder = { Text("Tambahkan judul siaran langsung...", color = GrayText) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = White,
                                unfocusedTextColor = White,
                                focusedBorderColor = PrimaryNeon,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("live_title_input")
                        )

                        Text(
                            text = "${title.length}/40",
                            color = GrayText,
                            fontSize = 10.sp,
                            modifier = Modifier.align(Alignment.End)
                        )

                        Divider(color = Color.White.copy(alpha = 0.1f))

                        // Category Section
                        Text("Pilih Kategori:", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(categories) { category ->
                                val active = selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) SecondaryNeon else Color.White.copy(alpha = 0.1f))
                                        .clickable { selectedCategory = category }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = category,
                                        color = if (active) Color.Black else White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Divider(color = Color.White.copy(alpha = 0.1f))

                        // Cover Thumbnail preset selector
                        Text("Pilih Cover Thumbnail:", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            thumbnails.forEachIndexed { idx, url ->
                                val selected = selectedThumbnailIndex == idx
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (selected) 2.dp else 0.dp,
                                            color = if (selected) PrimaryNeon else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedThumbnailIndex = idx }
                                ) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Thumbnail template",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Camera Filter Chips Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Filter Kamera:", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(filters) { filter ->
                            val isSel = activeFilter == filter
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) PrimaryNeon else Color.Black.copy(alpha = 0.5f))
                                    .clickable { activeFilter = filter }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(filter, color = White, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Slider Beauty Effect & Blur Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isBgBlurActive) SecondaryNeon.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.5f))
                            .clickable { isBgBlurActive = !isBgBlurActive }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BlurOn,
                            contentDescription = "Bg Blur",
                            tint = if (isBgBlurActive) SecondaryNeon else White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Background Blur",
                            color = if (isBgBlurActive) SecondaryNeon else White,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(start = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = "Beauty Level",
                            tint = SecondaryNeon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Beauty: ", color = White, fontSize = 11.sp)
                        Slider(
                            value = beautyLevel,
                            onValueChange = { beautyLevel = it },
                            colors = SliderDefaults.colors(
                                thumbColor = SecondaryNeon,
                                activeTrackColor = SecondaryNeon
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Bottom Settings Toggles & Start Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    // Followers only toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { isFollowersOnly = !isFollowersOnly }
                    ) {
                        Checkbox(
                            checked = isFollowersOnly,
                            onCheckedChange = { isFollowersOnly = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryNeon)
                        )
                        Text("Pengikut Saja", color = White, fontSize = 12.sp)
                    }

                    // Comments Enabled toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { isCommentsEnabled = !isCommentsEnabled }
                    ) {
                        Checkbox(
                            checked = isCommentsEnabled,
                            onCheckedChange = { isCommentsEnabled = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryNeon)
                        )
                        Text("Aktifkan Komentar", color = White, fontSize = 12.sp)
                    }
                }

                // CTA Button Start Live!
                Button(
                    onClick = {
                        val finalTitle = title.ifBlank { "Ayo ngobrol santai bareng saya! 👋✨" }
                        viewModel.startLive(
                            title = finalTitle,
                            category = selectedCategory,
                            thumbnail = thumbnails[selectedThumbnailIndex],
                            streamUrl = "", // generated inside repo
                            isCommentsEnabled = isCommentsEnabled,
                            isFollowersOnly = isFollowersOnly,
                            onComplete = { onLiveStarted(it) }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_live_submit"),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text(
                        text = "MULAI SIARAN LANGSUNG",
                        color = White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}


// ----------------- 3. LIVE ROOM SCREEN -----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRoomScreen(
    viewModel: VibeViewModel,
    sessionId: String,
    isHost: Boolean,
    onCloseClick: () -> Unit
) {
    val session by viewModel.activeLiveSession.collectAsState()
    val comments by viewModel.liveComments.collectAsState()
    val viewers by viewModel.liveViewers.collectAsState()
    val viewerCount by viewModel.liveViewerCount.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var messageText by remember { mutableStateOf("") }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showHostControls by remember { mutableStateOf(false) }

    // Multi-guest split-screen guest ID state
    var joinedGuestUser by remember { mutableStateOf<UserEntity?>(null) }

    // Dynamic heart state list for float animation
    var floatingHearts by remember { mutableStateOf<List<FloatingHeart>>(emptyList()) }
    var heartCount by remember { mutableStateOf(0) }

    // Animated gift popups state
    var activeGiftAnim by remember { mutableStateOf<ActiveGiftAnimation?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Smooth scroll chat on new message
    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            listState.animateScrollToItem(comments.size - 1)
        }
    }

    // Auto-reply simulation for interactive experience in viewer/host rooms
    LaunchedEffect(sessionId) {
        delay(6000)
        // Add random bot comment to simulate real-time chat activity!
        val usersPool = listOf("cheffy_kurniawan", "bobisadventure", "aurakartika", "gemini_coder", "indotraveler")
        val commentPool = listOf(
            "Keren banget siarannya kak! 🔥",
            "Mabar yuk mabar!",
            "Semangat terus siarannya kak, sukses selalu! 🙌✨",
            "Sapa aku dong kak!",
            "Wah lancar jaya ya koneksinya hari ini.",
            "Bagi kado donngg"
        )
        while (true) {
            delay(Random.nextLong(7000, 15000))
            if (session?.status == "ACTIVE") {
                val randUser = usersPool.random()
                val randMsg = commentPool.random()
                viewModel.postLiveComment(sessionId, "[$randUser]: $randMsg")
            }
        }
    }

    // Double-tap or tap to like trigger
    val handleDoubleTapLike = {
        heartCount++
        val colors = listOf(Color.Red, PrimaryNeon, SecondaryNeon, AccentBlue, AccentPurple, Color.Yellow)
        val newHeart = FloatingHeart(
            id = heartCount,
            color = colors.random(),
            xOffset = Random.nextFloat() * 120f - 60f,
            size = Random.nextInt(20, 36)
        )
        floatingHearts = floatingHearts + newHeart

        // Increment likes dynamically in room
        coroutineScope.launch {
            session?.let { s ->
                viewModel.updateLiveFilters(sessionId, s.activeFilters) // update session status just to notify changes
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { handleDoubleTapLike() }
                )
            }
    ) {
        // Fullscreen simulated live video stream
        Box(modifier = Modifier.fillMaxSize()) {
            // Split screen logic
            if (joinedGuestUser != null) {
                // Dual split screens
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Stream: Host View
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        StreamBackground(session = session, isHost = isHost)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Host: @${session?.hostUsername}", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Divider line
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(SecondaryNeon))

                    // Bottom Stream: Guest View
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(
                            model = joinedGuestUser!!.avatarUrl,
                            contentDescription = "Guest View",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Live Audio bar simulation
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = Random.nextInt(5, 20).dp)
                                        .background(SecondaryNeon)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Tamu: @${joinedGuestUser!!.username}", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Full screen solo stream
                StreamBackground(session = session, isHost = isHost)
            }

            // Translucent screen ambient glow overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.6f)
                            )
                        )
                    )
            )
        }

        // Live stream overlay layout: status, participants, close button, chat feed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP HEADER ROW (Host details, audience counter, closing action)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Host profile info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    AsyncImage(
                        model = session?.hostAvatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                        contentDescription = "Host Profile",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .border(1.dp, PrimaryNeon, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.widthIn(max = 80.dp)) {
                        Text(
                            text = session?.hostDisplayName ?: "Host",
                            color = White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${session?.likesCount ?: 0} Suka",
                            color = GrayText,
                            fontSize = 9.sp
                        )
                    }

                    if (!isHost) {
                        Spacer(modifier = Modifier.width(6.dp))
                        // Mini follow button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryNeon)
                                .clickable {
                                    session?.let { viewModel.postLiveComment(sessionId, "mulai mengikuti Host!") }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Ikuti", color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Active audience row: small viewer circles & aggregate audience count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Mini audience avatars
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-6).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        viewers.take(3).forEach { viewer ->
                            AsyncImage(
                                model = viewer.avatarUrl,
                                contentDescription = viewer.username,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, White, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    // Viewer Count Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, contentDescription = "Views", tint = White, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "$viewerCount", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Close live button
                    IconButton(
                        onClick = onCloseClick,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Keluar Live", tint = White)
                    }
                }
            }

            // Network Quality & Bitrate monitoring indicator (overlay side banner)
            Box(
                modifier = Modifier
                    .align(Alignment.Start)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.Green))
                    Text("HD • 2400 kbps • Latency: 18ms", color = White, fontSize = 9.sp)
                }
            }

            // 2. MIDDLE VIEW (Active Gifting & split screen multi-guest invitations)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                // Interactive split screen Guest Request Banner if Host is solo
                if (isHost && joinedGuestUser == null) {
                    Card(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .width(220.dp)
                            .clickable {
                                // Simulate inviting Bobi dynamically as a guest
                                coroutineScope.launch {
                                    val bobiUser = viewModel.allUsers.value.find { it.id == "user_bobi" }
                                    joinedGuestUser = bobiUser
                                    viewModel.postLiveComment(sessionId, "mengundang @bobisadventure bergabung ke siaran langsung split-screen!")
                                }
                            },
                        colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.8f)),
                        border = BorderStroke(1.dp, SecondaryNeon.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = "Guest", tint = SecondaryNeon, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Multi-Guest Live", color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Undang Bobi Jajaki ke Split-Screen", color = SecondaryNeon, fontSize = 9.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // High-Tier Active Gift Screen animation overlay
                ActiveGiftBanner(giftAnim = activeGiftAnim)
            }

            // 3. BOTTOM VIEW (Transparent Chat overlay scroll & Input actions row)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Transparent commentary list
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(comments) { comment ->
                            LiveCommentRow(
                                comment = comment,
                                isHost = isHost,
                                onDeleteClick = { viewModel.deleteLiveComment(comment.id) },
                                onPinClick = { viewModel.pinLiveComment(comment, !comment.isPinned) }
                            )
                        }
                    }
                }

                // Input commentary row & virtual gifting toolbar buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val keyboardController = LocalSoftwareKeyboardController.current

                    // Chat field input
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("Tulis komentar...", color = White.copy(alpha = 0.6f), fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("live_chat_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = White,
                            unfocusedTextColor = White,
                            focusedContainerColor = Color.Black.copy(alpha = 0.5f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.5f),
                            focusedBorderColor = SecondaryNeon,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                        ),
                        shape = RoundedCornerShape(22.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (messageText.isNotBlank()) {
                                // Standard censorship filter: babi/anjing/bodoh replaced with ***
                                val cleanMessage = messageText
                                    .replace("anjing", "***", ignoreCase = true)
                                    .replace("babi", "***", ignoreCase = true)
                                    .replace("bodoh", "***", ignoreCase = true)

                                viewModel.postLiveComment(sessionId, cleanMessage)
                                messageText = ""
                                keyboardController?.hide()
                            }
                        })
                    )

                    // Emoji quick launcher reactions
                    IconButton(
                        onClick = {
                            messageText += "😍"
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Text("😍", fontSize = 16.sp)
                    }

                    IconButton(
                        onClick = {
                            messageText += "🔥"
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Text("🔥", fontSize = 16.sp)
                    }

                    // Host Controls OR Gifting Shop Trigger
                    if (isHost) {
                        IconButton(
                            onClick = { showHostControls = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SecondaryNeon)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Host Control Panel", tint = Color.Black)
                        }
                    } else {
                        IconButton(
                            onClick = { showGiftSheet = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(PrimaryNeon)
                                .testTag("gift_shop_trigger")
                        ) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = "Gift Box", tint = White)
                        }
                    }
                }
            }
        }

        // Rising floating hearts animation layout canvas
        FloatingHeartsOverlay(hearts = floatingHearts)

        // 4. GIFTING BOTTOM SHEET DIALOG
        if (showGiftSheet) {
            ModalBottomSheet(
                onDismissRequest = { showGiftSheet = false },
                containerColor = DarkSurface,
                contentColor = White
            ) {
                VirtualGiftShopContent(
                    currentUser = currentUser,
                    onGiftSent = { type, cost ->
                        session?.let { s ->
                            viewModel.sendLiveGift(
                                liveId = sessionId,
                                receiverId = s.hostId,
                                giftType = type,
                                value = cost,
                                onSuccess = {
                                    showGiftSheet = false
                                    // Trigger animations
                                    activeGiftAnim = ActiveGiftAnimation(
                                        sender = currentUser?.displayName ?: "Seseorang",
                                        giftType = type,
                                        id = System.currentTimeMillis()
                                    )
                                    // Clear animations banner after 4 seconds
                                    coroutineScope.launch {
                                        delay(4000)
                                        activeGiftAnim = null
                                    }
                                },
                                onError = { errorMsg ->
                                    // Handle no coins error
                                }
                            )
                        }
                    }
                )
            }
        }

        // 5. HOST CONTROLS DASHBOARD PANEL
        if (showHostControls && isHost) {
            ModalBottomSheet(
                onDismissRequest = { showHostControls = false },
                containerColor = DarkSurface,
                contentColor = White
            ) {
                HostControlsDashboardContent(
                    session = session,
                    guestUser = joinedGuestUser,
                    onToggleMic = { viewModel.toggleMic(sessionId) },
                    onToggleCamera = { viewModel.toggleCamera(sessionId) },
                    onKickGuest = {
                        viewModel.postLiveComment(sessionId, "@${joinedGuestUser?.username} dikeluarkan dari split-screen.")
                        joinedGuestUser = null
                    },
                    onFilterChange = { filter ->
                        viewModel.updateLiveFilters(sessionId, filter)
                    }
                )
            }
        }
    }
}

@Composable
fun StreamBackground(session: LiveSessionEntity?, isHost: Boolean) {
    if (isHost) {
        // If Host, display the simulated viewfinder camera
        AsyncImage(
            model = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=1000&q=80",
            contentDescription = "My Camera Live",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            colorFilter = getCameraColorFilter(session?.activeFilters)
        )
    } else {
        // If Viewer, show host's Unsplash video placeholder with live movement effects
        AsyncImage(
            model = session?.thumbnail ?: "https://images.unsplash.com/photo-1543269865-cbf427effbad?auto=format&fit=crop&w=1000&q=80",
            contentDescription = "Streamer Cam Live",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            colorFilter = getCameraColorFilter(session?.activeFilters)
        )
    }

    // Cam freeze / Mute pause layout
    if (session?.isCameraEnabled == false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.VideocamOff, contentDescription = "Cam Off", tint = GrayText, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("Kamera Dinonaktifkan Oleh Host", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ----------------- LIVE COMMENT ROW WITH PIN AND DELETES -----------------
@Composable
fun LiveCommentRow(
    comment: LiveCommentEntity,
    isHost: Boolean,
    onDeleteClick: () -> Unit,
    onPinClick: () -> Unit
) {
    var showOptions by remember { mutableStateOf(false) }

    val containerBg = if (comment.isPinned) {
        SecondaryNeon.copy(alpha = 0.25f)
    } else {
        Color.Black.copy(alpha = 0.35f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(containerBg)
            .clickable { showOptions = !showOptions }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Pinned Icon Indicator
                    if (comment.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = SecondaryNeon,
                            modifier = Modifier
                                .size(12.dp)
                                .rotate(45f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    // Avatar
                    AsyncImage(
                        model = comment.userAvatarUrl,
                        contentDescription = comment.username,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    // Username with custom badge
                    Text(
                        text = comment.username,
                        color = if (comment.isModerator) SecondaryNeon else PrimaryNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (comment.isModerator) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(2.dp))
                                .background(SecondaryNeon.copy(alpha = 0.2f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text("MOD", color = SecondaryNeon, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Comment text
            Text(
                text = comment.message,
                color = White,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 24.dp)
            )

            // Moderation drawer overlay when clicked
            if (showOptions && isHost) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (comment.isPinned) "Lepas Sematan" else "Sematkan Komentar",
                        color = SecondaryNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            onPinClick()
                            showOptions = false
                        }
                    )

                    Text(
                        text = "Hapus Komentar",
                        color = PrimaryNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            onDeleteClick()
                            showOptions = false
                        }
                    )
                }
            }
        }
    }
}

// ----------------- FLOATING GIFT BANNER ON SCREEN -----------------
@Composable
fun ActiveGiftBanner(giftAnim: ActiveGiftAnimation?) {
    AnimatedVisibility(
        visible = giftAnim != null,
        enter = slideInHorizontally(animationSpec = tween(300)) + fadeIn(),
        exit = slideOutHorizontally(animationSpec = tween(300)) + fadeOut()
    ) {
        if (giftAnim != null) {
            val emoji = when (giftAnim.giftType) {
                "ROSE" -> "🌹"
                "COFFEE" -> "☕"
                "CROWN" -> "👑"
                "SPORTS_CAR" -> "🏎️"
                "YACHT" -> "🚢"
                else -> "🎁"
            }

            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                PrimaryNeon.copy(alpha = 0.85f),
                                SecondaryNeon.copy(alpha = 0.85f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(White, Color.Transparent)),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 16.sp)
                    }

                    Column {
                        Text(
                            text = giftAnim.sender,
                            color = White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mengirim Hadiah ${giftAnim.giftType}!",
                            color = Color.Yellow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

data class ActiveGiftAnimation(val sender: String, val giftType: String, val id: Long)


// ----------------- 4. VIRTUAL GIFT SHOP SHEET CONTENT -----------------
@Composable
fun VirtualGiftShopContent(
    currentUser: UserEntity?,
    onGiftSent: (String, Int) -> Unit
) {
    val gifts = listOf(
        Triple("ROSE", "Mawar", 1),
        Triple("COFFEE", "Kopi", 5),
        Triple("CROWN", "Mahkota", 99),
        Triple("SPORTS_CAR", "Mobil Sport", 299),
        Triple("YACHT", "Kapal Pesiar", 999)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Coin status header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kirim Hadiah Virtual",
                color = White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MonetizationOn,
                    contentDescription = "Koin",
                    tint = Color.Yellow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${currentUser?.coins ?: 1000} Koin",
                    color = Color.Yellow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Divider(color = Color.White.copy(alpha = 0.1f))

        // Grid selection layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            gifts.forEach { (type, name, cost) ->
                val emoji = when (type) {
                    "ROSE" -> "🌹"
                    "COFFEE" -> "☕"
                    "CROWN" -> "👑"
                    "SPORTS_CAR" -> "🏎️"
                    "YACHT" -> "🚢"
                    else -> "🎁"
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onGiftSent(type, cost) }
                        .padding(8.dp)
                        .testTag("gift_item_$type")
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = name, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = "Cost",
                            tint = Color.Yellow,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(text = "$cost", color = Color.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}


// ----------------- 5. HOST CONTROLS BOTTOM SHEET CONTENT -----------------
@Composable
fun HostControlsDashboardContent(
    session: LiveSessionEntity?,
    guestUser: UserEntity?,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onKickGuest: () -> Unit,
    onFilterChange: (String) -> Unit
) {
    val filters = listOf("None", "Vintage", "Cinematic", "Mono", "Cool", "Warm")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Host Control Panel",
            color = White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Divider(color = Color.White.copy(alpha = 0.1f))

        // Hardware hardware controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            // Mic toggle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(onClick = onToggleMic)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (session?.isMicEnabled == true) SecondaryNeon else Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session?.isMicEnabled == true) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = "Mic",
                        tint = if (session?.isMicEnabled == true) Color.Black else White
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = if (session?.isMicEnabled == true) "Mute Mic" else "Unmute", color = White, fontSize = 11.sp)
            }

            // Camera toggle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(onClick = onToggleCamera)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (session?.isCameraEnabled == true) SecondaryNeon else Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session?.isCameraEnabled == true) Icons.Default.Videocam else Icons.Default.VideocamOff,
                        contentDescription = "Kamera",
                        tint = if (session?.isCameraEnabled == true) Color.Black else White
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = if (session?.isCameraEnabled == true) "Matikan Kamera" else "Aktifkan", color = White, fontSize = 11.sp)
            }

            // Guest status kick
            if (guestUser != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(onClick = onKickGuest)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryNeon),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PersonRemove, contentDescription = "Kick Guest", tint = White)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Keluarkan Tamu", color = White, fontSize = 11.sp)
                }
            }
        }

        Divider(color = Color.White.copy(alpha = 0.1f))

        // Change filter dynamically
        Text("Ubah Filter Siaran Real-Time:", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(filters) { filter ->
                val active = session?.activeFilters == filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) PrimaryNeon else Color.White.copy(alpha = 0.1f))
                        .clickable { onFilterChange(filter) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = filter, color = White, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}


// ----------------- FLOATING HEARTS ANIMATION CANVA OVERLAY -----------------
@Composable
fun FloatingHeartsOverlay(hearts: List<FloatingHeart>) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {}
    ) {
        hearts.forEach { heart ->
            key(heart.id) {
                HeartRiseAnimationItem(heart = heart)
            }
        }
    }
}

@Composable
fun HeartRiseAnimationItem(heart: FloatingHeart) {
    val infiniteTransition = rememberInfiniteTransition()

    // Sway offset
    val sway by infiniteTransition.animateFloat(
        initialValue = -15f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Vertical transition up
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(3000, easing = LinearEasing)
        )
    }

    if (animProgress.value < 1f) {
        val yOffset = 800f - (animProgress.value * 800f)
        val alphaVal = 1f - animProgress.value

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(
                        x = (-30).dp + heart.xOffset.dp + sway.dp,
                        y = (-80).dp - yOffset.dp
                    )
                    .graphicsLayer {
                        alpha = alphaVal
                        scaleX = 0.5f + (animProgress.value * 1.2f)
                        scaleY = 0.5f + (animProgress.value * 1.2f)
                    }
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Heart",
                    tint = heart.color,
                    modifier = Modifier.size(heart.size.dp)
                )
            }
        }
    }
}

data class FloatingHeart(val id: Int, val color: Color, val xOffset: Float, val size: Int)


// ----------------- 6. LIVE HISTORY SCREEN -----------------
@Composable
fun LiveHistoryScreen(
    viewModel: VibeViewModel,
    title: String,
    duration: String,
    totalCoins: Int,
    totalViewers: Int,
    onDoneClick: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var hashtagText by remember { mutableStateOf("#livelog #vibes") }
    var recordingSaved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Success header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SecondaryNeon.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Selesai", tint = SecondaryNeon, modifier = Modifier.size(36.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Siaran Langsung Berakhir", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Berikut adalah rangkuman performa live Anda:", color = GrayText, fontSize = 12.sp)
        }

        // Stats card layout
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(text = title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)

                Divider(color = Color.White.copy(alpha = 0.05f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("Durasi Live", color = GrayText, fontSize = 11.sp)
                        Text(duration, color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("Total Penonton", color = GrayText, fontSize = 11.sp)
                        Text("$totalViewers", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("Koin Diperoleh", color = GrayText, fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = "Koin", tint = Color.Yellow, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("$totalCoins", color = Color.Yellow, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Recording save option / Conversion to short video
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkSurface)
                .padding(16.dp)
        ) {
            if (recordingSaved) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Saved", tint = SecondaryNeon, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rekaman live telah disimpan & diupload ke Profil Anda!", color = SecondaryNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Simpan Rekaman Sebagai Video Pendek:", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = hashtagText,
                        onValueChange = { hashtagText = it },
                        placeholder = { Text("Tambahkan hashtag...", color = GrayText) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = White,
                            unfocusedTextColor = White,
                            focusedBorderColor = SecondaryNeon,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 1
                    )

                    Button(
                        onClick = {
                            // Convert recording live session, upload automatically to profile feed
                            coroutineScope.launch {
                                val videoId = "vid_" + UUID.randomUUID().toString().take(6)
                                val userMe = viewModel.currentUser.value
                                val video = VideoEntity(
                                    id = videoId,
                                    userId = userMe?.id ?: "user_me",
                                    username = userMe?.username ?: "vibes_creator",
                                    userAvatarUrl = userMe?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                                    title = "$title (Rekaman Live) • $hashtagText",
                                    musicTitle = "Rekaman Suara Live Asli",
                                    videoUrl = "https://assets.mixkit.co/videos/preview/mixkit-morning-fog-over-the-mountains-and-trees-42614-large.mp4",
                                    thumbnailUrl = "https://images.unsplash.com/photo-1543269865-cbf427effbad?auto=format&fit=crop&w=800&q=80",
                                    likesCount = 0,
                                    commentsCount = 0,
                                    sharesCount = 0,
                                    hashtags = hashtagText.replace("#", "").replace(" ", ",")
                                )
                                viewModel.insertVideo(video)
                                recordingSaved = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryNeon),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Upload Rekaman Live ke Feed", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Done Done CTA Button
        Button(
            onClick = onDoneClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("KEMBALI KE BERANDA", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
