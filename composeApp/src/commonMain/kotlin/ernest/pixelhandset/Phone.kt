package ernest.pixelhandset

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class Screen { Boot, Home, Menu, Book, Options, Detail, Edit, Delete, Dial, Settings }
internal enum class Pad(val label: String) {
    LeftSoft("···"), RightSoft("···"), Up("▲"), Down("▼"), Left("◀"), Right("▶"), Ok("OK"),
    Call("☎"), End("⏻"), One("1"), Two("2"), Three("3"), Four("4"), Five("5"), Six("6"),
    Seven("7"), Eight("8"), Nine("9"), Star("*"), Zero("0"), Hash("#")
}

internal data class Contact(val name: String, val number: String)
internal data class PhoneData(val contacts: List<Contact>, val voice: Boolean)
internal data class Feature(val title: String, val screen: Screen)

internal interface Host {
    fun load(): PhoneData
    fun save(data: PhoneData): Boolean
    fun time(): String
    fun speak(text: String)
    fun stop()
    val speechStatus: String
}

internal val features = listOf(Feature("电话本", Screen.Book), Feature("设置", Screen.Settings))
internal val defaultData = PhoneData(listOf(
    Contact("阿福", "10001"), Contact("白小鱼", "10002"), Contact("陈小满", "10003"),
    Contact("方一诺", "10004"), Contact("林小鹿", "10005"), Contact("宋星河", "10006"),
    Contact("许清风", "10007"), Contact("周小禾", "10008")
), true)

internal class Phone(private val host: Host) {
    var screen by mutableStateOf(Screen.Boot)
        private set
    var data by mutableStateOf(host.load())
        private set
    var selected by mutableStateOf(0)
        private set
    var menu by mutableStateOf(0)
        private set
    var option by mutableStateOf(0)
        private set
    var name by mutableStateOf("")
    var number by mutableStateOf("")
    var message by mutableStateOf("")
        private set
    private var editing: Int? = null
    private var bookParent = Screen.Home
    val contact get() = data.contacts.getOrNull(selected)
    val options get() = if (contact == null) listOf("新增联系人") else
        listOf("查看", "新增联系人", "编辑", "删除", "模拟拨号")

    fun bootComplete() { if (screen == Screen.Boot) screen = Screen.Home }

    fun press(key: Pad) {
        if (screen == Screen.Boot) return
        message = ""
        if (key == Pad.End) {
            host.stop()
            screen = Screen.Home
            return
        }
        val accept = key == Pad.Ok || key == Pad.LeftSoft
        val back = key == Pad.RightSoft
        val move = when (key) {
            Pad.Up, Pad.Left -> -1
            Pad.Down, Pad.Right -> 1
            else -> 0
        }
        when (screen) {
            Screen.Boot -> Unit
            Screen.Home -> when {
                accept -> screen = Screen.Menu
                back -> openBook(Screen.Home)
                else -> Unit
            }
            Screen.Menu -> when {
                back -> screen = Screen.Home
                accept && features[menu].screen == Screen.Book -> openBook(Screen.Menu)
                accept -> screen = features[menu].screen
                else -> menu = (menu + move + features.size) % features.size
            }
            Screen.Book -> when {
                back -> { host.stop(); screen = bookParent }
                key == Pad.LeftSoft -> { host.stop(); option = 0; screen = Screen.Options }
                key == Pad.Ok && contact != null -> screen = Screen.Detail
                key == Pad.Ok -> edit(null)
                key == Pad.Call -> dial()
                move != 0 && data.contacts.isNotEmpty() -> {
                    val next = (selected + move).coerceIn(data.contacts.indices)
                    if (next != selected) {
                        selected = next
                        announce()
                    }
                }
                else -> Unit
            }
            Screen.Options -> when {
                back -> screen = Screen.Book
                accept -> when (options[option]) {
                    "查看" -> screen = Screen.Detail
                    "新增联系人" -> edit(null)
                    "编辑" -> edit(selected)
                    "删除" -> screen = Screen.Delete
                    "模拟拨号" -> dial()
                    else -> Unit
                }
                else -> option = (option + move + options.size) % options.size
            }
            Screen.Detail -> when {
                back -> screen = Screen.Book
                accept || key == Pad.Call -> dial()
                else -> Unit
            }
            Screen.Edit -> when {
                back -> screen = Screen.Book
                accept -> saveContact()
                key == Pad.Star && number.isEmpty() -> number = "+"
                key == Pad.Hash -> number = number.dropLast(1)
                key.label.length == 1 && key.label[0] in '0'..'9' && number.length < 25 -> number += key.label
                else -> Unit
            }
            Screen.Delete -> when {
                back -> screen = Screen.Book
                accept && contact != null -> {
                    val entries = data.contacts.toMutableList().apply { removeAt(selected) }
                    if (persist(data.copy(contacts = entries))) {
                        selected = selected.coerceAtMost(entries.lastIndex.coerceAtLeast(0))
                        screen = Screen.Book
                        announce()
                    }
                }
                else -> Unit
            }
            Screen.Dial -> if (back || accept) screen = Screen.Book
            Screen.Settings -> when {
                back -> screen = Screen.Menu
                accept || move != 0 -> if (persist(data.copy(voice = !data.voice))) host.stop()
                else -> Unit
            }
        }
    }

    private fun openBook(parent: Screen) {
        bookParent = parent
        screen = Screen.Book
        announce()
    }

    private fun announce() {
        if (data.voice) contact?.let { host.speak(it.name) }
    }

    private fun edit(index: Int?) {
        editing = index
        val entry = index?.let(data.contacts::getOrNull)
        name = entry?.name.orEmpty()
        number = entry?.number.orEmpty()
        screen = Screen.Edit
    }

    private fun saveContact() {
        val cleanName = name.trim()
        val cleanNumber = number.trim()
        if (cleanName.isEmpty() || !cleanNumber.matches(Regex("[+]?[0-9]{1,24}"))) {
            message = "请输入姓名和有效号码"
            return
        }
        val entries = data.contacts.toMutableList()
        val index = editing ?: entries.size
        val entry = Contact(cleanName.take(40), cleanNumber)
        if (index == entries.size) entries.add(entry) else entries[index] = entry
        if (persist(data.copy(contacts = entries))) {
            selected = index
            screen = Screen.Book
            announce()
        }
    }

    private fun persist(next: PhoneData): Boolean {
        if (!host.save(next)) {
            message = "保存失败，请重试"
            return false
        }
        data = next
        return true
    }

    private fun dial() {
        if (contact == null) return
        host.stop()
        screen = Screen.Dial
    }
}
