plugins {
    alias(libs.plugins.android.application) apply false
    // AGP ya compila Kotlin por su cuenta, pero con una versión anterior a la que exige Firebase.
    // Declararlo aquí, sin aplicarlo en app/, hace que use la indicada en libs.versions.toml.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
}
