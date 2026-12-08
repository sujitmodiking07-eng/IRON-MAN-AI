package com.ironman.ai

import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var mode: TextView

    private var listening = false
    private var activeMode = "JARVIS"

    private val requestMic = 44

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        window.statusBarColor = Color.rgb(3, 12, 28)
        window.navigationBarColor = Color.rgb(3, 12, 28)

        activeMode = intent.getStringExtra("AI_MODE")
            ?.uppercase(Locale.ROOT)
            ?.takeIf { it == "JARVIS" || it == "ULTRON" }
            ?: "JARVIS"

        tts = TextToSpeech(this, this)

        buildUi()

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                requestMic
            )
        } else {
            initRecognizer()
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 36, 24, 24)
            setBackgroundColor(Color.rgb(3, 12, 28))
        }

        val title = TextView(this).apply {
            text = if (activeMode == "ULTRON") "ULTRON AI" else "JARVIS AI"
            textSize = 30f
            setTextColor(if (activeMode == "ULTRON") Color.rgb(255, 65, 65) else Color.rgb(0, 210, 255))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val sub = TextView(this).apply {
            text = if (activeMode == "ULTRON") "ADVANCED ULTRON SYSTEM" else "J.A.R.V.I.S SYSTEM"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        }

        mode = TextView(this).apply {
            text = "ACTIVE MODE: $activeMode"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }

        status = TextView(this).apply {
            text = "START LISTENING दबाएँ"
            textSize = 15f
            setTextColor(Color.rgb(120, 220, 255))
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 18)
        }

        transcript = TextView(this).apply {
            text = "आपकी बातचीत यहाँ दिखाई देगी।"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(14, 18, 14, 18)
        }

        val scroll = ScrollView(this).apply {
            addView(transcript)
        }

        val jarvis = makeButton("JARVIS MODE") {
            activeMode = "JARVIS"
            mode.text = "ACTIVE MODE: JARVIS"
            respond("जी सर, JARVIS तैयार है।")
        }

        val ultron = makeButton("ULTRON MODE") {
            activeMode = "ULTRON"
            mode.text = "ACTIVE MODE: ULTRON"
            respond("ULTRON ऑनलाइन है। आदेश दीजिए।")
        }

        val myra = makeButton("MYRA MODE") {
            startActivity(Intent(this, MyraActivity::class.java))
        }

        val start = makeButton("START LISTENING") {
            startListening()
        }

        val stop = makeButton("STOP LISTENING") {
            stopListening()
            status.text = "Listening बंद है"
        }

        root.addView(title)
        root.addView(sub)
        root.addView(mode)
        root.addView(status)
        root.addView(jarvis)
        root.addView(ultron)
        root.addView(myra)
        root.addView(start)
        root.addView(stop)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)
    }

    private fun makeButton(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(12, 75, 112))
            setOnClickListener { action() }

            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.setMargins(0, 7, 0, 7)
            layoutParams = lp
        }
    }

    private fun initRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "इस फोन में Speech Recognition उपलब्ध नहीं है"
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    status.text = "सुन रहा हूँ... बोलिए"
                }

                override fun onBeginningOfSpeech() {
                    status.text = "आपकी आवाज़ सुन रहा हूँ..."
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    status.text = "आवाज़ प्रोसेस हो रही है..."
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO ->
                            "Microphone audio error"

                        SpeechRecognizer.ERROR_CLIENT ->
                            "Speech client error"

                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission missing"

                        SpeechRecognizer.ERROR_NETWORK ->
                            "Internet network error"

                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network timeout"

                        SpeechRecognizer.ERROR_NO_MATCH ->
                            "Voice not recognized"

                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            "Recognizer busy"

                        SpeechRecognizer.ERROR_SERVER ->
                            "Google speech server error"

                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "No voice detected"

                        else -> "Unknown speech error"
                    }

                    status.text = "Speech Error $error: $message"

                    if (listening) {
                        status.postDelayed({
                            if (listening) {
                                listenAgain()
                            }
                        }, 1500)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val words = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )

                    val heard = words?.firstOrNull().orEmpty()

                    if (heard.isNotBlank()) {
                        handleSpeech(heard)
                    } else {
                        status.text = "कोई आवाज़ पहचान नहीं हुई"
                    }

                    if (listening) {
                        status.postDelayed({
                            if (listening) {
                                listenAgain()
                            }
                        }, 700)
                    }
                }

                override fun onPartialResults(
                    partialResults: Bundle?
                ) {}

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) {}
            }
        )
    }

    private fun listenAgain() {
        if (!listening) return

        try {
            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "hi-IN"
                )
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                    "hi-IN"
                )
                putExtra(
                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                    true
                )
                putExtra(
                    RecognizerIntent.EXTRA_MAX_RESULTS,
                    3
                )
            }

            recognizer?.startListening(intent)

        } catch (e: Exception) {
            status.text = "Listening Error: ${e.message}"
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                requestMic
            )
            return
        }

        if (recognizer == null) {
            initRecognizer()
        }

        if (recognizer == null) {
            status.text = "Speech Recognizer शुरू नहीं हुआ"
            return
        }

        listening = true
        status.text = "माइक शुरू हो रहा है..."
        listenAgain()
    }

    private fun stopListening() {
        listening = false

        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun launchPackage(packageName: String): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        return try {
            startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openCamera(): Boolean {
        return try {
            startActivity(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun handleSpeech(raw: String) {
        val text = raw.lowercase(Locale.ROOT)

        transcript.append("\nआप: $raw\n")

        when {
            text.contains("hey jarvis") ||
            text.contains("हे जार्विस") ||
            text.contains("hello jarvis") -> {

                activeMode = "JARVIS"
                mode.text = "ACTIVE MODE: JARVIS"
                respond("जी सर, JARVIS तैयार है।")
            }

            text.contains("hey ultron") ||
            text.contains("हे अल्ट्रॉन") ||
            text.contains("hello ultron") -> {

                activeMode = "ULTRON"
                mode.text = "ACTIVE MODE: ULTRON"
                respond("ULTRON ऑनलाइन है। आदेश दीजिए।")
            }

            text.contains("stop listening") ||
            text.contains("सुनना बंद") -> {

                stopListening()
                status.text = "Listening बंद है"
            }

            text.contains("youtube") || text.contains("यूट्यूब") -> {
                respond(if (launchPackage("com.google.android.youtube")) "YouTube खोल रहा हूँ।" else "YouTube नहीं मिला।")
            }
            text.contains("whatsapp") || text.contains("व्हाट्सएप") -> {
                respond(if (launchPackage("com.whatsapp")) "WhatsApp खोल रहा हूँ।" else "WhatsApp नहीं मिला।")
            }
            text.contains("chrome") -> {
                respond(if (launchPackage("com.android.chrome")) "Chrome खोल रहा हूँ।" else "Chrome नहीं मिला।")
            }
            text.contains("camera") || text.contains("कैमरा") -> {
                respond(if (openCamera()) "Camera खोल रहा हूँ।" else "Camera नहीं खुल सका।")
            }
            text.contains("settings") || text.contains("सेटिंग") -> {
                try {
                    startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                    respond("Settings खोल रहा हूँ।")
                } catch (_: Exception) {
                    respond("Settings नहीं खुल सका।")
                }
            }
            text.contains("समय") ||
            text.contains("time") -> {

                val time = SimpleDateFormat(
                    "hh:mm a",
                    Locale.getDefault()
                ).format(Date())

                respond("अभी समय है $time")
            }

            text.contains("नमस्ते") ||
            text.contains("hello") ||
            text.contains("हेलो") -> {

                respond(
                    if (activeMode == "JARVIS") {
                        "नमस्ते सर। मैं आपकी सहायता के लिए तैयार हूँ।"
                    } else {
                        "नमस्ते। ULTRON सिस्टम सक्रिय है।"
                    }
                )
            }

            else -> {
                askGemini(raw)
            }
        }
    }

    private fun askGemini(question: String) {
        status.text = "Gemini AI सोच रहा है..."
        val prompt = """
            You are IRON MAN AI, a dual-personality assistant.
            ACTIVE MODE: $activeMode
            If JARVIS: Be polite, intelligent, professional and address the user as Sir. If ULTRON: Be confident, analytical and futuristic, but never threaten anyone. Answer in Hindi or Hinglish.
            Be helpful, clear and concise.
            Never claim you performed an action that you did not perform.
            User question: $question
        """.trimIndent()

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-4-hydrogen")
                val response = model.generateContent(prompt)
                val answer = response.text?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: "मुझे जवाब नहीं मिला। दोबारा पूछिए।"
                respond(answer)
                status.text = "Gemini AI तैयार है"
            } catch (e: Exception) {
                respond("Gemini Error: ${e.message ?: "कृपया इंटरनेट जाँचें"}")
                status.text = "Gemini connection error"
            }
        }
    }

    private fun respond(message: String) {
        transcript.append("\n$activeMode: $message\n")
        speak(message)
    }

    private fun speak(message: String) {
        if (activeMode == "ULTRON") {
            tts?.setPitch(0.72f)
            tts?.setSpeechRate(0.88f)
        } else {
            tts?.setPitch(1.05f)
            tts?.setSpeechRate(0.95f)
        }
        tts?.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ironman-${System.currentTimeMillis()}"
        )
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN"))

            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                status.text = "Hindi voice उपलब्ध नहीं है"
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == requestMic &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            initRecognizer()
            status.text = "माइक्रोफोन अनुमति मिल गई। START LISTENING दबाएँ।"
        } else {
            status.text = "माइक्रोफोन अनुमति जरूरी है।"
        }
    }

    override fun onDestroy() {
        stopListening()
        recognizer?.destroy()
        recognizer = null
        tts?.shutdown()
        super.onDestroy()
    }
}
