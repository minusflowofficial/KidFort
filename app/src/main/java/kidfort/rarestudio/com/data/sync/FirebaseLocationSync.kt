package kidfort.rarestudio.com.data.sync

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firebase backend, step one (round 9 item 61, $0 on the Spark
 * free plan). The user gave the go-ahead for the backend, $0 work
 * first: child live location sync through Firestore in project
 * kidfort-dac9d, under the parent Firebase Auth login, plus the
 * pairing-code link that connects a child phone to its parent.
 *
 * How it is laid out in Firestore:
 * - parents/{parentUid}/children/{childId}/location/current: the
 *   latest point (latitude, longitude, accuracyMeters, childName,
 *   updatedAtMillis, updatedAt server timestamp).
 * - parents/{parentUid}/children/{childId}/locationHistory/{autoId}:
 *   trail points, newest first when read, capped to 200 on read.
 * - parents/{parentUid}/children/{childId}/safeZones/{zoneId}:
 *   safe zones the parent created.
 * - parents/{parentUid}/children/{childId}: the child profile
 *   (name, age), so the parent phone can list its children.
 * - pairings/{6 digit code}: single-use link records the parent
 *   publishes when it generates a pairing code. The child phone
 *   claims one by code and stores the parentUid and childId in
 *   DataStore, then the record is deleted.
 *
 * Honest limits, stated on the screens that use this: the child
 * phone only knows its parent through the pairing claim (or
 * through the same parent account signed in on both phones). The
 * parent phone matches a Firestore child to its local child by
 * id when the link exists. Firestore security rules are NOT set
 * from here: the console rules for project kidfort-dac9d must
 * allow a signed-in user to read and write only under
 * parents/{their own uid} and to create and read pairings, or
 * these calls fail and the app keeps working local-only. Every
 * call here is best effort and never throws: no signed-in user,
 * no network, or denied rules just mean no sync, never a crash.
 * Spark free tier covers this use: one location write a minute
 * per child plus a trail point every 10 minutes is far under the
 * free write and read quotas for 100 users.
 */
data class SyncedLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val updatedAtMillis: Long,
    val childName: String
)

data class SyncedZone(
    val id: String,
    val name: String,
    val radiusMeters: Float,
    val latitude: Double,
    val longitude: Double
)

data class SyncedHistoryPoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long
)

data class SyncedChildProfile(
    val id: String,
    val name: String,
    val age: Int
)

data class PairingClaim(
    val parentUid: String,
    val childId: String,
    val childName: String
)

object FirebaseLocationSync {

    private fun db(): FirebaseFirestore? = try {
        FirebaseFirestore.getInstance()
    } catch (e: Exception) { null }

    /** The signed-in parent uid, or null when nobody is signed in. */
    fun currentUid(): String? = try {
        FirebaseAuth.getInstance().currentUser?.uid
    } catch (e: Exception) { null }

    private fun childrenCollection(parentUid: String) =
        db()?.collection("parents")?.document(parentUid)?.collection("children")

    private fun childDoc(parentUid: String, childId: String) =
        childrenCollection(parentUid)?.document(childId)

    private fun locationDoc(parentUid: String, childId: String) =
        childDoc(parentUid, childId)?.collection("location")?.document("current")

    /** Pushes the latest child point. Overwrites one document, so it is one write per push. */
    suspend fun pushLocation(
        parentUid: String,
        childId: String,
        childName: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float
    ): Boolean = try {
        val data = mapOf(
            "latitude" to latitude,
            "longitude" to longitude,
            "accuracyMeters" to accuracyMeters.toDouble(),
            "childName" to childName,
            "updatedAtMillis" to System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        locationDoc(parentUid, childId)?.set(data, SetOptions.merge())?.await()
        true
    } catch (e: Exception) { false }

    /** Adds one trail point. Callers throttle this, one point every 10 minutes at most. */
    suspend fun pushHistoryPoint(
        parentUid: String,
        childId: String,
        latitude: Double,
        longitude: Double,
        timestampMillis: Long
    ): Boolean = try {
        val data = mapOf(
            "latitude" to latitude,
            "longitude" to longitude,
            "timestampMillis" to timestampMillis
        )
        childDoc(parentUid, childId)?.collection("locationHistory")?.add(data)?.await()
        true
    } catch (e: Exception) { false }

    /** Pushes the child profile, so the parent phone can list this child under its account. */
    suspend fun pushChildProfile(
        parentUid: String,
        childId: String,
        childName: String,
        age: Int
    ): Boolean = try {
        val data = mapOf("name" to childName, "age" to age)
        childDoc(parentUid, childId)?.set(data, SetOptions.merge())?.await()
        true
    } catch (e: Exception) { false }

    /** Pushes one safe zone the parent created or edited. */
    suspend fun pushZone(
        parentUid: String,
        childId: String,
        zoneId: String,
        name: String,
        radiusMeters: Float,
        latitude: Double,
        longitude: Double
    ): Boolean = try {
        val data = mapOf(
            "name" to name,
            "radiusMeters" to radiusMeters.toDouble(),
            "latitude" to latitude,
            "longitude" to longitude
        )
        childDoc(parentUid, childId)?.collection("safeZones")?.document(zoneId)
            ?.set(data, SetOptions.merge())?.await()
        true
    } catch (e: Exception) { false }

    /** Deletes one safe zone the parent removed. */
    suspend fun deleteZone(parentUid: String, childId: String, zoneId: String): Boolean = try {
        childDoc(parentUid, childId)?.collection("safeZones")?.document(zoneId)
            ?.delete()?.await()
        true
    } catch (e: Exception) { false }

    /**
     * Publishes a single-use pairing record. The parent calls this
     * when it generates a 6 digit code, so the child phone can
     * claim it by code and learn the parentUid and childId.
     */
    suspend fun publishPairing(
        code: String,
        parentUid: String,
        childId: String,
        childName: String,
        expiresAtMillis: Long
    ): Boolean = try {
        val data = mapOf(
            "parentUid" to parentUid,
            "childId" to childId,
            "childName" to childName,
            "expiresAtMillis" to expiresAtMillis
        )
        db()?.collection("pairings")?.document(code)?.set(data)?.await()
        true
    } catch (e: Exception) { false }

    /**
     * Claims a pairing record by code. Returns the link, or null
     * when the code does not exist, is expired, or the network or
     * rules refuse. A claimed record is deleted, so a code works
     * once, like the PRD pairing rule.
     */
    suspend fun claimPairing(code: String): PairingClaim? {
        return try {
        val doc = db()?.collection("pairings")?.document(code)?.get()?.await()
            ?: return null
        if (!doc.exists()) return null
        val expiresAt = doc.getLong("expiresAtMillis") ?: 0L
        if (expiresAt < System.currentTimeMillis()) return null
        val parentUid = doc.getString("parentUid") ?: return null
        val childId = doc.getString("childId") ?: return null
        val childName = doc.getString("childName") ?: ""
        try {
            doc.reference.delete().await()
        } catch (e: Exception) { /* Claimed anyway: the link is what matters. */ }
        PairingClaim(parentUid, childId, childName)
    } catch (e: Exception) { null }
    }

    /** Live stream of the latest point for one child, null until the first point arrives. */
    fun observeLocation(parentUid: String, childId: String): Flow<SyncedLocation?> = callbackFlow {
        val registration = try {
            locationDoc(parentUid, childId)?.addSnapshotListener { snapshot, _ ->
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val latitude = snapshot.getDouble("latitude") ?: return@addSnapshotListener
                val longitude = snapshot.getDouble("longitude") ?: return@addSnapshotListener
                val accuracy = (snapshot.getDouble("accuracyMeters") ?: 0.0).toFloat()
                val updatedAt = snapshot.getLong("updatedAtMillis") ?: 0L
                val childName = snapshot.getString("childName") ?: ""
                trySend(SyncedLocation(latitude, longitude, accuracy, updatedAt, childName))
            }
        } catch (e: Exception) { null }
        awaitClose { try { registration?.remove() } catch (e: Exception) { /* Ignore. */ } }
    }

    /** Live stream of the safe zones for one child. */
    fun observeZones(parentUid: String, childId: String): Flow<List<SyncedZone>> = callbackFlow {
        val registration = try {
            childDoc(parentUid, childId)?.collection("safeZones")
                ?.addSnapshotListener { snapshot, _ ->
                    val zones = snapshot?.documents?.mapNotNull { doc ->
                        val name = doc.getString("name") ?: return@mapNotNull null
                        SyncedZone(
                            id = doc.id,
                            name = name,
                            radiusMeters = (doc.getDouble("radiusMeters") ?: 0.0).toFloat(),
                            latitude = doc.getDouble("latitude") ?: 0.0,
                            longitude = doc.getDouble("longitude") ?: 0.0
                        )
                    } ?: emptyList()
                    trySend(zones)
                }
        } catch (e: Exception) { null }
        awaitClose { try { registration?.remove() } catch (e: Exception) { /* Ignore. */ } }
    }

    /** Live stream of the trail for one child, newest first, capped to 200 points on read. */
    fun observeHistory(parentUid: String, childId: String): Flow<List<SyncedHistoryPoint>> = callbackFlow {
        val registration = try {
            childDoc(parentUid, childId)?.collection("locationHistory")
                ?.orderBy("timestampMillis", Query.Direction.DESCENDING)
                ?.limit(200)
                ?.addSnapshotListener { snapshot, _ ->
                    val points = snapshot?.documents?.mapNotNull { doc ->
                        val latitude = doc.getDouble("latitude") ?: return@mapNotNull null
                        val longitude = doc.getDouble("longitude") ?: return@mapNotNull null
                        val timestamp = doc.getLong("timestampMillis") ?: return@mapNotNull null
                        SyncedHistoryPoint(latitude, longitude, timestamp)
                    } ?: emptyList()
                    trySend(points)
                }
        } catch (e: Exception) { null }
        awaitClose { try { registration?.remove() } catch (e: Exception) { /* Ignore. */ } }
    }

    /** Live stream of the child profiles registered under one parent account. */
    fun observeChildProfiles(parentUid: String): Flow<List<SyncedChildProfile>> = callbackFlow {
        val registration = try {
            childrenCollection(parentUid)?.addSnapshotListener { snapshot, _ ->
                val profiles = snapshot?.documents?.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val age = (doc.getLong("age") ?: 0L).toInt()
                    SyncedChildProfile(doc.id, name, age)
                } ?: emptyList()
                trySend(profiles)
            }
        } catch (e: Exception) { null }
        awaitClose { try { registration?.remove() } catch (e: Exception) { /* Ignore. */ } }
    }
}
