package kidfort.rarestudio.com.util

/**
 * Subscription plans and entitlement (PRD Section 10).
 * Google Play Billing is the source of truth for payment. Prices are
 * set in Play Console, not in code. The owner API is the source of
 * truth for owner grants, manual activation, expiry and upgrades.
 * Entitlement rule: entitled if the Play purchase is active OR the
 * API status is active. If the API is unreachable, the last known
 * Play entitlement stands, so a paying user is never locked out by
 * a network failure. If the API says expired and Play has no active
 * purchase, the account returns to Basic.
 * No real purchase flow is wired in this milestone. This is UI-only
 * until Play Billing is wired and the products exist in Play Console.
 */
data class PlanInfo(
    val id: String,
    val name: String,
    val childCap: Int,
    val monthlyProductId: String,
    val yearlyProductId: String
)

object Subscription {
    val PLANS = listOf(
        PlanInfo("basic", "Basic", 1, "kidfort_basic_monthly", "kidfort_basic_yearly"),
        PlanInfo("premium_family", "Premium Family", 3, "kidfort_premium_family_monthly", "kidfort_premium_family_yearly"),
        PlanInfo("premium_plus", "Premium Plus", 5, "kidfort_premium_plus_monthly", "kidfort_premium_plus_yearly")
    )

    fun planById(id: String): PlanInfo = PLANS.firstOrNull { it.id == id } ?: PLANS[0]

    fun canAddChild(plan: PlanInfo, currentChildCount: Int): Boolean =
        currentChildCount < plan.childCap

    /** Entitlement rule from PRD Section 10. */
    fun isEntitled(playActive: Boolean, apiActive: Boolean?, apiReachable: Boolean): Boolean = when {
        playActive -> true
        apiReachable && apiActive == true -> true
        !apiReachable -> playActive
        else -> false
    }

    fun effectivePlan(playActive: Boolean, apiActive: Boolean?, apiReachable: Boolean, apiPlanId: String?): PlanInfo {
        if (!isEntitled(playActive, apiActive, apiReachable)) return PLANS[0]
        if (apiReachable && apiActive == true && apiPlanId != null) return planById(apiPlanId)
        return PLANS[0]
    }
}
