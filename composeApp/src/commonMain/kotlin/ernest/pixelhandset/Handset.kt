package ernest.pixelhandset

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.Font
import ernest.pixelhandset.generated.resources.Res
import ernest.pixelhandset.generated.resources.lcd_pixel

private val Ink = Color(0xFF0C3150)
private val Blue = Color(0xFF124DC4)
private val Ice = Color(0xFFDBF3FC)
private val Gold = Color(0xFFFFDAA5)
private val LocalLcdFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

@Composable
internal fun Handset(host: Host, modifier: Modifier = Modifier) {
    val phone = remember(host) { Phone(host) }
    var time by remember(host) { mutableStateOf(host.time()) }
    LaunchedEffect(host) {
        while (true) {
            time = host.time()
            delay(1000)
        }
    }
    val lcdFont = FontFamily(Font(Res.font.lcd_pixel))
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFF161216)).imePadding()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val key = when (event.key) {
                    Key.Escape -> Pad.RightSoft
                    Key.F1 -> Pad.LeftSoft
                    Key.F2 -> Pad.RightSoft
                    Key.F3 -> Pad.Call
                    Key.F4 -> Pad.End
                    else -> if (phone.screen == Screen.Edit) null else when (event.key) {
                        Key.DirectionUp -> Pad.Up
                        Key.DirectionDown -> Pad.Down
                        Key.DirectionLeft -> Pad.Left
                        Key.DirectionRight -> Pad.Right
                        Key.Enter, Key.NumPadEnter -> Pad.Ok
                        else -> null
                    }
                }
                key?.let(phone::press)
                key != null
            }.then(modifier),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 460.dp
        Column(
            Modifier.widthIn(max = 410.dp).fillMaxWidth().heightIn(max = 810.dp).fillMaxHeight()
                .padding(horizontal = 5.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF912A36), Color(0xFF540F1B))))
                .border(1.dp, Color(0xFFAA5C5A), RoundedCornerShape(30.dp))
                .padding(horizontal = 13.dp, vertical = if (compact) 5.dp else 13.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            if (!compact) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp)
                    .clip(RoundedCornerShape(8.dp)).background(Color(0xFF291416)))
            }
            CompositionLocalProvider(LocalLcdFont provides lcdFont) {
                Lcd(phone, host, time, compact, Modifier.weight(if (compact) 1f else 1.17f))
            }
            Keypad(phone::press, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Label(value: String, size: Int = 18, color: Color = Ink, modifier: Modifier = Modifier) {
    Text(value, modifier, color = color, fontSize = size.sp, fontFamily = LocalLcdFont.current,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Lcd(phone: Phone, host: Host, time: String, compact: Boolean, modifier: Modifier) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xFF21191D))
        .padding(if (compact) 5.dp else 9.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(Brush.verticalGradient(listOf(Ice, Color(0xFFABDDEB))))) {
        if (phone.screen == Screen.Boot) {
            Boot(phone::bootComplete, Modifier.weight(1f).fillMaxWidth())
            return
        }
        if (!compact) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Label("▂▃▅  SIM", 12)
                Label("▰▰▰", 12)
            }
        }
        val heading = when (phone.screen) {
            Screen.Home -> ""
            Screen.Menu -> "功能列表"
            Screen.Book, Screen.Detail -> "电话本"
            Screen.Options -> "选项"
            Screen.Edit -> "联系人"
            Screen.Delete -> "删除联系人"
            Screen.Dial -> "模拟拨号"
            Screen.Settings -> "设置"
            Screen.Boot -> ""
        }
        if (heading.isNotEmpty() && !(compact && phone.screen == Screen.Edit)) {
            Box(Modifier.fillMaxWidth().background(Color(0xFFD1EAF7)), contentAlignment = Alignment.Center) {
                Label(heading, if (compact) 16 else 21)
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            when (phone.screen) {
                Screen.Home -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(time, if (compact) 32 else 54)
                    if (!compact) Label("PIXEL HANDSET", 14)
                }
                Screen.Menu -> Rows(features.map { it.title }, phone.menu, maxHeight)
                Screen.Book -> if (phone.data.contacts.isEmpty()) {
                    Label("电话本为空", modifier = Modifier.align(Alignment.Center))
                } else Rows(phone.data.contacts.map { it.name }, phone.selected, maxHeight)
                Screen.Options -> Rows(phone.options, phone.option, maxHeight)
                Screen.Edit -> Column(Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.SpaceEvenly) {
                    EditField("姓名", phone.name, { phone.name = it.take(40) })
                    EditField("号码", phone.number, { phone.number = it.take(25) }, KeyboardType.Phone)
                }
                Screen.Detail, Screen.Dial, Screen.Delete -> Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Label(phone.contact?.name.orEmpty(), if (compact) 20 else 26)
                    Label(phone.contact?.number.orEmpty(), 16)
                    if (phone.screen == Screen.Delete) Label("确定删除？", 14)
                }
                Screen.Settings -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(if (phone.data.voice) "语音播报：开" else "语音播报：关")
                    if (phone.data.voice) Label(host.speechStatus, 13)
                }
                Screen.Boot -> Unit
            }
        }
        if (phone.message.isNotEmpty()) Label(phone.message, 13, Color(0xFF871826))
        val (left, right) = when (phone.screen) {
            Screen.Home -> "菜单" to "电话本"
            Screen.Book -> "选项" to "返回"
            Screen.Edit -> "保存" to "取消"
            Screen.Delete -> "删除" to "取消"
            Screen.Detail -> "拨号" to "返回"
            Screen.Dial -> "挂断" to "返回"
            else -> "确定" to "返回"
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFFCCE5F2)).padding(horizontal = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Label(left, if (compact) 14 else 17)
            Label(right, if (compact) 14 else 17)
        }
    }
}

@Composable
private fun Rows(items: List<String>, selectedIndex: Int, height: androidx.compose.ui.unit.Dp) {
    val count = (height / 32.dp).toInt().coerceIn(1, 6)
    val first = (selectedIndex - count + 1).coerceIn(0, (items.size - count).coerceAtLeast(0))
    Column(Modifier.fillMaxSize()) {
        for (index in first until minOf(first + count, items.size)) {
            val active = index == selectedIndex
            Box(Modifier.fillMaxWidth().height(32.dp).background(if (active) Blue else Color.Transparent)
                .semantics { selected = active }.padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart) {
                Label(items[index], 20, if (active) Color.White else Ink)
            }
        }
    }
}

@Composable
private fun EditField(label: String, value: String, update: (String) -> Unit, type: KeyboardType = KeyboardType.Text) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Label(label, 14)
        BasicTextField(value, update, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = type),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.weight(1f).background(Ice).padding(3.dp).semantics { contentDescription = label },
            textStyle = TextStyle(color = Ink, fontSize = 16.sp, fontFamily = LocalLcdFont.current))
    }
}

@Composable
private fun Boot(done: () -> Unit, modifier: Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(3000))
        done()
    }
    val logo = listOf("1111010001", "1001011011", "1111010101", "1000010001", "1000010001")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(width = 98.dp, height = 49.dp)) {
            val cell = size.width / 10
            logo.forEachIndexed { y, row ->
                row.forEachIndexed { x, bit ->
                    if (bit == '1' && progress.value * 14 >= x + y)
                        drawRect(Blue, Offset(x * cell, y * cell), Size(cell, cell))
                }
            }
        }
        Label("PIXEL HANDSET", 18)
        Canvas(Modifier.padding(top = 8.dp).size(width = 100.dp, height = 5.dp)) {
            drawRect(Color(0xFF9BBFCB))
            drawRect(Ink, size = Size(size.width * progress.value, size.height))
        }
    }
}

@Composable
private fun Keypad(press: (Pad) -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KeyRow(listOf(Pad.LeftSoft, Pad.Up, Pad.RightSoft), press, Modifier.weight(1f))
        KeyRow(listOf(Pad.Left, Pad.Ok, Pad.Right), press, Modifier.weight(1f))
        KeyRow(listOf(Pad.Call, Pad.Down, Pad.End), press, Modifier.weight(1f))
        KeyRow(listOf(Pad.One, Pad.Two, Pad.Three), press, Modifier.weight(1f))
        KeyRow(listOf(Pad.Four, Pad.Five, Pad.Six), press, Modifier.weight(1f))
        KeyRow(listOf(Pad.Seven, Pad.Eight, Pad.Nine), press, Modifier.weight(1f))
        KeyRow(listOf(Pad.Star, Pad.Zero, Pad.Hash), press, Modifier.weight(1f))
    }
}

@Composable
private fun KeyRow(keys: List<Pad>, press: (Pad) -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (key in keys) {
            val color = if (key == Pad.Ok) Gold else Color(0xFFFFECE3)
            val description = when (key) {
                Pad.LeftSoft -> "左软键"
                Pad.RightSoft -> "右软键"
                Pad.Call -> "呼叫键"
                Pad.End -> "挂机键"
                else -> key.label
            }
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFB94B53), Color(0xFF68222B))))
                .border(1.dp, if (key == Pad.Ok) Gold else Color(0xFF9A4A4B), RoundedCornerShape(9.dp))
                .semantics { contentDescription = description }.clickable(role = Role.Button) { press(key) },
                contentAlignment = Alignment.Center) {
                Text(key.label, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
