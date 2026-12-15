package com.azimbhai.myaiagent

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimbhai.myaiagent.ai.GeminiCloudClient
import com.azimbhai.myaiagent.ai.HybridAiRouter
import com.azimbhai.myaiagent.ai.LocalLlamaEngine
import com.azimbhai.myaiagent.ai.RouterPreference
import com.azimbhai.myaiagent.ai.SecureKeyStore
import com.azimbhai.myaiagent.backup.DriveBackupManager
import com.azimbhai.myaiagent.data.MemoryEntity
import com.azimbhai.myaiagent.voice.FloatingAssistantService
import com.azimbhai.myaiagent.voice.PersonaTtsManager
import com.azimbhai.myaiagent.voice.VoicePersona
import kotlinx.coroutines.launch

data class UiChatItem(val sender: String, val body: String, val badge: String)

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF172B54),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF0EA5E9),
    onSecondary = Color(0xFF042235),
    secondaryContainer = Color(0xFF132A45),
    onSecondaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF070B14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0B1222),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF152036),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF253554),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

private val DaylightLightColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F296B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun MyAiAgentTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) ObsidianDarkColorScheme else DaylightLightColorScheme,
        content = content
    )
}

class MainActivity : ComponentActivity() {
    private val sharedAudioUriState = mutableStateOf<Uri?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractSharedAudio(intent)

        val keyStore = SecureKeyStore(this)
        val localEngine = LocalLlamaEngine(this)
        val geminiClient = GeminiCloudClient(keyStore)
        val hybridRouter = HybridAiRouter(localEngine, geminiClient)
        val ttsManager = PersonaTtsManager(this)
        val app = application as MyAiAgentApp

        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }
            MyAiAgentTheme(darkTheme = isDarkTheme) {
                MyAiAgentRootScreen(
                    app = app,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                    keyStore = keyStore,
                    localEngine = localEngine,
                    hybridRouter = hybridRouter,
                    geminiClient = geminiClient,
                    ttsManager = ttsManager,
                    sharedAudioUri = sharedAudioUriState.value,
                    onConsumeSharedAudio = { sharedAudioUriState.value = null },
                    onRequestCorePermissions = {
                        val perms = buildList {
                            add(Manifest.permission.RECORD_AUDIO)
                            add(Manifest.permission.READ_CONTACTS)
                            add(Manifest.permission.CAMERA)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }.toTypedArray()
                        permissionLauncher.launch(perms)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedAudio(intent)
    }

    private fun extractSharedAudio(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("audio/") == true) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            }
            if (uri != null) {
                sharedAudioUriState.value = uri
            }
        }
    }
}

private fun toggleDeviceTorch(context: Context, enable: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cm.setTorchMode(cameraId, enable)
        true
    } catch (_: Exception) {
        false
    }
}

private fun readBatteryInfo(context: Context): Pair<Int, Boolean> {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    val charging = bm.isCharging
    return pct to charging
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MyAiAgentRootScreen(
    app: MyAiAgentApp,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    keyStore: SecureKeyStore,
    localEngine: LocalLlamaEngine,
    hybridRouter: HybridAiRouter,
    geminiClient: GeminiCloudClient,
    ttsManager: PersonaTtsManager,
    sharedAudioUri: Uri?,
    onConsumeSharedAudio: () -> Unit,
    onRequestCorePermissions: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var routerPref by remember { mutableStateOf(RouterPreference.AUTO_HYBRID) }
    var activePersona by remember { mutableStateOf(VoicePersona.NEELA) }
    var apiKeyInput by remember { mutableStateOf(keyStore.getGeminiApiKey()) }
    var apiKeySavedNotice by remember { mutableStateOf<String?>(null) }
    var callConfirmPhone by remember { mutableStateOf<Pair<String, String>?>(null) }
    var quickDialInput by remember { mutableStateOf("") }
    var activeVoiceUri by remember { mutableStateOf<Uri?>(null) }
    var voiceSummaryText by remember { mutableStateOf<String?>(null) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var newMemoryText by remember { mutableStateOf("") }
    var showClearChatConfirm by remember { mutableStateOf(false) }

    val chatListState = rememberLazyListState()
    var autoSpeakEnabled by remember { mutableStateOf(true) }
    val isAiSpeaking by ttsManager.isSpeaking.collectAsState()
    val chatHistory = remember {
        mutableStateListOf(
            UiChatItem(
                "My AI Agent",
                "আসসালামু আলাইকুম আজিম ভাই! MY AGENT অন-ডিভাইস ও Gemini Hybrid AI প্রস্তুত। যেকোনো মেসেজ ডিলিট করতে চাইলে মেসেজে চেপে ধরুন।",
                "Local + Gemini Ready"
            )
        )
    }
    var promptText by remember { mutableStateOf("") }
    var pendingDeleteChatIdx by remember { mutableStateOf<Int?>(null) }

    fun submitPrompt(rawText: String) {
        val q = rawText.trim()
        if (q.isEmpty()) return
        chatHistory.add(UiChatItem("Azim Bhai", q, "User"))

        val lower = q.lowercase()
        if (lower.contains("torch") || lower.contains("flashlight") || q.contains("ফ্ল্যাশ") || q.contains("লাইট")) {
            val turnOn = !lower.contains("off") && !q.contains("অফ") && !q.contains("বন্ধ")
            val ok = toggleDeviceTorch(context, turnOn)
            if (ok) torchEnabled = turnOn
            val reply = if (ok) {
                if (turnOn) "ফোনের ফ্ল্যাশলাইট চালু করেছি, আজিম ভাই।" else "ফোনের ফ্ল্যাশলাইট বন্ধ করেছি।"
            } else {
                "এই ডিভাইসে ক্যামেরা ফ্ল্যাশলাইট নিয়ন্ত্রণ করা যায়নি।"
            }
            chatHistory.add(UiChatItem("My AI Agent", reply, "Local Hardware"))
            if (autoSpeakEnabled) ttsManager.speak(reply, activePersona)
            return
        }

        if (lower.contains("battery") || q.contains("ব্যাটারি") || q.contains("চার্জ")) {
            val (pct, charging) = readBatteryInfo(context)
            val statusBn = if (charging) "চার্জ হচ্ছে" else "চার্জারে নেই"
            val reply = "আজিম ভাই, ফোনে এখন $pct শতাংশ চার্জ আছে ($statusBn)।"
            chatHistory.add(UiChatItem("My AI Agent", reply, "Device Battery"))
            if (autoSpeakEnabled) ttsManager.speak(reply, activePersona)
            return
        }

        scope.launch {
            val res = hybridRouter.routeAndRespond(q, routerPref)
            chatHistory.add(UiChatItem("My AI Agent", res.text, res.engineLabel))
            if (autoSpeakEnabled) {
                ttsManager.speak(res.text, activePersona)
            }
        }
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                submitPrompt(spoken)
            }
        }
    }

    LaunchedEffect(sharedAudioUri) {
        val uri = sharedAudioUri ?: return@LaunchedEffect
        activeVoiceUri = uri
        selectedTab = 2
        voiceSummaryText = "ভয়েস মেসেজটি শোনা হচ্ছে ও বিশ্লেষণ চলছে..."
        onConsumeSharedAudio()
        val mime = context.contentResolver.getType(uri) ?: "audio/ogg"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes != null && bytes.isNotEmpty()) {
            val res = geminiClient.transcribeVoiceNote(bytes, mime)
            val summary = res.getOrElse {
                "ভয়েস মেসেজটি প্লে করার জন্য প্রস্তুত, তবে ট্রান্সক্রাইব করতে Gemini API Key প্রয়োজন।"
            }
            voiceSummaryText = summary
            ttsManager.speak(summary, activePersona)
        }
    }

    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            chatListState.animateScrollToItem(chatHistory.lastIndex)
        }
    }

    val aiReplyHistory by app.database.messageHistoryDao().observeHistory()
        .collectAsState(initial = emptyList())
    val savedMemories by app.database.memoryDao().observeMemories()
        .collectAsState(initial = emptyList())
    val localModelState by localEngine.state.collectAsState()

    if (callConfirmPhone != null) {
        val (name, phone) = callConfirmPhone!!
        AlertDialog(
            onDismissRequest = { callConfirmPhone = null },
            title = { Text("Call $name?") },
            text = { Text("Confirm dialing $phone using your device dialer.") },
            confirmButton = {
                Button(onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                    context.startActivity(intent)
                    callConfirmPhone = null
                }) {
                    Text("Call Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { callConfirmPhone = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearChatConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatConfirm = false },
            title = { Text("সব চ্যাট মুছে ফেলবেন?") },
            text = { Text("বর্তমান চ্যাট বক্সের সব মেসেজ পরিষ্কার হয়ে যাবে।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        chatHistory.clear()
                        chatHistory.add(
                            UiChatItem(
                                "My AI Agent",
                                "চ্যাট পরিষ্কার করা হয়েছে আজিম ভাই। নতুন করে শুরু করুন!",
                                "MY AGENT Ready"
                            )
                        )
                        showClearChatConfirm = false
                    }
                ) {
                    Text("সব ডিলিট")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatConfirm = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    pendingDeleteChatIdx?.let { idx ->
        val item = chatHistory.getOrNull(idx)
        if (item != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteChatIdx = null },
                title = { Text("মেসেজটি ডিলিট করবেন?") },
                text = { Text(item.body.take(140)) },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            if (idx in chatHistory.indices) {
                                chatHistory.removeAt(idx)
                            }
                            pendingDeleteChatIdx = null
                        }
                    ) {
                        Text("ডিলিট করুন")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteChatIdx = null }) {
                        Text("বাতিল")
                    }
                }
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.mipmap.ic_launcher_round),
                            contentDescription = "My AI Agent Logo",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "My AI Agent",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "MY AGENT · ${activePersona.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                actions = {
                    if (selectedTab == 0 && chatHistory.size > 1) {
                        IconButton(onClick = { showClearChatConfirm = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Clear chat"
                            )
                        }
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Theme"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val tabs = listOf(
                    "Agent" to Icons.Rounded.Chat,
                    "AI & Voice" to Icons.Rounded.Tune,
                    "Messages" to Icons.Rounded.Notifications,
                    "Tools & Hub" to Icons.Rounded.Settings
                )
                tabs.forEachIndexed { i, (label, iconVec) ->
                    NavigationBarItem(
                        selected = selectedTab == i,
                        onClick = { selectedTab = i },
                        icon = { Icon(imageVector = iconVec, contentDescription = label) },
                        label = {
                            Text(
                                label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RouterPreference.entries.forEach { mode ->
                            val selected = mode == routerPref
                            if (selected) {
                                Button(
                                    onClick = { routerPref = mode },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text(mode.name, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { routerPref = mode },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(mode.name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        VoicePersona.entries.forEach { p ->
                            val selected = p == activePersona
                            OutlinedButton(
                                onClick = {
                                    activePersona = p
                                    ttsManager.activePersona = p
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = if (selected) {
                                    ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    ButtonDefaults.outlinedButtonColors()
                                }
                            ) {
                                Text(p.displayName, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(chatHistory) { idx, item ->
                            val isUser = item.sender == "Azim Bhai"
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (isUser) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = {
                                            scope.launch {
                                                if (chatHistory.isNotEmpty()) {
                                                    chatListState.animateScrollToItem(chatHistory.lastIndex)
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            pendingDeleteChatIdx = idx
                                        }
                                    )
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(
                                        "${item.sender} · ${item.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isUser) {
                                            Color(0xFFDBEAFE)
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        }
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.body)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Hey Agent!",
                            "ব্যাটারি কত %?",
                            "ফ্ল্যাশলাইট অন করো",
                            "ফ্ল্যাশলাইট অফ করো"
                        ).forEach { quick ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                onClick = { submitPrompt(quick) }
                            ) {
                                Text(
                                    quick,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                if (isAiSpeaking) {
                                    ttsManager.stop()
                                    autoSpeakEnabled = false
                                } else if (!autoSpeakEnabled) {
                                    autoSpeakEnabled = true
                                    val lastReply = chatHistory.lastOrNull { it.sender == "My AI Agent" }?.body
                                    if (!lastReply.isNullOrBlank()) {
                                        ttsManager.speak(lastReply, activePersona)
                                    }
                                } else {
                                    ttsManager.stop()
                                    autoSpeakEnabled = false
                                }
                            }
                        ) {
                            Icon(
                                imageVector = when {
                                    isAiSpeaking -> Icons.Rounded.Stop
                                    autoSpeakEnabled -> Icons.Rounded.VolumeUp
                                    else -> Icons.Rounded.VolumeOff
                                },
                                contentDescription = "Toggle AI voice",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                when {
                                    isAiSpeaking -> "থামান"
                                    autoSpeakEnabled -> "অন"
                                    else -> "অফ"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "My AI Agent-কে বলুন...")
                                }
                                try {
                                    speechRecognizerLauncher.launch(intent)
                                } catch (_: Exception) {
                                    chatHistory.add(
                                        UiChatItem(
                                            "My AI Agent",
                                            "এই ডিভাইসে Google Voice Typing সক্রিয় নেই। টাইপ করে পাঠান।",
                                            "Notice"
                                        )
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice Input",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Text("বলুন বা লিখুন...") }
                        )
                        Button(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                val q = promptText
                                promptText = ""
                                submitPrompt(q)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = "Send",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                1 -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Gemini Cloud API Key (Encrypted)", fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = apiKeyInput,
                                        onValueChange = {
                                            apiKeyInput = it
                                            apiKeySavedNotice = null
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Enter Gemini API Key") }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(onClick = {
                                        keyStore.saveGeminiApiKey(apiKeyInput)
                                        apiKeySavedNotice = "API Key নিরাপদভাবে Encrypted স্টোরেজে সেভ হয়েছে।"
                                    }) {
                                        Text("Save Encrypted Key")
                                    }
                                    if (apiKeySavedNotice != null) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            apiKeySavedNotice!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Local GGUF Models (8 GB RAM / Dimensity 810)", fontWeight = FontWeight.Bold)
                                    Text(localModelState.statusMessage, style = MaterialTheme.typography.bodySmall)
                                    if (localModelState.isDownloading) {
                                        Spacer(Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { localModelState.downloadProgressPct / 100f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    localEngine.availableModels.forEach { spec ->
                                        val downloaded = localEngine.isModelDownloaded(spec.id)
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${spec.displayName} (${spec.sizeGbLabel})", Modifier.weight(1f))
                                            if (downloaded) {
                                                OutlinedButton(onClick = { localEngine.deleteModel(spec.id) }) {
                                                    Text("Delete")
                                                }
                                            } else {
                                                Button(onClick = {
                                                    scope.launch { localEngine.downloadModelExplicitly(spec.id) }
                                                }) {
                                                    Text("Download")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Voice Personas (Neela / Zayan / Venom)", fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VoicePersona.entries.forEach { p ->
                                            Button(onClick = {
                                                activePersona = p
                                                ttsManager.activePersona = p
                                                if (p == VoicePersona.VENOM) {
                                                    ttsManager.playVenomReference()
                                                } else {
                                                    ttsManager.speak("জি, আমি ${p.displayName}। প্রস্তুত আছি!", p)
                                                }
                                            }) {
                                                Text(p.displayName)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "WhatsApp, Messenger, imo & SMS Auto-Reply + Voice Notes",
                            fontWeight = FontWeight.SemiBold
                        )
                        if (activeVoiceUri != null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("Shared Incoming Voice Note", fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(voiceSummaryText ?: "")
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = {
                                            voicePlayer?.release()
                                            val mp = MediaPlayer()
                                            mp.setDataSource(context, activeVoiceUri!!)
                                            mp.prepare()
                                            mp.start()
                                            voicePlayer = mp
                                        }) {
                                            Text("Play Voice Note")
                                        }
                                        OutlinedButton(onClick = {
                                            voicePlayer?.stop()
                                            voicePlayer?.release()
                                            voicePlayer = null
                                        }) {
                                            Text("Stop")
                                        }
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }) {
                                Text("Enable Notification Access")
                            }
                            OutlinedButton(onClick = {
                                scope.launch { app.database.messageHistoryDao().clearHistory() }
                            }) {
                                Text("Clear History")
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(aiReplyHistory) { row ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            "To: ${row.sender} · ${row.sourceApp} · Reply #${row.replyCount}/5 (${row.status})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(row.aiReplyText)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val (batteryPct, isCharging) = remember(selectedTab) { readBatteryInfo(context) }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.BatteryChargingFull,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text("ফোনের ব্যাটারি: $batteryPct%", fontWeight = FontWeight.Bold)
                                            Text(
                                                if (isCharging) "চার্জিং চালু আছে" else "ব্যাটারিতে চলছে",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    Button(onClick = {
                                        val next = !torchEnabled
                                        if (toggleDeviceTorch(context, next)) {
                                            torchEnabled = next
                                        }
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.FlashlightOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (torchEnabled) "টর্চ অফ" else "টর্চ অন")
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Quick Dial & Background Guard", fontWeight = FontWeight.Bold)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = quickDialInput,
                                            onValueChange = { quickDialInput = it },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            placeholder = { Text("Phone number...") }
                                        )
                                        Button(onClick = {
                                            val num = quickDialInput.trim()
                                            if (num.isNotEmpty()) {
                                                callConfirmPhone = "Contact" to num
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Phone, contentDescription = "Dial", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Button(onClick = onRequestCorePermissions, modifier = Modifier.fillMaxWidth()) {
                                        Text("Grant Permissions (Mic / Contacts / Camera / Alerts)")
                                    }
                                    Button(
                                        onClick = {
                                            if (!Settings.canDrawOverlays(context)) {
                                                val i = Intent(
                                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                                context.startActivity(i)
                                            } else {
                                                context.startForegroundService(
                                                    Intent(context, FloatingAssistantService::class.java)
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Start Floating Assistant Bubble")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            context.startActivity(
                                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Battery Optimization (Keep Alarms Running)")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ttsManager.speak(
                                                "ভাই, নামাজের সময় শেষ হতে আর মাত্র ২০ মিনিট বাকি! বাকি থাকলে এখনি আদায় করে নিন।",
                                                activePersona
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Test Prayer Voice Alert (Dhaka)")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val pairs = savedMemories.map { it.category to it.content }
                                            DriveBackupManager.exportLocalJsonBackup(context, pairs)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Export Local JSON Backup")
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Saved Personal Notes / Memories", fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newMemoryText,
                                            onValueChange = { newMemoryText = it },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            placeholder = { Text("নতুন নোট বা রিমাইন্ডার লিখুন...") }
                                        )
                                        Button(onClick = {
                                            val txt = newMemoryText.trim()
                                            if (txt.isNotEmpty()) {
                                                newMemoryText = ""
                                                scope.launch {
                                                    app.database.memoryDao().insertMemory(
                                                        MemoryEntity(content = txt, category = "note")
                                                    )
                                                }
                                            }
                                        }) {
                                            Text("Save")
                                        }
                                    }
                                    savedMemories.forEach { mem ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(mem.content, modifier = Modifier.weight(1f))
                                            IconButton(onClick = {
                                                scope.launch {
                                                    app.database.memoryDao().deleteMemory(mem.id)
                                                }
                                            }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete note")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
