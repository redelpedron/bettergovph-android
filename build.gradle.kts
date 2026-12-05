// Plugins are declared here once and applied per module. AGP 9 compiles
// Kotlin itself (built-in Kotlin), so there is no kotlin-android plugin; the
// compose and serialization plugins pin the Kotlin version for the build.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
