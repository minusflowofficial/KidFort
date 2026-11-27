package kidfort.rarestudio.com.util

/**
 * Web filter matching (PRD FR-20 to FR-23).
 * Matching is on hostnames only, never on page content. The app must
 * state that honestly. Blocked domains return no result; allowed
 * traffic is forwarded. Known bypass limits are stated in the UI:
 * hardcoded DNS, DNS over HTTPS, cached records, no IPv6 in v1.
 */
object WebFilter {
    val DEFAULT_BLOCKED_KEYWORDS = listOf("porn", "xxx", "casino", "betting", "gambling")

    fun hostOf(urlOrHost: String): String =
        urlOrHost.trim().lowercase()
            .removePrefix("https://").removePrefix("http://")
            .substringBefore("/").substringBefore("?").substringBefore(":")

    /** True when the hostname contains a blocked keyword. */
    fun isBlockedByKeyword(host: String, keywords: List<String>): Boolean {
        val h = hostOf(host)
        return keywords.any { kw -> kw.isNotBlank() && h.contains(kw.lowercase()) }
    }

    /** True when the hostname is in a blocked category list. */
    fun isBlockedByCategory(host: String, blockedHosts: Set<String>): Boolean =
        hostOf(host) in blockedHosts.map { hostOf(it) }.toSet()

    fun isBlocked(host: String, keywords: List<String>, blockedHosts: Set<String>): Boolean =
        isBlockedByKeyword(host, keywords) || isBlockedByCategory(host, blockedHosts)

    /** SafeSearch forcing: add the SafeSearch parameter for known search engines. */
    fun forceSafeSearch(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains("google.") && !lower.contains("safe=strict") -> appendParam(url, "safe=strict")
            lower.contains("bing.com") && !lower.contains("adlt=strict") -> appendParam(url, "adlt=strict")
            lower.contains("yahoo.com") && !lower.contains("vm=p") -> appendParam(url, "vm=p")
            else -> url
        }
    }

    private fun appendParam(url: String, param: String): String =
        if (url.contains("?")) "$url&$param" else "$url?$param"
}
