package ernest.pixelhandset

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var host: AndroidHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        host = AndroidHost(this)
        immerse()
        setContent { Handset(host) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) immerse()
    }

    override fun onStop() {
        host.stop()
        super.onStop()
    }

    override fun onDestroy() {
        host.close()
        super.onDestroy()
    }

    private fun immerse() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

private class AndroidHost(activity: ComponentActivity) : Host {
    private val prefs = activity.getSharedPreferences("pixel-handset", 0)
    private var engine: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    override var speechStatus by mutableStateOf("正在初始化语音")
        private set

    init {
        engine = TextToSpeech(activity.applicationContext) { status ->
            activity.runOnUiThread {
                val tts = engine ?: return@runOnUiThread
                val voice = if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        tts.voices.orEmpty().firstOrNull {
                            it.locale.language == "zh" && it.locale.country == "CN" &&
                                !it.isNetworkConnectionRequired &&
                                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
                        }
                    }.getOrNull()
                } else null
                ready = voice != null && tts.setVoice(voice) == TextToSpeech.SUCCESS
                speechStatus = if (ready) "中文语音已就绪" else "请安装离线中文语音"
                pending?.let { if (ready) speak(it) }
                pending = null
            }
        }
    }

    override fun load() = decode(prefs.getString("phone-data", null))
    override fun save(data: PhoneData) = prefs.edit().putString("phone-data", encode(data)).commit()
    override fun time(): String = SimpleDateFormat("HH:mm", Locale.ROOT).format(Date())
    override fun speak(text: String) {
        if (ready) engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "contact")
        else pending = text
    }

    override fun stop() { pending = null; engine?.stop() }
    fun close() { stop(); engine?.shutdown(); engine = null }
}
