package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ChatMessageEntity
import com.example.data.UserEntity
import com.example.ui.VibeViewModel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: VibeViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val activeChatUserId by viewModel.activeChatUserId.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val conversationMessages by viewModel.activeConversation.collectAsState()
    val recentChats by viewModel.recentChats.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    // Filter out ourselves from DM users list
    val dmUsers = allUsers.filter { it.id != currentUser?.id }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        if (activeChatUserId.isEmpty()) {
            // CHAT DIRECTORY LIST
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kotak Masuk 💬",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = White
                    )
                    IconButton(onClick = { /* New message */ }) {
                        Icon(imageVector = Icons.Default.AddComment, contentDescription = "New Message", tint = White)
                    }
                }

                // Chats folder
                if (dmUsers.isEmpty()) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text("Belum ada teman terhubung.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(dmUsers) { user ->
                            val lastMsg = recentChats.find { 
                                (it.senderId == user.id && it.receiverId == currentUser?.id) || 
                                (it.senderId == currentUser?.id && it.receiverId == user.id) 
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DarkSurface)
                                    .clickable { viewModel.setActiveChatUser(user.id) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Avatar with pulse active state badge
                                Box {
                                    AsyncImage(
                                        model = user.avatarUrl,
                                        contentDescription = user.displayName,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )

                                    if (user.isOnline) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black)
                                                .padding(2.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4CD964))
                                                .align(Alignment.BottomEnd)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = user.displayName,
                                            fontWeight = FontWeight.Bold,
                                            color = White,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = if (user.isOnline) "Aktif" else "Offline",
                                            color = if (user.isOnline) Color(0xFF4CD964) else Color.Gray,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = lastMsg?.text ?: "Mulai obrolan baru...",
                                        color = if (lastMsg != null && !lastMsg.isRead && lastMsg.receiverId == currentUser?.id) White else Color.Gray,
                                        fontSize = 13.sp,
                                        fontWeight = if (lastMsg != null && !lastMsg.isRead && lastMsg.receiverId == currentUser?.id) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // INDIVIDUAL ACTIVE DIRECT CONVERSATION
            val targetUser = dmUsers.find { it.id == activeChatUserId }
            var messageText by remember { mutableStateOf("") }
            var simulatedTyping by remember { mutableStateOf(false) }

            // Trigger typing indicator simulator whenever opening a chat
            LaunchedEffect(activeChatUserId) {
                if (activeChatUserId.isNotEmpty()) {
                    delay(1500)
                    simulatedTyping = true
                    delay(3000)
                    simulatedTyping = false
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Header details
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(DarkSurface)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.setActiveChatUser("") }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = White)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (targetUser != null) {
                        AsyncImage(
                            model = targetUser.avatarUrl,
                            contentDescription = targetUser.displayName,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = targetUser.displayName,
                                fontWeight = FontWeight.Bold,
                                color = White,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (simulatedTyping) "sedang mengetik..." else if (targetUser.isOnline) "Online" else "Offline",
                                color = if (simulatedTyping) SecondaryNeon else if (targetUser.isOnline) Color(0xFF4CD964) else Color.Gray,
                                fontSize = 12.sp,
                                fontWeight = if (simulatedTyping) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    IconButton(onClick = { /* Call feature simulation */ }) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = "Call", tint = White)
                    }
                }

                // Messages lazy column
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(conversationMessages) { msg ->
                        val isMe = msg.senderId == currentUser?.id
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Column(
                                horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 16.dp,
                                                topEnd = 16.dp,
                                                bottomStart = if (isMe) 16.dp else 4.dp,
                                                bottomEnd = if (isMe) 4.dp else 16.dp
                                            )
                                        )
                                        .background(if (isMe) PrimaryNeon else DarkSurface)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Column {
                                        // Handle potential custom media clips inside messages
                                        if (msg.mediaUrl != null) {
                                            AsyncImage(
                                                model = msg.mediaUrl,
                                                contentDescription = "Media attachment",
                                                modifier = Modifier
                                                    .width(180.dp)
                                                    .height(120.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .padding(bottom = 6.dp),
                                                contentScale = ContentScale.Crop
                                            )
                                        }

                                        Text(
                                            text = msg.text,
                                            color = White,
                                            fontSize = 14.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "13.06",
                                        color = Color.Gray,
                                        fontSize = 10.sp
                                    )
                                    if (isMe) {
                                        Icon(
                                            imageVector = Icons.Default.DoneAll,
                                            contentDescription = "Read",
                                            tint = SecondaryNeon,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Chat Input Row with custom media simulations
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .background(DarkSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Attachment selector
                    IconButton(onClick = {
                        // Simulate sending a direct photo clip attachment
                        viewModel.sendChatMessage(
                            text = "Mengirimkan tangkapan layar 📸",
                            mediaUrl = "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=400&q=80",
                            mediaType = "IMAGE"
                        )
                    }) {
                        Icon(imageVector = Icons.Default.AddCircle, contentDescription = "Attach", tint = White)
                    }

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("Ketik pesan pribadi...", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = White,
                            unfocusedTextColor = White,
                            focusedContainerColor = Color(0xFF1E1E1E),
                            unfocusedContainerColor = Color(0xFF1E1E1E),
                            focusedBorderColor = PrimaryNeon,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { messageText += "😊" }) {
                                Text("😊")
                            }
                        }
                    )

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PrimaryNeon)
                            .clickable {
                                if (messageText.isNotEmpty()) {
                                    viewModel.sendChatMessage(text = messageText)
                                    messageText = ""
                                }
                            }
                            .testTag("send_msg_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
