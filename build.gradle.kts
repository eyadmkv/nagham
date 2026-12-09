// Root build. Nothing is applied here; every plugin is declared by the module
// that uses it, so a future library module does not inherit the application's.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
