package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CommentEntity
import com.example.data.VideoEntity
import com.example.ui.VibeViewModel
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: VibeViewModel,
    onCreatorClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val videos by viewModel.videosFeed.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val pagerState = rememberPagerState(pageCount = { videos.size })
    val coroutineScope = rememberCoroutineScope()
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var activeVideoForReport by remember { mutableStateOf<VideoEntity?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    var activeFeedTab by remember { mutableStateOf("Untuk Anda") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (activeFeedTab == "LIVE") {
            LiveTabsSection(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refreshVideosFeed() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (videos.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryNeon)
                    }
                } else {
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val video = videos[page]
                        VideoPlayerItem(
                            video = video,
                            onLikeToggle = { viewModel.toggleLikeVideo(video.id) },
                            onSaveToggle = { viewModel.toggleSaveVideo(video.id) },
                            onCommentsClick = {
                                viewModel.setActiveVideoForComments(video.id)
                                showCommentsSheet = true
                            },
                            onShareClick = {
                                showShareDialog = true
                            },
                            onCreatorClick = { onCreatorClick(video.userId) },
                            onFollowToggle = { viewModel.toggleFollow(video.userId) },
                            onReportClick = {
                                activeVideoForReport = video
                                showReportDialog = true
                            }
                        )
                    }
                }
            }
        }

        // Top bar overlays: "LIVE" & "Following" & "For You"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIVE",
                color = if (activeFeedTab == "LIVE") White else White.copy(alpha = 0.6f),
                fontSize = 17.sp,
                fontWeight = if (activeFeedTab == "LIVE") FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .clickable { activeFeedTab = "LIVE" }
                    .padding(horizontal = 12.dp)
                    .testTag("feed_tab_live")
            )
            Divider(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp),
                color = White.copy(alpha = 0.3f)
            )
            Text(
                text = "Mengikuti",
                color = if (activeFeedTab == "Mengikuti") White else White.copy(alpha = 0.6f),
                fontSize = 17.sp,
                fontWeight = if (activeFeedTab == "Mengikuti") FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .clickable { activeFeedTab = "Mengikuti" }
                    .padding(horizontal = 12.dp)
                    .testTag("feed_tab_following")
            )
            Divider(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp),
                color = White.copy(alpha = 0.3f)
            )
            Text(
                text = "Untuk Anda",
                color = if (activeFeedTab == "Untuk Anda") White else White.copy(alpha = 0.6f),
                fontSize = 17.sp,
                fontWeight = if (activeFeedTab == "Untuk Anda") FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .clickable { activeFeedTab = "Untuk Anda" }
                    .padding(horizontal = 12.dp)
                    .testTag("feed_tab_foryou")
            )
        }

        // Comments Bottom Sheet
        if (showCommentsSheet) {
            val comments by viewModel.activeComments.collectAsState()
            ModalBottomSheet(
                onDismissRequest = { showCommentsSheet = false },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                CommentSheetContent(
                    comments = comments,
                    onPostComment = { text ->
                        viewModel.postComment(text)
                    },
                    onLikeComment = { id ->
                        viewModel.toggleLikeComment(id)
                    }
                )
            }
        }

        // Quick Share Dialog
        if (showShareDialog) {
            ShareDialog(
                onDismiss = { showShareDialog = false }
            )
        }

        // Report Dialog
        if (showReportDialog && activeVideoForReport != null) {
            var reasonText by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showReportDialog = false },
                title = { Text("Laporkan Video", color = Color.White) },
                text = {
                    Column {
                        Text("Pilih atau ketik alasan melaporkan video ini:", color = Color.Gray, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = reasonText,
                            onValueChange = { reasonText = it },
                            label = { Text("Alasan Pelanggaran") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryNeon,
                                unfocusedBorderColor = Color.Gray,
                                focusedLabelColor = PrimaryNeon,
                                unfocusedLabelColor = Color.Gray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.reportVideo(
                                videoId = activeVideoForReport!!.id,
                                title = activeVideoForReport!!.title,
                                reason = if (reasonText.isEmpty()) "Pelanggaran Konten" else reasonText
                            )
                            showReportDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                    ) {
                        Text("Kirim Laporan", color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReportDialog = false }) {
                        Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                textContentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun VideoPlayerItem(
    video: VideoEntity,
    onLikeToggle: () -> Unit,
    onSaveToggle: () -> Unit,
    onCommentsClick: () -> Unit,
    onShareClick: () -> Unit,
    onCreatorClick: () -> Unit,
    onFollowToggle: () -> Unit,
    onReportClick: () -> Unit
) {
    var showHeartAnimation by remember { mutableStateOf(false) }
    var heartOffset by remember { mutableStateOf(Pair(0f, 0f)) }
    val coroutineScope = rememberCoroutineScope()

    // Disk rotating animation
    val infiniteTransition = rememberInfiniteTransition(label = "disk")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disk"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        heartOffset = Pair(offset.x, offset.y)
                        showHeartAnimation = true
                        onLikeToggle()
                        coroutineScope.launch {
                            delay(800)
                            showHeartAnimation = false
                        }
                    },
                    onTap = {
                        // Play/pause simulation
                    }
                )
            }
    ) {
        // High quality full-cover aesthetic landscape or scene image as background
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = "Video Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Smooth dark vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.4f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Video Creator Details & Music bottom-left info
        Column(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 90.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { onCreatorClick() }
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "@${video.username}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Text(
                text = video.title,
                color = Color.White,
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Music",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = video.musicTitle,
                    color = Color.White,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // TikTok-style Side action controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile icon with Follow badge
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clickable { onCreatorClick() },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(1.5.dp)
                ) {
                    AsyncImage(
                        model = video.userAvatarUrl,
                        contentDescription = "Profile",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Box(
                    modifier = Modifier
                        .offset(y = 6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(PrimaryNeon)
                        .clickable { onFollowToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Follow",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Like Action
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onLikeToggle() }
                    .testTag("like_button")
            ) {
                Icon(
                    imageVector = if (video.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (video.isLiked) PrimaryNeon else Color.White,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = formatCount(video.likesCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Comments Action
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onCommentsClick() }
                    .testTag("comments_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Comment,
                    contentDescription = "Comments",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = formatCount(video.commentsCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Save Action
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onSaveToggle() }
            ) {
                Icon(
                    imageVector = if (video.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (video.isSaved) SecondaryNeon else Color.White,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Simpan",
                    color = Color.White,
                    fontSize = 11.sp
                )
            }

            // Share Action
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onShareClick() }
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = formatCount(video.sharesCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Report Action
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onReportClick() }
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Laporkan",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Lapor",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp
                )
            }

            // Spinning Vinyl Record Disk
            Box(
                modifier = Modifier
                    .size(45.dp)
                    .graphicsLayer(rotationZ = rotationAngle)
                    .clip(CircleShape)
                    .background(Color.DarkGray)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = video.userAvatarUrl,
                    contentDescription = "Disk Cover",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // Flying heart animation on double tap
        AnimatedVisibility(
            visible = showHeartAnimation,
            enter = scaleIn(initialScale = 0.3f) + fadeIn(),
            exit = scaleOut(targetScale = 1.5f) + fadeOut()
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Double Tap Heart",
                    tint = PrimaryNeon,
                    modifier = Modifier
                        .offset(
                            x = (heartOffset.first / LocalContext.current.resources.displayMetrics.density).dp - 40.dp,
                            y = (heartOffset.second / LocalContext.current.resources.displayMetrics.density).dp - 40.dp
                        )
                        .size(80.dp)
                )
            }
        }
    }
}

@Composable
fun CommentSheetContent(
    comments: List<CommentEntity>,
    onPostComment: (String) -> Unit,
    onLikeComment: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.7f)
            .padding(16.dp)
    ) {
        Text(
            text = "${comments.size} Komentar",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 16.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(comments) { comment ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = comment.userAvatarUrl,
                        contentDescription = comment.username,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${comment.username}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = comment.text,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Balas",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                modifier = Modifier.clickable { }
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (comment.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like Comment",
                            tint = if (comment.isLiked) PrimaryNeon else Color.Gray,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onLikeComment(comment.id) }
                        )
                        Text(
                            text = comment.likesCount.toString(),
                            fontSize = 10.sp,
                            color = if (comment.isLiked) PrimaryNeon else Color.Gray
                        )
                    }
                }
            }
        }

        Divider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 8.dp))

        // Comment Input Row with Mentions and Emoji Support
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Tambahkan komentar...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = PrimaryNeon,
                    unfocusedBorderColor = Color.Transparent
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f),
                trailingIcon = {
                    IconButton(onClick = { text += "🔥" }) {
                        Text("🔥")
                    }
                }
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PrimaryNeon)
                    .clickable {
                        if (text.isNotEmpty()) {
                            onPostComment(text)
                            text = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ShareDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bagikan ke Teman", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Pilih media sosial atau salin tautan video:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ShareOptionItem(icon = Icons.Default.Message, label = "WhatsApp")
                    ShareOptionItem(icon = Icons.Default.Link, label = "Salin Link")
                    ShareOptionItem(icon = Icons.Default.Email, label = "Email")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = PrimaryNeon)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
fun ShareOptionItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.DarkGray),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = Color.LightGray, fontSize = 11.sp)
    }
}

fun formatCount(count: Int): String {
    return if (count >= 1000) {
        String.format("%.1fk", count / 1000f)
    } else {
        count.toString()
    }
}
