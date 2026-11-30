package ernest.pixelhandset

internal fun encode(data: PhoneData): String = buildString {
    appendLine(if (data.voice) "1" else "0")
    for (contact in data.contacts) {
        val safeName = contact.name.map { if (it == '\t' || it == '\r' || it == '\n') ' ' else it }
        append(safeName.joinToString(""))
        append('\t')
        appendLine(contact.number)
    }
}

internal fun decode(raw: String?): PhoneData {
    if (raw == null) return defaultData
    val lines = raw.lineSequence().iterator()
    val voice = when (if (lines.hasNext()) lines.next() else "") {
        "1" -> true
        "0" -> false
        else -> return defaultData
    }
    val contacts = lines.asSequence().mapNotNull { line ->
        val pair = line.split('\t', limit = 2)
        if (pair.size == 2 && pair[0].isNotBlank() && pair[1].matches(Regex("[+]?[0-9]{1,24}")))
            Contact(pair[0], pair[1]) else null
    }.toList()
    return PhoneData(contacts, voice)
}
