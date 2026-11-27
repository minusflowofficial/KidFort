package kidfort.rarestudio.com.data.repository

import kidfort.rarestudio.com.data.local.AlertEntity
import kidfort.rarestudio.com.data.local.AppRule
import kidfort.rarestudio.com.data.local.ChildProfile
import kidfort.rarestudio.com.data.local.DailyUsage
import kidfort.rarestudio.com.data.local.PairingCode
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.SafeZone
import kidfort.rarestudio.com.data.local.LocationPoint
import kidfort.rarestudio.com.data.local.InstallRequest
import kidfort.rarestudio.com.data.local.SyncQueueItem
import kidfort.rarestudio.com.util.Reports
import kidfort.rarestudio.com.util.Subscription
import kotlinx.coroutines.flow.first
import kidfort.rarestudio.com.util.PairingCode as PairingRules
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Plan caps enforced by the product, not by trust (PRD Section 10). */
enum class Plan(val childCap: Int) { BASIC(1), PREMIUM_FAMILY(3), PREMIUM_PLUS(5) }

class ChildRepository(private val db: KidFortDatabase, private val plan: Plan = Plan.BASIC) {
    fun observeChildren(): Flow<List<ChildProfile>> = db.childDao().observeChildren()
    suspend fun getChild(id: String) = db.childDao().getChild(id)
    suspend fun addChild(name: String, age: Int): Result<ChildProfile> {
        val existing = db.childDao().observeChildren().first()
        val cap = Subscription.planById("basic").childCap
        // Plan cap is enforced here, not by trust. The caller passes the
        // current plan cap via addChildWithPlan when a paid plan applies.
        if (existing.size >= cap) {
            return Result.failure(IllegalStateException("Child limit reached for this plan."))
        }
        val child = ChildProfile(id = UUID.randomUUID().toString(), name = name, age = age)
        db.childDao().upsert(child)
        return Result.success(child)
    }
    suspend fun addChildWithPlan(name: String, age: Int, planId: String): Result<ChildProfile> {
        val existing = db.childDao().observeChildren().first()
        val plan = Subscription.planById(planId)
        if (!Subscription.canAddChild(plan, existing.size)) {
            return Result.failure(IllegalStateException("Child limit reached for ${plan.name}."))
        }
        val child = ChildProfile(id = UUID.randomUUID().toString(), name = name, age = age)
        db.childDao().upsert(child)
        return Result.success(child)
    }
    suspend fun update(child: ChildProfile) = db.childDao().update(child)
    suspend fun setLocked(child: ChildProfile, locked: Boolean) =
        db.childDao().update(child.copy(isLocked = locked))
    suspend fun setInternetPaused(child: ChildProfile, paused: Boolean) =
        db.childDao().update(child.copy(internetPaused = paused))
    suspend fun grantRewardMinutes(child: ChildProfile, minutes: Int) =
        db.childDao().update(child.copy(rewardMinutesToday = child.rewardMinutesToday + minutes))
}

class UsageRepository(private val db: KidFortDatabase) {
    suspend fun usageForDay(childId: String, date: String): List<DailyUsage> =
        db.usageDao().usageForDay(childId, date)
    suspend fun totalMinutesForDay(childId: String, date: String): Int =
        usageForDay(childId, date).sumOf { it.minutesUsed }
    suspend fun saveUsage(rows: List<DailyUsage>) = db.usageDao().upsertAll(rows)
    suspend fun recentUsage(childId: String): List<DailyUsage> =
        db.usageDao().recentUsage(childId)
    /** Real weekly report from stored rows. Never a sentence in place of a report. */
    suspend fun weeklyReport(childId: String, alerts: List<AlertEntity>, blockedAttempts: Int, appNames: Map<String, String> = emptyMap()) =
        Reports.generateWeeklyReport(childId, recentUsage(childId), alerts, blockedAttempts, appNames)
}

class AlertRepository(private val db: KidFortDatabase) {
    fun observeAlerts(): Flow<List<AlertEntity>> = db.alertDao().observeAlerts()
    suspend fun add(alert: AlertEntity) = db.alertDao().insert(alert)
    suspend fun markRead(id: String) = db.alertDao().markRead(id)
}

class ZoneRepository(private val db: KidFortDatabase) {
    fun observeZones(childId: String): Flow<List<SafeZone>> = db.zoneDao().observeZones(childId)
    suspend fun save(zone: SafeZone) = db.zoneDao().upsert(zone)
    suspend fun delete(id: String) = db.zoneDao().delete(id)
}

class AppRuleRepository(private val db: KidFortDatabase) {
    fun observeRules(childId: String): Flow<List<AppRule>> = db.appRuleDao().observeRules(childId)
    suspend fun setBlocked(childId: String, packageName: String, appName: String, blocked: Boolean) =
        db.appRuleDao().upsert(AppRule(packageName, childId, appName, blocked))
}

/**
 * Pairing repository.
 * UI-ONLY / PLACEHOLDER in Milestone 1: local format and expiry checks run
 * here, but real verification must call POST /v1/pairing/verify on the
 * deployed backend. Until the backend is deployed, pairing cannot be
 * verified across devices and the UI must say so. No code is ever accepted
 * on format alone in production.
 */
class PairingRepository(private val db: KidFortDatabase) {
    suspend fun createLocalCode(childId: String, nowMillis: Long): PairingCode {
        val code = (100000..999999).random().toString()
        val record = PairingCode(code, childId, nowMillis, PairingRules.expiresAt(nowMillis))
        db.pairingDao().insert(record)
        return record
    }

    suspend fun verifyLocal(code: String, nowMillis: Long): Boolean {
        if (PairingRules.validateFormat(code) != PairingRules.Validation.ValidFormat) return false
        val record = db.pairingDao().getCode(code) ?: return false
        if (record.used) return false
        if (PairingRules.isExpired(record.createdMillis, nowMillis)) return false
        db.pairingDao().update(record.copy(used = true))
        return true
    }
}

class LocationHistoryRepository(private val db: KidFortDatabase) {
    suspend fun addPoint(point: LocationPoint) = db.locationDao().insert(point)
    suspend fun historyForChild(childId: String): List<LocationPoint> =
        db.locationDao().historyForChild(childId)
    suspend fun historyForDay(childId: String, date: String): List<LocationPoint> =
        db.locationDao().historyForDay(childId, date)
    /** Trail grouped by day, oldest first within each day. */
    suspend fun trailByDay(childId: String): Map<String, List<LocationPoint>> =
        historyForChild(childId).groupBy { it.date }.toSortedMap()
}

class InstallApprovalRepository(private val db: KidFortDatabase) {
    fun observeRequests(childId: String): Flow<List<InstallRequest>> =
        db.installRequestDao().observeRequests(childId)
    suspend fun submitRequest(childId: String, appName: String, packageName: String): InstallRequest {
        val request = InstallRequest(UUID.randomUUID().toString(), childId, appName, packageName, "PENDING", System.currentTimeMillis())
        db.installRequestDao().insert(request)
        return request
    }
    suspend fun approve(id: String) = db.installRequestDao().setStatus(id, "APPROVED")
    suspend fun reject(id: String) = db.installRequestDao().setStatus(id, "REJECTED")
}

class SyncQueueRepository(private val db: KidFortDatabase) {
    suspend fun queue(childId: String, type: String, payload: String): SyncQueueItem {
        val item = SyncQueueItem(UUID.randomUUID().toString(), childId, type, payload, System.currentTimeMillis(), false)
        db.syncQueueDao().insert(item)
        return item
    }
    suspend fun pending(): List<SyncQueueItem> = db.syncQueueDao().pending()
    suspend fun markSynced(id: String) = db.syncQueueDao().markSynced(id)
}
