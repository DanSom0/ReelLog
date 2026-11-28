// Top-level build file for ReelLog.
// Declares every Gradle plugin the app module uses, with "apply false" so the version is
// resolved once here (from libs.versions.toml) and each module chooses what to apply.
// No Kotlin Android plugin: AGP 9 compiles Kotlin itself (built-in Kotlin).
// Reference: GenAI see prompt (P1) in report
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
