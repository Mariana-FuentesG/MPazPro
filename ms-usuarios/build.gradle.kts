plugins {
    java
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
}

group = "cl.duoc.mpazpro"
version = "1.0.0"

java {
    // Compila para Java 17; funciona con el JDK 17 o 21.
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    maven("https://maven-central.storage-download.googleapis.com/maven2/")
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    runtimeOnly("com.h2database:h2")
    runtimeOnly("com.mysql:mysql-connector-j") // solo si se usa el perfil "mysql"

    testImplementation("org.springframework.boot:spring-boot-starter-test") // JUnit 5 + Mockito + MockMvc
}

// Tildes y "°" en los mensajes: se compila siempre en UTF-8 (en Windows el JDK 17 usa otra codificación).
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<Test> {
    useJUnitPlatform()
}
