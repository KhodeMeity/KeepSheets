package app.box.typewriter.util

/** One line of a checklist. [indent] is 0 or 1. */
data class CheckItem(val id: Long, val text: String, val done: Boolean, val indent: Int)

/**
 * Checklists are stored in the note's text column, so they back up, export and duplicate like any note:
 *
 *     Shopping            <- first line is the title
 *     [ ] milk
 *       [ ] oat milk      <- two spaces = indented one level
 *     [x] bread
 */
object ChecklistFormat {
    private val ITEM = Regex("^(\\s*)\\[( |x|X)\\] ?(.*)$")

    fun serialize(title: String, items: List<CheckItem>): String {
        val sb = StringBuilder()
        sb.append(title.replace('\n', ' '))
        for (it in items) {
            sb.append('\n')
            if (it.indent > 0) sb.append("  ")
            sb.append(if (it.done) "[x] " else "[ ] ")
            sb.append(it.text.replace('\n', ' '))
        }
        return sb.toString()
    }

    /** Returns the title and the items (ids start at 1). */
    fun parse(text: String): Pair<String, List<CheckItem>> {
        val lines = text.split('\n')
        val title = lines.firstOrNull() ?: ""
        val items = ArrayList<CheckItem>()
        var id = 1L
        for (line in lines.drop(1)) {
            if (line.isBlank()) continue
            val m = ITEM.matchEntire(line)
            if (m != null) {
                val indent = if (m.groupValues[1].isNotEmpty()) 1 else 0
                items += CheckItem(id++, m.groupValues[3], m.groupValues[2] != " ", indent)
            } else {
                items += CheckItem(id++, line.trim(), false, 0)
            }
        }
        return title to items
    }

    /** Plain page -> checklist: no title, every non-blank line becomes an item. */
    fun fromPlainText(text: String): String {
        val items = text.lines().filter { it.isNotBlank() }
            .mapIndexed { i, l -> CheckItem(i + 1L, l.trim(), false, 0) }
        return serialize("", items)
    }

    /** Checklist -> plain page (markdown-style task lines). */
    fun toPlainText(text: String): String {
        val (title, items) = parse(text)
        val sb = StringBuilder()
        if (title.isNotBlank()) sb.append(title).append('\n')
        for (it in items) {
            if (it.indent > 0) sb.append("  ")
            sb.append(if (it.done) "- [x] " else "- [ ] ").append(it.text).append('\n')
        }
        return sb.toString().trimEnd()
    }

    /** Markdown for export. */
    fun toMarkdown(text: String): String {
        val (title, items) = parse(text)
        val sb = StringBuilder()
        if (title.isNotBlank()) sb.append("# ").append(title).append("\n\n")
        for (it in items) {
            if (it.indent > 0) sb.append("  ")
            sb.append(if (it.done) "- [x] " else "- [ ] ").append(it.text).append('\n')
        }
        return sb.toString().trimEnd() + "\n"
    }
}
