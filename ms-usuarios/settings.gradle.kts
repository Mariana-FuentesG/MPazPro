pluginManagement {
    repositories {
        // Espejo de Maven Central (evita el error 429 en redes compartidas como el laboratorio)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "ms-usuarios"
