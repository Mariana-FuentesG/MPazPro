import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

// Firma release: una llave por integrante, en la raíz del proyecto.
//   Mariana Fuentes -> mpaz-mariana.jks + keystore-mariana.properties
//   Paulina Muñoz   -> mpaz-paulina.jks + keystore-paulina.properties
// Elegir quién firma:  .\gradlew assembleRelease -Pfirmante=paulina   (por defecto: mariana)
val firmante: String = (project.findProperty("firmante") as String?) ?: "mariana"
val keystoreFile = rootProject.file("keystore-$firmante.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

// Dirección del microservicio. Emulador: 10.0.2.2 es "el computador anfitrión".
// En un teléfono físico, cambiar en gradle.properties: mpaz.api.url=http://IP-DEL-PC:9090/
val apiUrl: String = (project.findProperty("mpaz.api.url") as String?) ?: "http://10.0.2.2:9090/"
// EFT: segundo microservicio (ms-usuarios) en el puerto 9091
val usuariosUrl: String = (project.findProperty("mpaz.usuarios.url") as String?) ?: "http://10.0.2.2:9091/"

android {
    namespace = "cl.duoc.mpazpro"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.mpazpro"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "2.0.0-eft"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "MPAZ_API_URL", "\"$apiUrl\"")
        buildConfigField("String", "USUARIOS_API_URL", "\"$usuariosUrl\"")
        buildConfigField("String", "DICCIONARIO_URL", "\"https://es.wikipedia.org/\"")
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps["storeFile"] as String)
                storePassword = keystoreProps["storePassword"] as String
                keyAlias = keystoreProps["keyAlias"] as String
                keyPassword = keystoreProps["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreFile.exists()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Red: microservicio propio y API externa
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.coil.compose) // imágenes del diccionario

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

/*
 * Reporte de cobertura de la LÓGICA (pauta IE 3.2.1: 80 % del código lógico).
 * Ejecutar:  .\gradlew jacocoTestReport
 * Reporte:   app/build/reports/jacoco/jacocoTestReport/html/index.html
 * Se excluye lo que no es lógica: pantallas Compose, tema, navegación, recursos
 * nativos de Android, código generado por Room y la semilla de datos.
 */
jacoco {
    toolVersion = "0.8.12" // compatible con el JDK 17/21 que trae Android Studio
}

// La cobertura la toma el plugin "jacoco" de Gradle directamente en cada tarea de pruebas.
// (No se usa enableUnitTestCoverage de AGP: provoca el error "Querying the mapped value of
//  ... jacocoCoverageOutputFile before task ':app:testDebugUnitTest' has completed".)
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    group = "verification"
    description = "Cobertura de pruebas unitarias de dominio, repositorios y ViewModels"

    reports {
        html.required.set(true)
        xml.required.set(true)
    }
    val excluidos = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/*_Impl*", "**/*Dao_Impl*", "**/ComposableSingletons*",
        "**/*Screen*", "**/*ScreensKt*", "**/ui/components/**", "**/ui/theme/**",
        "**/ui/navigation/**", "**/ui/FabricaViewModel*", "**/platform/**", "**/di/**",
        "**/MainActivity*", "**/MPazApp*", "**/data/local/**", "**/data/seed/**",
        "**/data/remote/ApiModule*", "**/data/remote/dto/**",
    )
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) { exclude(excluidos) },
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include("jacoco/testDebugUnitTest.exec")
        },
    )
}
