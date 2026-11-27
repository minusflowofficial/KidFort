package kidfort.rarestudio.com.data.local

/**
 * Child-side visibility split.
 *
 * PLAY STORE TRACK (this build): the child side MUST stay visible
 * and transparent. The child sees the protected screen and knows
 * protection is on. There is no hidden icon, no disguised name, and
 * no secret reveal. This is a policy red line in PRD Section 11.
 *
 * DIRECT APK TRACK ONLY: a parent-controlled visibility setting may
 * exist in a separate Direct APK build, with explicit parent consent
 * during setup. It defaults to visible. It must NEVER be merged
 * into the Play build, and it must never be enabled by default.
 *
 * Milestone 1 implements the Play rule only: the flag below exists
 * so the split is recorded in one place, but it is forced to false
 * in the Play build and the Settings screen explains why. The
 * Direct APK build would read a build flavour flag; no such flavour
 * exists in this project yet, and none should be added without an
 * explicit owner decision and a separate policy review.
 */
enum class DistributionTrack { PLAY, DIRECT_APK }

object VisibilityPolicy {
    const val PLAY_TRACK_IS_ALWAYS_VISIBLE = true

    /** Play build: always visible, regardless of any stored preference. */
    fun isChildVisible(track: DistributionTrack, parentRequestedHidden: Boolean): Boolean =
        when (track) {
            DistributionTrack.PLAY -> true
            DistributionTrack.DIRECT_APK -> !parentRequestedHidden
        }

    /** The visibility toggle must not be shown in the Play build. */
    fun showVisibilitySetting(track: DistributionTrack): Boolean =
        track == DistributionTrack.DIRECT_APK
}
