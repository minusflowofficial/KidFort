package kidfort.rarestudio.com.data.sync

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

/**
 * Firebase profile and PIN backup (round 10 items 76-78, $0 on the
 * Spark free plan, project kidfort-dac9d, under the parent Firebase
 * Auth login).
 *
 * Item 76, profile photo: the parent picks a photo once. It is
 * uploaded to Firebase Storage at
 * parents/{uid}/profile/photo.jpg, and its download URL is stored
 * in Firestore at parents/{uid}/profile (photoUrl, updatedAt).
 * The app also keeps a local cached copy, so the photo shows
 * offline and after a restart, and a fresh phone downloads it
 * from the URL on sign in. No more updating the photo again and
 * again: one pick, saved to the account.
 *
 * Item 77, PIN survives reinstall: the salted SHA-256 PIN hash
 * and its salt are stored in Firestore at
 * parents/{uid}/security/pin (pinHash, pinSalt, updatedAt), next
 * to the local DataStore copy. On a fresh install the app asks
 * for the existing PIN instead of letting the parent set a new
 * one freely: when the local PIN is missing and the parent is
 * signed in, the hash is restored from the account. Only the
 * salted hash is stored, never the plain PIN, in the cloud or
 * locally.
 *
 * Item 78, PIN reset by ID card plus selfie: the ID photo and
 * the selfie are uploaded to Storage at
 * parents/{uid}/verification/id.jpg and selfie.jpg, and a request
 * is written to Firestore at verificationRequests/{uid} with
 * status "pending". No raw government ID or face image is stored
 * plain in the app: the bytes live only in the parent's own
 * Storage folder, and the reset is NOT granted by the upload
 * alone. A reviewer must approve the request (the admin panel
 * for that review does not exist yet), so this is a backend-gated
 * step, not an automatic unlock. Biometric reset is the path
 * that works at once, on the phone itself.
 *
 * Honest limits: Firestore and Storage security rules are NOT set
 * from here. The console rules for project kidfort-dac9d must
 * allow a signed-in user to read and write only under
 * parents/{their own uid} and to create their own
 * verificationRequests/{uid}, or these calls fail and the app
 * keeps working local-only. Every call here is best effort and
 * never throws: no signed-in user, no network, or denied rules
 * just mean no cloud save, never a crash.
 */
object FirebaseProfileSync {

    private fun db(): FirebaseFirestore? = try {
        FirebaseFirestore.getInstance()
    } catch (e: Exception) { null }

    private fun storage(): FirebaseStorage? = try {
        FirebaseStorage.getInstance()
    } catch (e: Exception) { null }

    /** The signed-in parent uid, or null when nobody is signed in. */
    fun currentUid(): String? = try {
        FirebaseAuth.getInstance().currentUser?.uid
    } catch (e: Exception) { null }

    private fun profileDoc(parentUid: String) =
        db()?.collection("parents")?.document(parentUid)?.collection("profile")?.document("main")

    private fun pinDoc(parentUid: String) =
        db()?.collection("parents")?.document(parentUid)?.collection("security")?.document("pin")

    /**
     * Uploads the parent profile photo (JPEG bytes) and stores its
     * download URL in Firestore. Returns the download URL, or null
     * when the upload or the Firestore write failed.
     */
    suspend fun uploadProfilePhoto(parentUid: String, jpegBytes: ByteArray): String? = try {
        val store = storage() ?: return null
        val ref = store.reference.child("parents/$parentUid/profile/photo.jpg")
        ref.putBytes(jpegBytes).await()
        val url = ref.downloadUrl.await().toString()
        profileDoc(parentUid)?.set(
            mapOf("photoUrl" to url, "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        )?.await()
        url
    } catch (e: Exception) { null }

    /** The profile photo download URL stored for this parent, or null when none is saved. */
    suspend fun fetchProfilePhotoUrl(parentUid: String): String? = try {
        val snap = profileDoc(parentUid)?.get()?.await() ?: return null
        snap.getString("photoUrl")
    } catch (e: Exception) { null }

    /**
     * Round 18 item 112: uploads the registration selfie to
     * Firebase Storage under the parent account and records its
     * download URL on the profile document, so the selfie
     * survives a reinstall and a phone change. Returns the URL,
     * or null when the upload failed. The local cached copy is
     * still the one shown first. Honest limit: this is a stored
     * verification photo, not a face template. KidFort never
     * compares two faces, so the selfie alone never unlocks.
     */
    suspend fun uploadParentSelfie(parentUid: String, jpegBytes: ByteArray): String? = try {
        val store = storage() ?: return null
        val ref = store.reference.child("parents/$parentUid/profile/selfie.jpg")
        ref.putBytes(jpegBytes).await()
        val url = ref.downloadUrl.await().toString()
        profileDoc(parentUid)?.set(
            mapOf("selfieUrl" to url, "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        )?.await()
        url
    } catch (e: Exception) { null }

    /** The registration selfie download URL stored for this parent, or null when none is saved. */
    suspend fun fetchParentSelfieUrl(parentUid: String): String? = try {
        val snap = profileDoc(parentUid)?.get()?.await() ?: return null
        snap.getString("selfieUrl")
    } catch (e: Exception) { null }

    /**
     * Round 18 item 112: stores a selfie taken at unlock time as
     * a dated verification record under the parent account, so
     * the parent has a record of who unlocked the app. The file
     * name carries the time, so records never overwrite each
     * other. Best effort: returns false when the upload failed.
     * The record never unlocks anything on its own; the PIN is
     * still required, because KidFort does no face match.
     */
    suspend fun uploadSelfieUnlockRecord(parentUid: String, jpegBytes: ByteArray): Boolean = try {
        val store = storage() ?: return false
        val ref = store.reference.child(
            "parents/$parentUid/verification/selfie-unlock-${System.currentTimeMillis()}.jpg"
        )
        ref.putBytes(jpegBytes).await()
        true
    } catch (e: Exception) { false }

    /**
     * Saves the salted PIN hash and salt to the parent account, so
     * the PIN survives a reinstall. Returns false when the write
     * failed; the local DataStore copy is still the unlock source.
     */
    suspend fun savePinToCloud(parentUid: String, hash: String, salt: String): Boolean = try {
        pinDoc(parentUid)?.set(
            mapOf(
                "pinHash" to hash,
                "pinSalt" to salt,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )?.await()
        true
    } catch (e: Exception) { false }

    /** The PIN hash and salt stored for this parent, or null when none is saved. */
    suspend fun fetchPinFromCloud(parentUid: String): Pair<String, String>? = try {
        val snap = pinDoc(parentUid)?.get()?.await() ?: return null
        val hash = snap.getString("pinHash") ?: return null
        val salt = snap.getString("pinSalt") ?: return null
        hash to salt
    } catch (e: Exception) { null }

    /**
     * Submits an ID card plus selfie verification request for a PIN
     * reset. Both photos are uploaded to the parent's own Storage
     * folder, and a pending request is written to Firestore. The
     * request is NOT an automatic reset: it waits for review.
     * Returns false when either upload or the Firestore write
     * failed.
     */
    suspend fun submitVerificationRequest(
        parentUid: String,
        idPhotoBytes: ByteArray,
        selfieBytes: ByteArray
    ): Boolean = try {
        val store = storage() ?: return false
        val idRef = store.reference.child("parents/$parentUid/verification/id.jpg")
        idRef.putBytes(idPhotoBytes).await()
        val idUrl = idRef.downloadUrl.await().toString()
        val selfieRef = store.reference.child("parents/$parentUid/verification/selfie.jpg")
        selfieRef.putBytes(selfieBytes).await()
        val selfieUrl = selfieRef.downloadUrl.await().toString()
        db()?.collection("verificationRequests")?.document(parentUid)?.set(
            mapOf(
                "status" to "pending",
                "idPhotoUrl" to idUrl,
                "selfieUrl" to selfieUrl,
                "requestedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )?.await()
        true
    } catch (e: Exception) { false }

    /** The status of this parent's verification request ("pending", "approved", "rejected"), or null when none exists. */
    suspend fun fetchVerificationStatus(parentUid: String): String? = try {
        val snap = db()?.collection("verificationRequests")?.document(parentUid)?.get()?.await() ?: return null
        snap.getString("status")
    } catch (e: Exception) { null }
}
