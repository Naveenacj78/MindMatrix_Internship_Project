package com.example.parisara_cycle.screens

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.parisara_cycle.ui.theme.PrimaryGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(navController: NavController) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Retrieve user name for a personalized touch
    val sharedPref = remember { context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE) }
    val userName = remember { sharedPref.getString("user_name", "Rider") ?: "Rider" }

    var messageText by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            AiMessage("Hello $userName! I'm your Parisara AI assistant. I can help you find safe routes, check weather, or track your green impact. How's your ride going?", false)
        )
    }
    var isTyping by remember { mutableStateOf(false) }

    // Auto-scroll to bottom whenever messages list or typing state changes
    LaunchedEffect(messages.size, isTyping) {
        if (messages.isNotEmpty()) {
            val lastIndex = if (isTyping) messages.size else messages.size - 1
            if (lastIndex >= 0) {
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    fun handleSendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isNotBlank() && !isTyping) {
            Log.d("AiAssistant", "User sent: $trimmed")
            messages.add(AiMessage(trimmed, true))
            messageText = ""
            isTyping = true
            
            // Dismiss keyboard and focus
            keyboardController?.hide()
            focusManager.clearFocus()

            scope.launch {
                delay(1200) // Simulate AI thinking time
                
                val response = when {
                    trimmed.contains("map", true) || trimmed.contains("api", true) -> 
                        "I noticed you mentioned the map! If it's blank, ensure your API key is authorized in Google Cloud with:\nPackage: com.example.parisara_cycle\nSHA-1: E9:C6:08:41:E7:9F:CC:29:DD:61:91:86:B0:74:D6:10:D3:F1:98:42"
                    trimmed.contains("route", true) || trimmed.contains("way", true) -> 
                        "Based on live hazard reports, the route via the Green Corridor is your best bet today. It has 40% less traffic than the main road."
                    trimmed.contains("safe", true) || trimmed.contains("hazard", true) -> 
                        "Safety Update: I've detected a road repair alert near the East Junction. I recommend staying on the service lanes until you pass that area."
                    trimmed.contains("weather", true) -> 
                        "It's a perfect 26°C with no rain expected. A great day for cycling!"
                    trimmed.contains("impact", true) || trimmed.contains("co2", true) -> 
                        "You've been doing great! By cycling instead of driving today, you've already prevented about 1.5kg of CO2 emissions."
                    trimmed.contains("hi", true) || trimmed.contains("hello", true) -> 
                        "Hi $userName! I'm ready to help you plan a safe and green ride. What's on your mind?"
                    else -> "That's a good question! I can help you with safe route planning, finding repair shops, or checking your cycling stats. What would you like to explore?"
                }
                
                messages.add(AiMessage(response, false))
                isTyping = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Parisara AI", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { Toast.makeText(context, "Eco-Mode: Active", Toast.LENGTH_SHORT).show() }) {
                        Icon(Icons.Default.AutoAwesome, tint = PrimaryGreen, contentDescription = null)
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 8.dp, modifier = Modifier.imePadding()) {
                Row(
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { Toast.makeText(context, "Voice listener active", Toast.LENGTH_SHORT).show() }) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice", tint = PrimaryGreen)
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .focusRequester(focusRequester),
                        placeholder = { Text("Ask about routes, safety...") },
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send,
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        keyboardActions = KeyboardActions(onSend = { handleSendMessage(messageText) })
                    )
                    IconButton(
                        onClick = { handleSendMessage(messageText) },
                        enabled = messageText.isNotBlank() && !isTyping,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = PrimaryGreen,
                            disabledContainerColor = Color.LightGray
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(messages) { msg ->
                    AiChatBubble(msg)
                }
                if (isTyping) {
                    item {
                        AiChatBubble(AiMessage("Parisara AI is thinking...", false, isThinking = true))
                    }
                }
            }
            
            if (messages.size == 1 && !isTyping) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SuggestionChip(
                        onClick = { handleSendMessage("Safest route") },
                        label = { Text("Safest route") },
                        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = PrimaryGreen)
                    )
                    SuggestionChip(
                        onClick = { handleSendMessage("Map not working?") },
                        label = { Text("Map fix?") },
                        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = PrimaryGreen)
                    )
                }
            }
        }
    }
}

data class AiMessage(val text: String, val isFromUser: Boolean, val isThinking: Boolean = false)

@Composable
fun AiChatBubble(message: AiMessage) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isFromUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = if (message.isFromUser) PrimaryGreen else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (message.isFromUser) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isFromUser) 16.dp else 0.dp,
                bottomEnd = if (message.isFromUser) 0.dp else 16.dp
            )
        ) {
            Text(
                text = message.text,
                modifier = Modifier
                    .padding(12.dp)
                    .alpha(if (message.isThinking) alpha else 1f),
                fontSize = 15.sp,
                fontStyle = if (message.isThinking) FontStyle.Italic else null,
                lineHeight = 20.sp
            )
        }
    }
}
