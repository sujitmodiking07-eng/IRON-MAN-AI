package com.ironman.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import android.Manifest
import android.content.Intent
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

private val Black = Color(0xFF030914)
private val Blue = Color(0xFF00C8FF)
private val Cyan = Color(0xFF65F4FF)
private val Panel = Color(0xFF091B30)

class MyraActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) {}

        setContent {
            JarvisScreen(
                speak = { text ->
                    tts?.language = Locale("hi", "IN")
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
                },
                openApp = { pkg ->
                    val intent = packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        startActivity(intent)
                        true
                    } else false
                },
                openSettings = {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            )
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

private data class Message(
    val text: String,
    val user: Boolean
)

@Composable
private fun JarvisScreen(
    speak: (String) -> Unit,
    openApp: (String) -> Boolean,
    openSettings: () -> Unit
) {
    val messages = remember {
        mutableStateListOf(
            Message("Greetings! मैं MYRA JARVIS हूँ। आपकी क्या सहायता करूँ?", false)
        )
    }

    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("SYSTEM ONLINE") }
    var wakeEnabled by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && !busy) {
            messages.add(Message("📷 फोटो का विश्लेषण करें", true))
            busy = true
            status = "ANALYZING PHOTO"

            scope.launch {
                val answer = askMyraWithImage(context, uri)
                messages.add(Message(answer, false))
                speak(answer)
                busy = false
                status = "SYSTEM ONLINE"
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()

        if (!text.isNullOrBlank()) {
            input = text
            val command = text.lowercase(Locale.ROOT)

            when {
                command.contains("youtube") ||
                command.contains("यूट्यूब") -> {
                    val ok = openApp("com.google.android.youtube")
                    val reply = if (ok) "Opening YouTube." else "YouTube नहीं मिला।"
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }

                command.contains("whatsapp") ||
                command.contains("व्हाट्सएप") -> {
                    val ok = openApp("com.whatsapp")
                    val reply = if (ok) "Opening WhatsApp." else "WhatsApp नहीं मिला।"
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }

                command.contains("chrome") -> {
                    val ok = openApp("com.android.chrome")
                    val reply = if (ok) "Opening Chrome." else "Chrome नहीं मिला।"
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }

                command.contains("camera") || command.contains("कैमरा") -> {
                    val reply = try {
                        context.startActivity(
                            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                        )
                        "Opening Camera."
                    } catch (_: Exception) {
                        "Camera नहीं खुल सका।"
                    }
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }

                command.contains("time") ||
                command.contains("समय") -> {
                    val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                    val reply = "अभी समय $time है।"
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }

                command.contains("date") ||
                command.contains("तारीख") -> {
                    val date = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())
                    val reply = "आज की तारीख $date है।"
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }

                command.contains("settings") ||
                command.contains("सेटिंग") -> {
                    openSettings()
                    val reply = "Opening Settings."
                    messages.add(Message(reply, false))
                    speak(reply)
                    input = ""
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val serviceIntent = Intent(context, HeyMyraService::class.java)
                .setAction(HeyMyraService.ACTION_START)
            ContextCompat.startForegroundService(context, serviceIntent)
            wakeEnabled = true
            status = "HEY MYRA LISTENING"
        } else {
            status = "MICROPHONE PERMISSION DENIED"
        }
    }

    val wakeReceiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == HeyMyraService.ACTION_WAKE_WORD) {
                    status = "HEY MYRA DETECTED"
                    val voiceIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "जी, बोलिए")
                    }
                    speechLauncher.launch(voiceIntent)
                }
            }
        }
    }

    DisposableEffect(context) {
        ContextCompat.registerReceiver(
            context,
            wakeReceiver,
            IntentFilter(HeyMyraService.ACTION_WAKE_WORD),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            context.unregisterReceiver(wakeReceiver)
        }
    }

    val infinite = rememberInfiniteTransition(label = "reactor")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Black,
            surface = Panel,
            primary = Blue
        )
    ) {
        Scaffold(
            containerColor = Black,
            topBar = {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Memory,
                            null,
                            tint = Cyan,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "MYRA JARVIS",
                                color = Cyan,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "STARK INTELLIGENCE SYSTEM",
                                color = Blue,
                                fontSize = 9.sp
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    HorizontalDivider(color = Blue.copy(alpha = 0.3f))
                }
            },
            bottomBar = {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Panel)
                        .padding(10.dp)
                ) {
                    TextButton(
                        enabled = !busy,
                        onClick = { photoLauncher.launch("image/*") }
                    ) {
                        Icon(Icons.Default.Image, null, tint = Cyan)
                        Text(" PHOTO ANALYSIS", color = Cyan)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Hey MYRA, बोलिए")
                            }
                            speechLauncher.launch(intent)
                        }) {
                            Icon(Icons.Default.Mic, null, tint = Cyan)
                        }

                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Ask JARVIS...", color = Cyan) },
                            maxLines = 2
                        )

                        IconButton(
                            enabled = input.isNotBlank() && !busy,
                            onClick = {
                                val question = input.trim()
                                input = ""
                                messages.add(Message(question, true))
                                busy = true
                                status = "PROCESSING REQUEST"
                                scope.launch {
                                    val answer = askMyra(question)
                                    messages.add(Message(answer, false))
                                    speak(answer)
                                    busy = false
                                    status = "SYSTEM ONLINE"
                                }
                            }
                        ) {
                            Icon(Icons.Default.Send, null, tint = Cyan)
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 14.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                Box(
                    Modifier.fillMaxWidth().height(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(205.dp)
                            .border(1.dp, Blue.copy(alpha = 0.4f), CircleShape)
                            .rotate(rotation),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size(165.dp)
                                .border(2.dp, Cyan.copy(alpha = 0.7f), CircleShape)
                        )
                        Box(
                            Modifier.size(120.dp)
                                .background(Blue.copy(alpha = 0.08f), CircleShape)
                                .border(2.dp, Cyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Bolt,
                                null,
                                tint = Cyan,
                                modifier = Modifier.size(65.dp)
                            )
                        }
                    }
                }

                Text(
                    "J.A.R.V.I.S.",
                    color = Cyan,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Text(
                    if (busy) "ANALYZING..." else status,
                    color = Blue,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(Modifier.height(15.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HudButton("VOICE", Icons.Default.Mic) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        }
                        speechLauncher.launch(intent)
                    }

                    HudButton("YOUTUBE", Icons.Default.PlayArrow) {
                        openApp("com.google.android.youtube")
                    }

                    HudButton("SETTINGS", Icons.Default.Settings) {
                        openSettings()
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (wakeEnabled) {
                            context.startService(
                                Intent(context, HeyMyraService::class.java)
                                    .setAction(HeyMyraService.ACTION_STOP)
                            )
                            wakeEnabled = false
                            status = "HEY MYRA STOPPED"
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED

                            if (granted) {
                                ContextCompat.startForegroundService(
                                    context,
                                    Intent(context, HeyMyraService::class.java)
                                        .setAction(HeyMyraService.ACTION_START)
                                )
                                wakeEnabled = true
                                status = "HEY MYRA LISTENING"
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (wakeEnabled) Color(0xFF641C2A) else Color(0xFF064B63)
                    )
                ) {
                    Text(
                        if (wakeEnabled) "HEY MYRA ON • TAP TO TURN OFF"
                        else "HEY MYRA OFF • TAP TO TURN ON",
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(15.dp))
                Text("SYSTEM CONVERSATION", color = Cyan, fontSize = 12.sp)

                LazyColumn(
                    Modifier.weight(1f).padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { message ->
                        Surface(
                            color = if (message.user) Color(0xFF103B5B) else Panel,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    if (message.user) "YOU" else "JARVIS",
                                    color = Cyan,
                                    fontSize = 10.sp
                                )
                                Text(message.text, color = Color.White)
                                if (!message.user) {
                                    TextButton(onClick = { speak(message.text) }) {
                                        Icon(
                                            Icons.Default.VolumeUp,
                                            null,
                                            tint = Cyan
                                        )
                                        Text(" Listen", color = Cyan)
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

@Composable
private fun HudButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    action: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = action,
            modifier = Modifier.size(54.dp)
                .border(1.dp, Blue, CircleShape)
        ) {
            Icon(icon, null, tint = Cyan)
        }
        Text(label, color = Blue, fontSize = 9.sp)
    }
}


private suspend fun askMyra(question: String): String {
    return try {
        val prompt = """
            You are MYRA, an Iron Man JARVIS style helpful assistant.
            Reply naturally in the user's language, Hindi or English.
            Be helpful, clear and concise.
            Never claim you performed an action that you did not perform.
            User question: $question
        """.trimIndent()

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-4-hydrogen")

        val response = model.generateContent(prompt)
        response.text?.trim()?.takeIf { it.isNotEmpty() }
            ?: "मुझे जवाब नहीं मिला। दोबारा पूछिए।"
    } catch (e: Exception) {
        "MYRA Firebase error: ${e.message ?: "Internet जाँचें"}"
    }
}

private suspend fun askMyraWithImage(context: Context, uri: Uri): String {
    var bitmap: android.graphics.Bitmap? = null

    return try {
        bitmap = withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }

            var sample = 1
            while (
                bounds.outWidth / sample > 1280 ||
                bounds.outHeight / sample > 1280
            ) {
                sample *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
            }

            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } ?: throw IllegalArgumentException("फोटो खुल नहीं सकी।")

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-4-hydrogen")

        val prompt = content {
            image(bitmap!!)
            text(
                "You are MYRA, an intelligent visual assistant. " +
                "Carefully analyze this photo. Describe what is visible, " +
                "identify important objects and answer in natural Hindi or Hinglish. " +
                "Do not guess details that cannot be seen."
            )
        }

        val response = model.generateContent(prompt)
        response.text?.trim()?.takeIf { it.isNotEmpty() }
            ?: "फोटो का विश्लेषण हुआ, लेकिन जवाब नहीं मिला।"

    } catch (e: Exception) {
        "Photo analysis error: ${e.message ?: "Internet जाँचें"}"
    } finally {
        bitmap?.recycle()
    }
}
