package kidfort.rarestudio.com.util

/**
 * Web filter matching (PRD FR-20 to FR-23), strengthened in
 * round 10 item 83.
 *
 * Matching is on hostnames only, never on page content. Three
 * layers, checked in order:
 *
 * 1. Blocked domains: well-known adult and gambling sites. A
 *    host matches when it is the domain itself or any subdomain
 *    of it, so www.pornhub.com, m.xvideos.com and
 *    static.bet365.com are all caught.
 * 2. Blocked keywords: the host is split into labels on dots
 *    and dashes, and a keyword matches when a label starts with
 *    it, so pornhub.com and sexchat.app are caught, while
 *    essex.com is not, because no label starts with a blocked
 *    keyword there.
 * 3. Parent custom sites: the parent adds their own blocked
 *    sites in Controls, stored in DataStore and passed in as
 *    [blockedHosts]. They match the same subdomain way as the
 *    built-in domain list.
 *
 * The filter runs in the VPN service on plain DNS (UDP port 53)
 * for the whole phone, so it covers the browser and the
 * in-app browsers of other apps alike. It cannot see DNS over
 * HTTPS, hardcoded DNS to an unlisted server, cached DNS
 * records, or IPv6. Those limits are stated on the Controls
 * screen, not hidden.
 */
object WebFilter {
    /** Adult keywords. Kept apart from gambling so each category
     * can be switched on and off on its own (round 17 item 106). */
    val ADULT_KEYWORDS = listOf(
        "porn", "porno", "xxx", "sex", "nude", "erotic",
        "onlyfans", "hentai", "escort", "camgirl"
    )
    val GAMBLING_KEYWORDS = listOf(
        "casino", "betting", "gambling", "poker", "slots"
    )
    val DEFAULT_BLOCKED_KEYWORDS = ADULT_KEYWORDS + GAMBLING_KEYWORDS

    /**
     * Well-known adult and gambling domains. This is a block
     * list of hostnames, not page content, and it is not a
     * complete list of the internet: new sites appear daily, so
     * the keyword layer and the parent custom sites exist for
     * the ones not listed here.
     */
    val ADULT_DOMAINS = listOf(
        "pornhub.com", "pornhubpremium.com", "xvideos.com",
        "xnxx.com", "xhamster.com", "xhamsterlive.com",
        "redtube.com", "youporn.com", "brazzers.com",
        "tube8.com", "beeg.com", "eporner.com",
        "spankbang.com", "tnaflix.com", "drtuber.com",
        "nudevista.com", "porn300.com", "xvideos2.com",
        "onlyfans.com", "chaturbate.com", "stripchat.com",
        "livejasmin.com", "cam4.com", "bongacams.com",
        "myfreecams.com", "camsoda.com", "flirt4free.com"
    )
    val GAMBLING_DOMAINS = listOf(
        "bet365.com", "1xbet.com", "stake.com",
        "betway.com", "888casino.com", "pokerstars.com",
        "williamhill.com", "betfair.com", "unibet.com",
        "draftkings.com", "fanduel.com", "bwin.com"
    )
    val DEFAULT_BLOCKED_DOMAINS = ADULT_DOMAINS + GAMBLING_DOMAINS

    fun hostOf(urlOrHost: String): String =
        urlOrHost.trim().lowercase()
            .removePrefix("https://").removePrefix("http://")
            .substringBefore("/").substringBefore("?").substringBefore(":")
            .removePrefix("www.")

    /** True when the hostname is the domain itself or a subdomain of it. */
    fun isBlockedDomain(host: String, domains: List<String>): Boolean {
        val h = hostOf(host)
        if (h.isBlank()) return false
        return domains.any { d ->
            val domain = hostOf(d)
            domain.isNotBlank() && (h == domain || h.endsWith(".$domain"))
        }
    }

    /** True when a host label starts with a blocked keyword. */
    fun isBlockedByKeyword(host: String, keywords: List<String>): Boolean {
        val h = hostOf(host)
        if (h.isBlank()) return false
        val labels = h.split(".", "-").filter { it.isNotBlank() }
        return keywords.any { kw ->
            val keyword = kw.trim().lowercase()
            keyword.isNotBlank() && labels.any { it.startsWith(keyword) }
        }
    }

    /** True when the hostname is in a blocked domain list (subdomains included). */
    fun isBlockedByCategory(host: String, blockedHosts: Set<String>): Boolean =
        isBlockedDomain(host, blockedHosts.toList())

    fun isBlocked(host: String, keywords: List<String>, blockedHosts: Set<String>): Boolean =
        isBlocked(host, keywords, blockedHosts, adultBlocked = true, gamblingBlocked = true)

    /**
     * Round 17 item 106: category-aware check. The VPN filter
     * calls this one with the parent's category switches, so
     * turning a category off really stops blocking it.
     */
    fun isBlocked(
        host: String,
        keywords: List<String>,
        blockedHosts: Set<String>,
        adultBlocked: Boolean,
        gamblingBlocked: Boolean
    ): Boolean {
        val domains = buildList {
            if (adultBlocked) addAll(ADULT_DOMAINS)
            if (gamblingBlocked) addAll(GAMBLING_DOMAINS)
        }
        val words = buildList {
            if (adultBlocked) addAll(ADULT_KEYWORDS)
            if (gamblingBlocked) addAll(GAMBLING_KEYWORDS)
        }
        // The passed-in keywords are the legacy combined list; the
        // category lists above are what actually decides, so a
        // switched-off category is never blocked by a stale list.
        return isBlockedDomain(host, domains) ||
            isBlockedByKeyword(host, words) ||
            isBlockedByCategory(host, blockedHosts)
    }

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
