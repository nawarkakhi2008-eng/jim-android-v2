package com.jim.agent

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private var tts: TextToSpeech? = null

    private val appPackages = mapOf(
        "واتساب" to "com.whatsapp",
        "انستا" to "com.instagram.android",
        "انستغرام" to "com.instagram.android",
        "فيسبوك" to "com.facebook.katana",
        "ماسنجر" to "com.facebook.orca",
        "تيليغرام" to "org.telegram.messenger",
        "تيك توك" to "com.zhiliaoapp.musically",
        "سناب" to "com.snapchat.android",
        "اكس" to "com.twitter.android"
    )

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val cmd = matches?.firstOrNull()?.trim().orEmpty()
        if (cmd.isNotEmpty()) handleCommand(cmd)
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        statusText.text = "تم تحديث الصلاحيات. جرّب التحدث."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("ar")
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 80, 40, 40)
        }

        statusText = TextView(this).apply {
            text = "جيم جاهز. فعّل صلاحية الإشعارات ثم اضغط تحدث."
            textSize = 18f
        }

        val btnPerms = Button(this).apply {
            text = "طلب صلاحيات الميكروفون والاتصال"
            setOnClickListener {
                permLauncher.launch(
                    arrayOf(
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.CALL_PHONE,
                        Manifest.permission.READ_CONTACTS
                    )
                )
            }
        }

        val btnNotif = Button(this).apply {
            text = "فتح إعدادات الإشعارات"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }

        val btnMic = Button(this).apply {
            text = "تحدث (أمر صوتي)"
            setOnClickListener { startVoice() }
        }

        val btnLast = Button(this).apply {
            text = "مين بعتلي؟"
            setOnClickListener { readLastNotification() }
        }

        layout.addView(statusText)
        layout.addView(btnPerms)
        layout.addView(btnNotif)
        layout.addView(btnMic)
        layout.addView(btnLast)
        setContentView(layout)
    }

    private fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
        }
        voiceLauncher.launch(intent)
    }

    private fun handleCommand(cmd: String) {
        statusText.text = "الأمر: $cmd"
        when {
            cmd.contains("مين بعت") || cmd.contains("اقرأ") -> readLastNotification()
            cmd.contains("vpn") || cmd.contains("في بي ان") -> {
                speak("أفتح إعدادات الـ VPN")
                startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
            }
            cmd.contains("اتصل") -> {
                val digits = cmd.filter { it.isDigit() }
                if (digits.isNotEmpty()) {
                    callNumber(digits)
                } else {
                    speak("اذكر الرقم مع كلمة اتصل في هذه النسخة الأولى")
                }
            }
            else -> {
                val target = appPackages.entries.firstOrNull { cmd.contains(it.key) }
                if (target != null) {
                    openApp(target.value, target.key)
                } else {
                    speak("لم أتعرف على الأمر")
                }
            }
        }
    }

    private fun openApp(pkg: String, label: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch != null) {
            speak("أفتح $label")
            startActivity(launch)
        } else {
            speak("$label غير مثبت")
        }
    }

    private fun callNumber(number: String) {
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            speak("جاري الاتصال")
            startActivity(intent)
        } else {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        }
    }

    private fun readLastNotification() {
        val msg = JimNotificationListener.lastSummary
        statusText.text = msg
        speak(msg)
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jim")
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
