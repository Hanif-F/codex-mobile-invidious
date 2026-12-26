package net.wingress.mobivious.data

internal data class TitleHashtag(val tag: String, val start: Int, val end: Int)

internal object TitleHashtags {
    // Match the web title rules: word-internal hashes, URL fragments and HTML entities stay plain.
    private val pattern = Regex("""(^|[\s\p{Z}(\[{"'])#([\p{L}\p{N}_][\p{L}\p{M}\p{N}_]*)""")

    fun find(title: String): List<TitleHashtag> = pattern.findAll(title).mapNotNull { match ->
        val tag = match.groups[2] ?: return@mapNotNull null
        if (tag.value.length > 100) return@mapNotNull null
        TitleHashtag(tag.value, tag.range.first - 1, tag.range.last + 1)
    }.toList()
}
