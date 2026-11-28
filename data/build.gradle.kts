// Tầng data: hiện thực các interface repository của domain bằng nguồn dữ liệu Android
// (DataStore; sau này thêm assets JSON cho thư viện công thức, Room cho lịch sử bấm giờ).
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "htlong.xiii.rubiklearning.data"
    compileSdk {
        version = release(36)
    }
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

// Cho phép truyền -Dalts.in / -Dalts.out vào công cụ kiểm chứng công thức thay thế (AlternativeAlgsTool).
tasks.withType<Test>().configureEach {
    listOf("alts.in", "alts.out", "setups.in", "setups.out", "import.sdb", "import.out").forEach { key -> System.getProperty(key)?.let { systemProperty(key, it) } }
}
