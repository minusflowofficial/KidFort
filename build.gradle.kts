// Top-level build file for KidFort, Play Store track only.
// Milestone 1: app shell, 5-button parent navigation, child protected screen,
// offline-first storage and enforcement scaffolding. No hidden mode, no
// SMS/call/message reading, no telephony permissions.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.google.services) apply false
}
