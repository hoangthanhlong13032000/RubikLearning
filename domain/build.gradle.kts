// Tầng domain: Kotlin thuần, không phụ thuộc Android. Chứa mô hình khối, quy tắc nghiệp vụ,
// interface repository và use case. Mọi module khác phụ thuộc vào đây, không có chiều ngược lại.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
}

dependencies {
    api(libs.kotlinx.coroutines.core) // Flow trong interface repository
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
