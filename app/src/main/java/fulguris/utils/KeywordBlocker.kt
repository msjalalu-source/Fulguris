package fulguris.utils

import android.net.Uri

/**
 * Blocks searches that contain one of our fixed words.
 * The list is part of the app, there is no way for the user to add, edit or remove words.
 * Only what is searched for is checked, not the whole address, so normal pages are not affected.
 */
object KeywordBlocker {

    /** Blocked words, fixed in the app. */
    private val KEYWORDS = listOf("web", "browser", "online", "hot", "intimate", "adult", "kiss", "video", "anonymous", "anonymity", "18+", "apk")

    /** Address parameters that carry what the user searched for. */
    private val QUERY_PARAMS = setOf(
        "q", "query", "search_query", "search", "s", "p", "text", "k", "wd",
        "keyword", "keywords", "term", "searchterm", "qs", "kw", "find", "ss"
    )

    /** A word matches as a whole word, with an optional plural s or es at the end. */
    private val PATTERNS: List<Regex> = KEYWORDS.map { word ->
        val escaped = Regex.escape(word.lowercase())
        val plural = if (word.last().isLetter()) "(?:s|es)?" else ""
        Regex("(?<![\\p{L}\\p{N}])" + escaped + plural + "(?![\\p{L}\\p{N}])")
    }

    /** How many words are blocked, for the settings page. */
    fun count(): Int = KEYWORDS.size

    private val BYPASS_WORDS = listOf("proxy", "vpn", "unblock", "anonymizer", "hidemyass", "hide.me", "tor2web", "croxy", "hidester", "whoer")

    private val BYPASS_HOSTS = listOf(
        "translate.goog", "translate.google.com", "translate.googleusercontent.com",
        "webcache.googleusercontent.com", "archive.org", "archive.ph", "archive.today",
        "archive.is", "cdn.ampproject.org"
    )

    /** Sites used to get around the blocking: proxies, VPN pages, translate/cache/archive tricks, bare IP addresses. */
    fun isBypassSite(url: String): Boolean {
        return try {
            val host = Uri.parse(url).host?.lowercase() ?: return false
            if (BYPASS_HOSTS.any { host == it || host.endsWith("." + it) }) return true
            if (BYPASS_WORDS.any { host.contains(it) }) return true
            if (host.endsWith(".onion")) return true
            val isIp = host.all { it.isDigit() || it == '.' } && host.count { it == '.' } == 3
            isIp && !(host.startsWith("10.") || host.startsWith("127.") || host.startsWith("192.168.") || host.startsWith("172."))
        } catch (e: Exception) {
            false
        }
    }

    /** True when this address is a web search for a blocked word. */
    fun isBlocked(url: String?): Boolean {
        if (url.isNullOrEmpty()) return false
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        if (isBypassSite(url)) return true
        return try {
            val uri = Uri.parse(url)
            uri.queryParameterNames.any { name ->
                name.lowercase() in QUERY_PARAMS && uri.getQueryParameters(name).any { value ->
                    val text = value.lowercase()
                    PATTERNS.any { it.containsMatchIn(text) }
                }
            }
        } catch (e: Exception) {
            false
        }
    }

    /** The page we show instead of the blocked search. */
    fun blockedPageHtml(): String = "<html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
        "<style>body{margin:0;background:#12151C;color:#E5E7EB;font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;text-align:center}" +
        "h1{font-size:20px;margin:0 0 8px}p{margin:0;color:#9CA3AF;font-size:14px}</style></head>" +
        "<body><div><h1>Blocked</h1><p>This page or search is blocked in this browser.</p></div></body></html>"
}
