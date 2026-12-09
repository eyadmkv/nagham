package com.eyadmkv.nagham.ui

/**
 * What a line of text should say, given what the file actually carries.
 *
 * Files in the wild come with a site name as the album artist ("Albumaaty.Com"), the title copied
 * into the artist tag, and placeholders like "<unknown>". Rendering those as they are gives a card
 * that says the same thing twice, or an artist line that is really a download site. The rules live
 * here so every surface - album cards, track rows, the player, the queue - answers the same way.
 */
object Display {

    /** Words that mean "this is not an artist", matched case-insensitively inside the value. */
    private val noise = listOf(
        "albumaaty",
        "mp3",
        "download",
        "www.",
        ".com",
        ".net",
        ".org",
        "غير معروف",
        "فنان غير معروف",
    )

    private val placeholders = setOf("", "unknown", "<unknown>", "null", "-", "—")

    /**
     * A title that is really a machine name: the id MediaStore falls back to when a file carries
     * no title tag, which is how the player came to show "1a014366658c" as a song. A real title
     * can be short and wordless ("7am", "1985"), so the rule needs all three: long, one token,
     * and hex digits only.
     */
    private val machineName = Regex("^[0-9a-f]{8,}$")

    /**
     * The other shape a machine name takes in a real library: a recorder's file name, like
     * "AUD-20261201-WA0083". One token, no words, a long run of digits inside it.
     */
    private val recordedFileName = Regex("^[A-Z0-9][A-Z0-9_-]*[0-9]{6,}[A-Z0-9_-]*$")

    private fun norm(value: String?): String = (value ?: "")
        .trim()
        .lowercase()
        // Arabic diacritics and tatweel are invisible in a comparison but not in a diff.
        .replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace(Regex("\\s+"), " ")

    /** True for an empty value, a placeholder, or a site/download name. */
    fun isNoise(value: String?): Boolean {
        val n = norm(value)
        if (n in placeholders) return true
        if (machineName.matches(n) || recordedFileName.matches(n.uppercase())) return true
        return noise.any { n.contains(it) }
    }

    /**
     * The name to stand as the title. If the title is only a site name and the artist is real, the
     * artist is the name; otherwise the title is.
     */
    fun name(title: String?, artist: String?): String {
        val t = (title ?: "").trim()
        if (t.isNotEmpty() && !isNoise(t)) return t
        val a = (artist ?: "").trim()
        return if (!isNoise(a)) a else t
    }

    /**
     * The name line, or null when neither tag carries anything a person can read - which is what
     * an untagged file looks like: the id MediaStore made up, and no artist. Callers say "untitled"
     * in their own words rather than printing the id.
     */
    fun readableName(title: String?, artist: String?): String? {
        val value = name(title, artist).trim()
        return if (value.isEmpty() || isNoise(value)) null else value
    }

    /**
     * The second line, or null when it would only repeat the first line or say nothing useful.
     * Callers that need a fixed height should reserve the line rather than render a placeholder.
     */
    fun secondLine(title: String?, second: String?): String? {
        val value = (second ?: "").trim()
        if (isNoise(value)) return null
        // Compared against what the title line actually says, not against the raw title: when the
        // title is a machine name the name line falls back to the artist, and the artist must not
        // then be printed a second time underneath it.
        if (norm(value) == norm(name(title, second))) return null
        if (norm(value) == norm(name(title, null))) return null
        if (norm(value) == norm(title)) return null
        return value
    }
}
