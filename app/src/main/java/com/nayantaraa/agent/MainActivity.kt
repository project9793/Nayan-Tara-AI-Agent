package com.nayantaraa.agent

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : Activity() {
    private val voiceRequestCode = 42
    private val permissionRequestCode = 43
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.statusText)

        findViewById<TextView>(R.id.voiceButton).setOnClickListener { startVoiceInput() }
        findViewById<TextView>(R.id.navChat).setOnClickListener { showInfo("Chat", "Chat UI and AI connection are planned for Phase 2.") }
        findViewById<TextView>(R.id.navHistory).setOnClickListener { showInfo("History", "Your agent task history will appear here in a later build.") }
        findViewById<TextView>(R.id.navSettings).setOnClickListener { showInfo("Settings", "Agent settings will be added in a later phase.") }
        findViewById<TextView>(R.id.settingsTop).setOnClickListener { showInfo("Settings", "Agent settings will be added in a later phase.") }
        findViewById<TextView>(R.id.research).setOnClickListener { showInfo("Research", "Internet research tools will be connected in Phase 2.") }
        findViewById<TextView>(R.id.write).setOnClickListener { showInfo("Create", "Writing and coding tools will be connected in Phase 2.") }
    }

    private fun startVoiceInput() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), permissionRequestCode)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Nayan Tara")
        }
        try { startActivityForResult(intent, voiceRequestCode) }
        catch (_: Exception) { Toast.makeText(this, "Speech recognition is not available on this device.", Toast.LENGTH_LONG).show() }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == voiceRequestCode && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            status.text = if (spoken.isNotBlank()) "Heard: $spoken\nAI response connection is not configured yet." else "No speech detected. Tap the voice button and try again."
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequestCode && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startVoiceInput()
        else if (requestCode == permissionRequestCode) Toast.makeText(this, "Microphone permission is needed for voice input.", Toast.LENGTH_SHORT).show()
    }

    private fun showInfo(title: String, message: String) {
        android.app.AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK", null).show()
    }
}
