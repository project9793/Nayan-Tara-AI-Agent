package com.nayantara.aiagent

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.*
import androidx.appcompat.app.AlertDialog
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var chatContent: TextView
    private lateinit var messageInput: EditText
    private lateinit var statusLabel: TextView
    private lateinit var titleLabel: TextView
    private lateinit var tts: TextToSpeech
    private val http = OkHttpClient()
    private val prefs by lazy { getSharedPreferences("nayan_tara_prefs", MODE_PRIVATE) }
    private val history = mutableListOf<Pair<String,String>>()
    private var liveMode = false
    private var awaitingLiveReply = false
    private val REQ_SPEECH = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        chatContent = findViewById(R.id.chatContent)
        messageInput = findViewById(R.id.messageInput)
        statusLabel = findViewById(R.id.statusLabel)
        titleLabel = findViewById(R.id.pageTitle)
        tts = TextToSpeech(this, this)
        findViewById<Button>(R.id.sendButton).setOnClickListener { sendMessage(messageInput.text.toString().trim(), false) }
        findViewById<Button>(R.id.voiceButton).setOnClickListener { if (liveMode) stopLiveMode() else startLiveMode() }
        findViewById<Button>(R.id.researchButton).setOnClickListener { researchOnWeb() }
        findViewById<Button>(R.id.homeTab).setOnClickListener { showHome() }
        findViewById<Button>(R.id.chatTab).setOnClickListener { showChat() }
        findViewById<Button>(R.id.historyTab).setOnClickListener { showHistory() }
        findViewById<Button>(R.id.settingsTab).setOnClickListener { showSettings() }
        loadHistory()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale("hi", "IN"))
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onError(id: String?) { runOnUiThread { if (liveMode) startVoiceInput() } }
                override fun onDone(id: String?) { if (id == "nayan_live_reply") runOnUiThread { if (liveMode) startVoiceInput() } }
            })
        }
    }

    private fun showHome() {
        titleLabel.text = "Your AI, ready to help"; statusLabel.text = "AI AGENT • READY"
        chatContent.text = "Welcome to Nayan Tara AI Agent.\n\nChat in Hindi or English, use Live Voice for a spoken conversation, ask Gemini to plan tasks or write code, and open Web Research to search the internet.\n\nAdd your Gemini API key in Settings to activate AI."
    }
    private fun showChat() { titleLabel.text = "Chat"; statusLabel.text = "CHAT MODE"; chatContent.text = transcript() }
    private fun showHistory() {
        titleLabel.text = "Conversation History"; statusLabel.text = "SAVED ON DEVICE"
        chatContent.text = if (history.isEmpty()) "No saved conversations yet." else history.joinToString("\n\n") { "${it.first}:\n${it.second}" }
        AlertDialog.Builder(this).setTitle("Conversation History").setMessage("Clear all locally saved messages?").setPositiveButton("Clear") { _, _ -> history.clear(); saveHistory(); chatContent.text = "History cleared." }.setNegativeButton("Keep", null).show()
    }
    private fun showSettings() {
        titleLabel.text = "Settings"; statusLabel.text = "CONFIGURATION"
        val keyInput = EditText(this).apply { hint = "Gemini API key"; setText(prefs.getString("gemini_key", "")); inputType = 1 }
        val modelInput = EditText(this).apply { hint = "Gemini model (e.g. gemini-2.0-flash)"; setText(prefs.getString("model", "gemini-2.0-flash")); inputType = 1 }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 8, 40, 8); addView(keyInput); addView(modelInput) }
        AlertDialog.Builder(this).setTitle("AI Settings").setMessage("Enter your Gemini API key and an enabled model name. The key is stored locally on this device.").setView(box)
            .setPositiveButton("Save") { _, _ -> prefs.edit().putString("gemini_key", keyInput.text.toString().trim()).putString("model", modelInput.text.toString().trim().ifBlank { "gemini-2.0-flash" }).apply(); chatContent.text = "Settings saved on this device. Keep your API key private." }
            .setNegativeButton("Cancel", null).show()
    }
    private fun startLiveMode() { liveMode = true; findViewById<Button>(R.id.voiceButton).text = "Stop Voice"; statusLabel.text = "LIVE VOICE • LISTENING"; startVoiceInput() }
    private fun stopLiveMode() { liveMode = false; awaitingLiveReply = false; if (::tts.isInitialized) tts.stop(); findViewById<Button>(R.id.voiceButton).text = "Live Voice"; statusLabel.text = "LIVE VOICE STOPPED" }
    private fun startVoiceInput() {
        if (!liveMode) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Nayan Tara")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { startActivityForResult(intent, REQ_SPEECH) } catch (_: Exception) { statusLabel.text = "SPEECH SERVICE UNAVAILABLE"; Toast.makeText(this, "Install or enable a speech recognition service.", Toast.LENGTH_LONG).show(); liveMode = false }
    }
    @Deprecated("Legacy speech result callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_SPEECH) {
            if (resultCode == RESULT_OK) {
                val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
                if (words.isNotBlank()) sendMessage(words, liveMode)
                else if (liveMode) startVoiceInput()
            } else if (liveMode) { statusLabel.text = "LIVE VOICE • TAP TO SPEAK" }
        }
    }
    private fun researchOnWeb() {
        val query = messageInput.text.toString().trim()
        if (query.isBlank()) { messageInput.error = "Enter a research topic first"; return }
        val url = "https://www.google.com/search?q=" + Uri.encode(query)
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { Toast.makeText(this, "No browser available.", Toast.LENGTH_LONG).show() }
    }
    private fun sendMessage(text: String, speakReply: Boolean) {
        if (text.isBlank()) return
        val key = prefs.getString("gemini_key", "").orEmpty()
        if (key.isBlank()) { Toast.makeText(this, "Open Settings and add your Gemini API key first.", Toast.LENGTH_LONG).show(); return }
        messageInput.setText(""); append("You", text); statusLabel.text = "THINKING…"
        val contents = JSONArray()
        history.takeLast(16).forEach { (role, value) ->
            if (role == "You" || role == "Nayan Tara") contents.put(JSONObject().put("role", if (role == "You") "user" else "model").put("parts", JSONArray().put(JSONObject().put("text", value))))
        }
        val body = JSONObject().put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "You are Nayan Tara, a capable, honest AI agent. Understand Hindi and English and reply in the user's language. Give clear step-by-step help, write code when asked, and never claim to have performed actions you did not perform. You cannot control the phone or access live web pages from this app. For current facts, tell the user to use Web Research and verify sources."))))
            .put("contents", contents).put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
        val model = prefs.getString("model", "gemini-2.0-flash").orEmpty()
        val request = Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key")
            .post(body.toString().toRequestBody("application/json".toMediaType())).build()
        http.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { statusLabel.text = "CONNECTION ERROR"; append("Agent", "Connection failed: ${e.localizedMessage ?: "Please try again."}") } }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    val answer = try { JSONObject(raw).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text") } catch (_: Exception) { try { "Gemini request failed (${it.code}): " + JSONObject(raw).optJSONObject("error")?.optString("message", "Check API key, model and quota.") } catch (_: Exception) { "AI response could not be read. Check API key, model and network." } }
                    runOnUiThread { statusLabel.text = if (liveMode) "LIVE VOICE • SPEAKING" else "READY"; append("Nayan Tara", answer); if (speakReply) tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "nayan_live_reply") }
                }
            }
        })
    }
    private fun append(who: String, msg: String) { chatContent.append("\n\n$who:\n$msg"); history.add(who to msg); saveHistory() }
    private fun transcript(): String = history.joinToString("\n\n") { "${it.first}:\n${it.second}" }.ifBlank { "Start a new chat with Nayan Tara." }
    private fun saveHistory() { val arr = JSONArray(); history.takeLast(100).forEach { arr.put(JSONObject().put("role",it.first).put("text",it.second)) }; prefs.edit().putString("history", arr.toString()).apply() }
    private fun loadHistory() { try { val arr = JSONArray(prefs.getString("history", "[]")); for (i in 0 until arr.length()) { val item = arr.getJSONObject(i); history.add(item.getString("role") to item.getString("text")) } } catch (_: Exception) {} }
    override fun onDestroy() { if (::tts.isInitialized) { tts.stop(); tts.shutdown() }; http.dispatcher.cancelAll(); super.onDestroy() }
}
