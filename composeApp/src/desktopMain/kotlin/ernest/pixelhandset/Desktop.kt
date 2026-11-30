package ernest.pixelhandset

import androidx.compose.foundation.focusable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import java.io.File
import java.nio.file.Files
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.StandardCopyOption
import java.time.LocalTime
import java.time.format.DateTimeFormatter

fun main() = application {
    val host = remember { DesktopHost() }
    DisposableEffect(host) { onDispose { host.stop() } }
    val state = rememberWindowState(placement = WindowPlacement.Fullscreen)
    Window(title = "Pixel Handset", onCloseRequest = ::exitApplication, state = state,
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.F11) {
                state.placement = if (state.placement == WindowPlacement.Fullscreen)
                    WindowPlacement.Floating else WindowPlacement.Fullscreen
                true
            } else false
        }
    ) {
        val focus = remember { FocusRequester() }
        HandsetWithFocus(host, focus)
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

@Composable
private fun HandsetWithFocus(host: Host, focus: FocusRequester) {
    Handset(host, Modifier.focusRequester(focus).focusable())
}

private class DesktopHost : Host {
    private val localFile = File(System.getProperty("user.home"), ".pixel-handset/phone-data.txt")
    private val clock = DateTimeFormatter.ofPattern("HH:mm")
    private var speech: Process? = null
    private val commands = when {
        System.getProperty("os.name").startsWith("Mac") -> listOf(listOf("say", "-v", "Tingting", "-f", "-"))
        System.getProperty("os.name").startsWith("Windows") -> listOf(listOf(
            "powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
            "Add-Type -AssemblyName System.Speech; " +
                "\$speaker = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                "\$speaker.SelectVoiceByHints([System.Speech.Synthesis.VoiceGender]::NotSet, " +
                "[System.Speech.Synthesis.VoiceAge]::NotSet, 0, [cultureinfo]'zh-CN'); " +
                "\$speaker.Speak(\$env:PIXEL_HANDSET_SPEECH)"
        ))
        else -> listOf(listOf("espeak-ng", "-v", "cmn", "--stdin"), listOf("espeak", "-v", "zh", "--stdin"))
    }
    private var failed by mutableStateOf(false)
    override val speechStatus get() = if (failed) "请安装离线中文语音" else "使用系统中文语音"

    override fun load(): PhoneData = decode(runCatching {
        if (localFile.isFile) localFile.readText() else null
    }.getOrNull())

    override fun save(data: PhoneData): Boolean = runCatching {
        val folder = Files.createDirectories(localFile.parentFile.toPath())
        val temp = Files.createTempFile(folder, "phone-", ".tmp")
        try {
            Files.writeString(temp, encode(data))
            try {
                Files.move(temp, localFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, localFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } finally {
            Files.deleteIfExists(temp)
        }
    }.getOrDefault(false)

    override fun time(): String = LocalTime.now().format(clock)

    override fun speak(text: String) {
        stop()
        for (command in commands) {
            val process = runCatching {
                ProcessBuilder(command).apply {
                    environment()["PIXEL_HANDSET_SPEECH"] = text
                    redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    redirectError(ProcessBuilder.Redirect.DISCARD)
                }.start()
            }.getOrNull() ?: continue
            speech = process
            runCatching { process.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(text) } }
            failed = false
            process.onExit().thenAccept {
                javax.swing.SwingUtilities.invokeLater {
                    if (speech === process) failed = process.exitValue() != 0
                }
            }
            return
        }
        failed = true
    }

    override fun stop() {
        val process = speech
        speech = null
        process?.destroy()
    }
}
