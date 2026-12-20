plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core"))
    implementation(libs.sqlite.jdbc)
    testImplementation(libs.junit)
}

application { mainClass.set("com.elgansayer.renshuuislands.contentgen.MainKt") }
