package com.example.util

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

/** Pulls plain text out of Office, OpenDocument, RTF, HTML and text files. No Android APIs. */
object OfficeTextExtractor {

    private const val MAX_ENTRY_BYTES = 20 * 1024 * 1024

    fun extract(extension: String, bytes: ByteArray): String {
        val text = when (extension.lowercase()) {
            "docx", "dotx", "docm" -> docx(bytes)
            "pptx", "pptm", "ppsx" -> pptx(bytes)
            "xlsx", "xlsm" -> xlsx(bytes)
            "odt", "odp", "ods" -> openDocument(bytes)
            "rtf" -> rtf(String(bytes, Charsets.ISO_8859_1))
            "html", "htm", "xhtml" -> html(decode(bytes))
            "doc", "xls", "ppt" -> error("Format lama .$extension belum didukung. Simpan ulang sebagai .${extension}x")
            else -> plain(bytes)
        }
        return text.replace("\r\n", "\n").replace('\r', '\n').replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun decode(bytes: ByteArray): String {
        val utf16 = bytes.size >= 2 &&
            ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) ||
                (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()))
        return String(bytes, if (utf16) Charsets.UTF_16 else Charsets.UTF_8).removePrefix("\uFEFF")
    }

    private fun plain(bytes: ByteArray): String {
        val text = decode(bytes)
        if (text.indexOf('\u0000') >= 0) error("Jenis file ini tidak berisi teks yang bisa dibaca")
        return text
    }

    private fun entries(bytes: ByteArray, wanted: (String) -> Boolean): Map<String, ByteArray> {
        val result = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (wanted(entry.name)) result[entry.name] = readLimited(zip, MAX_ENTRY_BYTES)
            }
        }
        if (result.isEmpty()) error("File rusak atau bukan dokumen yang didukung")
        return result
    }

    fun readLimited(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            if (out.size() + n > limit) error("File terlalu besar (maksimal ${limit / 1024 / 1024} MB)")
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private fun parse(xml: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance().apply { isNamespaceAware = true }
        factory.newSAXParser().parse(ByteArrayInputStream(xml), handler)
    }

    private open class SafeHandler : DefaultHandler() {
        // Never fetch external entities.
        override fun resolveEntity(publicId: String?, systemId: String?) = InputSource(StringReader(""))
    }

    /** Word and PowerPoint: text sits in <t>, paragraphs are <p>. */
    private fun runs(xml: ByteArray, out: StringBuilder) = parse(xml, object : SafeHandler() {
        var inText = false
        var skip = 0
        override fun startElement(uri: String, name: String, qName: String, attrs: Attributes) {
            if (name == "Fallback") skip++
            if (skip > 0) return
            when (name) {
                "t" -> inText = true
                "br", "cr" -> out.append('\n')
                // <w:tab/> inside <w:tabs> only defines a tab stop.
                "tab" -> if (attrs.length == 0) out.append('\t')
            }
        }

        override fun endElement(uri: String, name: String, qName: String) {
            if (name == "Fallback") skip--
            if (skip > 0) return
            when (name) {
                "t" -> inText = false
                "p" -> out.append('\n')
            }
        }

        override fun characters(ch: CharArray, start: Int, length: Int) {
            if (inText && skip == 0) out.append(ch, start, length)
        }
    })

    private fun docx(bytes: ByteArray): String = buildString {
        runs(entries(bytes) { it == "word/document.xml" }.values.first(), this)
    }

    private fun numberIn(name: String) = name.substringAfterLast('/').filter { it.isDigit() }.toIntOrNull() ?: 0

    private fun pptx(bytes: ByteArray): String {
        val slides = entries(bytes) { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }
        return buildString {
            slides.keys.sortedBy(::numberIn).forEach {
                runs(slides.getValue(it), this)
                append('\n')
            }
        }
    }

    private fun xlsx(bytes: ByteArray): String {
        val files = entries(bytes) {
            it == "xl/sharedStrings.xml" || (it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml"))
        }
        val shared = mutableListOf<String>()
        files["xl/sharedStrings.xml"]?.let { xml ->
            parse(xml, object : SafeHandler() {
                val item = StringBuilder()
                var inText = false
                var phonetic = false
                override fun startElement(uri: String, name: String, qName: String, attrs: Attributes) {
                    if (name == "si") item.setLength(0)
                    if (name == "rPh") phonetic = true
                    if (name == "t") inText = true
                }

                override fun endElement(uri: String, name: String, qName: String) {
                    if (name == "t") inText = false
                    if (name == "rPh") phonetic = false
                    if (name == "si") shared += item.toString()
                }

                override fun characters(ch: CharArray, start: Int, length: Int) {
                    if (inText && !phonetic) item.append(ch, start, length)
                }
            })
        }
        val out = StringBuilder()
        files.keys.filter { it.startsWith("xl/worksheets/") }.sortedBy(::numberIn).forEach { key ->
            parse(files.getValue(key), object : SafeHandler() {
                val cells = mutableListOf<String>()
                val value = StringBuilder()
                var type = ""
                var reading = false
                override fun startElement(uri: String, name: String, qName: String, attrs: Attributes) {
                    when (name) {
                        "row" -> cells.clear()
                        "c" -> {
                            type = attrs.getValue("t").orEmpty()
                            value.setLength(0)
                        }
                        "v", "t" -> reading = true
                    }
                }

                override fun endElement(uri: String, name: String, qName: String) {
                    when (name) {
                        "v", "t" -> reading = false
                        "c" -> {
                            val raw = value.toString()
                            val shown = if (type == "s") raw.toIntOrNull()?.let(shared::getOrNull).orEmpty() else raw
                            if (shown.isNotEmpty()) cells += shown
                        }
                        "row" -> if (cells.isNotEmpty()) out.append(cells.joinToString("\t")).append('\n')
                    }
                }

                override fun characters(ch: CharArray, start: Int, length: Int) {
                    if (reading) value.append(ch, start, length)
                }
            })
            out.append('\n')
        }
        return out.toString()
    }

    private fun openDocument(bytes: ByteArray): String {
        val out = StringBuilder()
        parse(entries(bytes) { it == "content.xml" }.values.first(), object : SafeHandler() {
            var depth = 0
            override fun startElement(uri: String, name: String, qName: String, attrs: Attributes) {
                when (name) {
                    "p", "h" -> depth++
                    "tab" -> if (depth > 0) out.append('\t')
                    "line-break" -> out.append('\n')
                    "s" -> if (depth > 0) {
                        val count = (0 until attrs.length).firstOrNull { attrs.getLocalName(it) == "c" }
                            ?.let { attrs.getValue(it).toIntOrNull() } ?: 1
                        repeat(count.coerceIn(1, 200)) { out.append(' ') }
                    }
                }
            }

            override fun endElement(uri: String, name: String, qName: String) {
                if (name == "p" || name == "h") {
                    depth--
                    out.append('\n')
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (depth > 0) out.append(ch, start, length)
            }
        })
        return out.toString()
    }

    private val rtfToken = Regex("""\\([a-zA-Z]+)(-?\d+)? ?|\\'([0-9a-fA-F]{2})|\\(.)|([{}])|[\r\n]+|(.)""")
    private val rtfSkipped = setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "header", "footer", "listtable")

    private fun rtf(source: String): String {
        val out = StringBuilder()
        val stack = ArrayDeque<Pair<Boolean, Int>>()
        var skipping = false
        var fallback = 1
        var pending = 0
        fun emit(value: String) {
            if (pending > 0) pending-- else if (!skipping) out.append(value)
        }
        for (m in rtfToken.findAll(source)) {
            val (word, number, hex, symbol, brace, char) = m.destructured
            when {
                brace == "{" -> stack.addLast(skipping to fallback)
                brace == "}" -> stack.removeLastOrNull()?.let { skipping = it.first; fallback = it.second }
                word.isNotEmpty() -> when (word) {
                    "par", "line", "row" -> emit("\n")
                    "tab", "cell" -> emit("\t")
                    "uc" -> fallback = number.toIntOrNull() ?: 1
                    "u" -> {
                        number.toIntOrNull()?.let { emit(it.toChar().toString()) }
                        pending = fallback
                    }
                    "emdash" -> emit("—")
                    "endash" -> emit("–")
                    "lquote", "rquote" -> emit("'")
                    "ldblquote", "rdblquote" -> emit("\"")
                    "bullet" -> emit("•")
                    in rtfSkipped -> skipping = true
                }
                hex.isNotEmpty() -> emit(String(byteArrayOf(hex.toInt(16).toByte()), charset("windows-1252")))
                symbol == "*" -> skipping = true
                symbol.isNotEmpty() -> emit(if (symbol == "~") " " else symbol)
                char.isNotEmpty() -> emit(char)
            }
        }
        return out.toString()
    }

    private fun html(source: String): String {
        val body = source
            .replace(Regex("(?is)<(script|style|head)\\b.*?</\\1>|<!--.*?-->"), "")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("(?i)<br\\s*/?>|</(p|div|h[1-6]|li|tr|blockquote)>"), "\n")
            .replace(Regex("(?i)<li\\b[^>]*>"), "• ")
            .replace(Regex("<[^>]*>"), "")
        val named = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")
        return Regex("&(#x?[0-9a-fA-F]+|[a-z]+);").replace(body) { m ->
            val key = m.groupValues[1]
            val code = when {
                key.startsWith("#x") -> key.drop(2).toIntOrNull(16)
                key.startsWith("#") -> key.drop(1).toIntOrNull()
                else -> null
            }
            if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code))
            else named[key] ?: m.value
        }.lines().joinToString("\n") { it.trim() }
    }
}
