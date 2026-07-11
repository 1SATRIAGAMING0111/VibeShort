package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.UserEntity
import com.example.data.VideoEntity
import com.example.ui.VibeViewModel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GrayBorder
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: VibeViewModel,
    userId: String,
    onAdminClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    onNavigateToChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isMe = (userId == currentUser?.id)

    val allUsers by viewModel.allUsers.collectAsState()
    val allVideos by viewModel.videosFeed.collectAsState()

    // Find the profile details
    val user = allUsers.find { it.id == userId }
    val myVideos = allVideos.filter { it.userId == userId }
    val likedVideos = allVideos.filter { it.isLiked }
    val savedVideos = allVideos.filter { it.isSaved }

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(Icons.Outlined.GridOn, Icons.Outlined.FavoriteBorder, Icons.Outlined.BookmarkBorder)

    var showEditDialog by remember { mutableStateOf(false) }
    var showTopUpDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        if (user == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryNeon)
            }
        } else {
            // Profile top status bars and menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMe) {
                    IconButton(onClick = onAdminClick) {
                        Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = "Admin Panel", tint = SecondaryNeon)
                    }
                } else {
                    IconButton(onClick = { onBackClick?.invoke() }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Kembali", tint = White)
                    }
                }

                Text(
                    text = "@${user.username}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                if (isMe) {
                    IconButton(onClick = onLogoutClick) {
                        Icon(imageVector = Icons.Default.Logout, contentDescription = "Logout", tint = PrimaryNeon)
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Scrollable Profile contents
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large Avatar
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = user.avatarUrl,
                    contentDescription = user.displayName,
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .then(
                            if (isMe) Modifier.clickable { showEditDialog = true }
                            else Modifier
                        ),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Display Name
                Text(
                    text = user.displayName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = White
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Follow / Followers / Likes Stats Counts
                Row(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStatItem(count = user.followingCount.toString(), label = "Mengikuti")
                    ProfileStatItem(count = formatProfileCount(user.followersCount), label = "Pengikut")
                    ProfileStatItem(count = formatProfileCount(user.totalLikes), label = "Suka")
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bio
                Text(
                    text = user.bio.ifEmpty { "Belum ada bio." },
                    fontSize = 13.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Wallet Card Row
                if (isMe) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(horizontal = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Wallet,
                                        contentDescription = "Wallet",
                                        tint = SecondaryNeon,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Dompet Kreator",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Gray
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = "🪙", fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${user.coins} Koin",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = White
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = "💎", fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${user.earnings} Berlian",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryNeon
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { showTopUpDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SecondaryNeon),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Coins",
                                    tint = DarkBg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Isi Ulang",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkBg
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isMe) {
                    // Edit Profile Button
                    Button(
                        onClick = { showEditDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(38.dp)
                            .testTag("edit_profile_button")
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit Profile", tint = White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Profil", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.85f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Follow/Unfollow Button
                        Button(
                            onClick = { viewModel.toggleFollow(user.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (user.isFollowing) DarkSurface else PrimaryNeon
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("follow_creator_button")
                        ) {
                            Text(
                                text = if (user.isFollowing) "Mengikuti" else "Ikuti",
                                color = White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Send Message Button
                        Button(
                            onClick = {
                                viewModel.setActiveChatUser(user.id)
                                onNavigateToChat?.invoke()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("message_creator_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Message,
                                contentDescription = "Kirim Pesan",
                                tint = White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pesan",
                                color = White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = DarkBg,
                    contentColor = White,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = White
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, icon ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "Tab $index",
                                    tint = if (selectedTab == index) White else Color.Gray,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        )
                    }
                }

                // Grid contents switching
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp, end = 4.dp)
                ) {
                    val activeGridVideos = when (selectedTab) {
                        0 -> myVideos
                        1 -> likedVideos
                        else -> savedVideos
                    }

                    if (activeGridVideos.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Belum ada video di tab ini.", color = Color.Gray, fontSize = 13.sp)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(activeGridVideos) { video ->
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(0.75f)
                                        .background(Color.DarkGray)
                                ) {
                                    AsyncImage(
                                        model = video.thumbnailUrl,
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Views", tint = White, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(text = formatProfileCount(video.likesCount), color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Up Dialog
        if (showTopUpDialog) {
            TopUpDialog(
                onDismiss = { showTopUpDialog = false },
                onTopUp = { amount ->
                    viewModel.topUpCoins(amount)
                }
            )
        }

        // Edit Profile Dialog Form
        if (showEditDialog && user != null) {
            var inputUsername by remember { mutableStateOf(user.username) }
            var inputDisplayName by remember { mutableStateOf(user.displayName) }
            var inputBio by remember { mutableStateOf(user.bio) }
            var inputAvatarUrl by remember { mutableStateOf(user.avatarUrl) }

            AlertDialog(
                onDismissRequest = { showEditDialog = false },
                title = { Text("Edit Profil VibeShort", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = inputDisplayName,
                            onValueChange = { inputDisplayName = it },
                            label = { Text("Nama Tampilan") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = PrimaryNeon,
                                unfocusedBorderColor = GrayBorder,
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = inputUsername,
                            onValueChange = { inputUsername = it },
                            label = { Text("Username") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = PrimaryNeon,
                                unfocusedBorderColor = GrayBorder,
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = inputBio,
                            onValueChange = { inputBio = it },
                            label = { Text("Bio") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = PrimaryNeon,
                                unfocusedBorderColor = GrayBorder,
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )

                        OutlinedTextField(
                            value = inputAvatarUrl,
                            onValueChange = { inputAvatarUrl = it },
                            label = { Text("Foto Profil URL") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = PrimaryNeon,
                                unfocusedBorderColor = GrayBorder,
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateProfile(
                                username = inputUsername,
                                displayName = inputDisplayName,
                                bio = inputBio,
                                avatarUrl = inputAvatarUrl
                            )
                            showEditDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                    ) {
                        Text("Simpan Perubahan", color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditDialog = false }) {
                        Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
fun ProfileStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = White
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.Gray
        )
    }
}

fun formatProfileCount(count: Int): String {
    return if (count >= 1000000) {
        String.format("%.1fM", count / 1000000f)
    } else if (count >= 1000) {
        String.format("%.1fK", count / 1000f)
    } else {
        count.toString()
    }
}

@Composable
fun TopUpDialog(
    onDismiss: () -> Unit,
    onTopUp: (Int) -> Unit
) {
    var selectedPack by remember { mutableStateOf(100) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val packs = listOf(
        Triple(100, "Rp 15.000", "🪙 Saku Hemat"),
        Triple(500, "Rp 75.000", "🪙 Paket Populer"),
        Triple(1000, "Rp 150.000", "🪙 Sultan Pack")
    )

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = {
            Text(
                text = "Isi Ulang Koin VibeShort",
                color = White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Gunakan koin untuk mengirim hadiah kepada kreator favoritmu di siaran langsung!",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )

                if (isProcessing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PrimaryNeon)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Sedang memproses pembayaran...",
                                color = White,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    packs.forEach { (amount, price, label) ->
                        val isSelected = selectedPack == amount
                        Card(
                            onClick = { selectedPack = amount },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) PrimaryNeon.copy(alpha = 0.2f) else DarkSurface
                            ),
                            border = BorderStroke(
                                width = 2.dp,
                                color = if (isSelected) PrimaryNeon else Color.Transparent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = label, fontWeight = FontWeight.Bold, color = White, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "$amount Koin", color = SecondaryNeon, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                }
                                Text(
                                    text = price,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) PrimaryNeon else Color.LightGray,
                                    fontSize = 14.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isProcessing) {
                Button(
                    onClick = {
                        isProcessing = true
                        scope.launch {
                            kotlinx.coroutines.delay(1500) // Simulate secure bank gateway
                            onTopUp(selectedPack)
                            isProcessing = false
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Beli Sekarang", color = White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (!isProcessing) {
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Batal", color = Color.Gray)
                }
            }
        },
        containerColor = DarkBg,
        shape = RoundedCornerShape(16.dp)
    )
}
