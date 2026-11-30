package ernest.pixelhandset

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhoneTest {
    private class FakeHost(var current: PhoneData = defaultData) : Host {
        var spoken = ""
        var canSave = true
        override fun load() = current
        override fun save(data: PhoneData): Boolean {
            if (canSave) current = data
            return canSave
        }
        override fun time() = "12:00"
        override fun speak(text: String) { spoken = text }
        override fun stop() { spoken = "" }
        override val speechStatus = ""
    }

    @Test
    fun bootAndBookNavigationAnnounceSelection() {
        val host = FakeHost()
        val phone = Phone(host)
        phone.press(Pad.RightSoft)
        assertEquals(Screen.Boot, phone.screen)
        phone.bootComplete()
        phone.press(Pad.RightSoft)
        assertEquals(Screen.Book, phone.screen)
        assertEquals("阿福", host.spoken)
        phone.press(Pad.Down)
        assertEquals("白小鱼", host.spoken)
        phone.press(Pad.Call)
        assertEquals(Screen.Dial, phone.screen)
        assertEquals("", host.spoken)
        phone.press(Pad.End)
        assertEquals(Screen.Home, phone.screen)
    }

    @Test
    fun emptyBookCanAddEditAndDeleteTheOnlyContact() {
        val host = FakeHost(PhoneData(emptyList(), false))
        val phone = Phone(host)
        phone.bootComplete()
        phone.press(Pad.RightSoft)
        phone.press(Pad.Ok)
        phone.name = "测试"
        phone.press(Pad.Star)
        phone.press(Pad.One)
        phone.press(Pad.Ok)
        assertEquals(Contact("测试", "+1"), host.current.contacts.single())
        phone.press(Pad.LeftSoft)
        repeat(2) { phone.press(Pad.Down) }
        phone.press(Pad.Ok)
        phone.press(Pad.Two)
        host.canSave = false
        phone.press(Pad.Ok)
        assertEquals(Screen.Edit, phone.screen)
        assertEquals("+1", host.current.contacts.single().number)
        host.canSave = true
        phone.press(Pad.Ok)
        assertEquals("+12", host.current.contacts.single().number)
        assertEquals(host.current, decode(encode(host.current)))
        phone.press(Pad.LeftSoft)
        repeat(3) { phone.press(Pad.Down) }
        phone.press(Pad.Ok)
        assertEquals(Screen.Delete, phone.screen)
        phone.press(Pad.Ok)
        assertTrue(host.current.contacts.isEmpty())
        assertEquals(host.current, decode(encode(host.current)))
    }
}
