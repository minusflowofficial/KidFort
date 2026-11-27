package kidfort.rarestudio.com.util

/**
 * Low-battery alert (PRD FR-33, P1) and SOS queueing (PRD FR-32).
 * Pure logic, unit tested. The alert is created on the child device
 * and delivered through sync; if the network is down it is queued
 * and sent on reconnect, never lost.
 */
object Battery {
    const val LOW_BATTERY_THRESHOLD_PERCENT = 15

    fun isLowBattery(levelPercent: Int): Boolean = levelPercent < LOW_BATTERY_THRESHOLD_PERCENT

    /** Only alert once per low-battery episode, not on every check. */
    fun shouldAlert(levelPercent: Int, alreadyAlerted: Boolean): Boolean =
        isLowBattery(levelPercent) && !alreadyAlerted
}

object SyncQueue {
    enum class ItemType { SOS, ALERT, USAGE, REQUEST, RULE }

    data class QueuedItem(val id: String, val type: ItemType, val childId: String, val payload: String)

    /** Items stay queued until sync succeeds. Failed sync never loses data. */
    fun pendingAfterFailedSync(queued: List<QueuedItem>): List<QueuedItem> = queued

    fun removeSynced(queued: List<QueuedItem>, syncedIds: Set<String>): List<QueuedItem> =
        queued.filterNot { it.id in syncedIds }
}
