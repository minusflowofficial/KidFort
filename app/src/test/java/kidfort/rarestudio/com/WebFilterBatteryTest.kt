package kidfort.rarestudio.com

import kidfort.rarestudio.com.util.Battery
import kidfort.rarestudio.com.util.Subscription
import kidfort.rarestudio.com.util.WebFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebFilterTest {
    @Test fun keywordBlocksHostnameOnly() {
        assertTrue(WebFilter.isBlockedByKeyword("www.example-porn.com", WebFilter.DEFAULT_BLOCKED_KEYWORDS))
        assertTrue(WebFilter.isBlockedByKeyword("casino.example.com", WebFilter.DEFAULT_BLOCKED_KEYWORDS))
        assertFalse(WebFilter.isBlockedByKeyword("www.learn.example.com", WebFilter.DEFAULT_BLOCKED_KEYWORDS))
    }

    @Test fun categoryBlocksListedHost() {
        assertTrue(WebFilter.isBlockedByCategory("bad.example.com", setOf("bad.example.com")))
        assertFalse(WebFilter.isBlockedByCategory("good.example.com", setOf("bad.example.com")))
    }

    @Test fun safeSearchForcedForGoogleAndBing() {
        assertTrue(WebFilter.forceSafeSearch("https://www.google.com/search?q=kids").contains("safe=strict"))
        assertTrue(WebFilter.forceSafeSearch("https://www.bing.com/search?q=kids").contains("adlt=strict"))
        assertEquals("https://example.com/page", WebFilter.forceSafeSearch("https://example.com/page"))
    }
}

class BatterySubscriptionTest {
    @Test fun lowBatteryBelow15() {
        assertTrue(Battery.isLowBattery(14))
        assertFalse(Battery.isLowBattery(15))
        assertFalse(Battery.isLowBattery(80))
    }

    @Test fun lowBatteryAlertsOncePerEpisode() {
        assertTrue(Battery.shouldAlert(10, false))
        assertFalse(Battery.shouldAlert(10, true))
        assertFalse(Battery.shouldAlert(50, false))
    }

    @Test fun planCaps() {
        assertEquals(1, Subscription.planById("basic").childCap)
        assertEquals(3, Subscription.planById("premium_family").childCap)
        assertEquals(5, Subscription.planById("premium_plus").childCap)
        assertTrue(Subscription.canAddChild(Subscription.planById("basic"), 0))
        assertFalse(Subscription.canAddChild(Subscription.planById("basic"), 1))
    }

    @Test fun productIds() {
        assertEquals("kidfort_basic_monthly", Subscription.planById("basic").monthlyProductId)
        assertEquals("kidfort_premium_plus_yearly", Subscription.planById("premium_plus").yearlyProductId)
    }

    @Test fun entitlementRule() {
        assertTrue(Subscription.isEntitled(true, false, true))
        assertTrue(Subscription.isEntitled(false, true, true))
        assertFalse(Subscription.isEntitled(false, false, true))
        assertFalse(Subscription.isEntitled(false, null, false))
    }
}
