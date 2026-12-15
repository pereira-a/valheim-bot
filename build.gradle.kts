plugins {
    kotlin("jvm") version "2.4.0"
    id("com.gradleup.shadow") version "9.6.1"
    application
}

group = "bot"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("net.dv8tion:JDA:6.5.0") {
        // The bot never joins voice channels; keep the fat JAR smaller.
        exclude(group = "club.minnced", module = "opus-java")
    }
    implementation("club.minnced:jda-ktx:0.15.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    implementation("org.slf4j:slf4j-api:2.0.16")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.16")

    testImplementation(kotlin("test-junit5"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:6.4.0")
    testImplementation(kotlin("reflect"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass.set("bot.MainKt")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

tasks.shadowJar {
    archiveBaseName.set("valheim-bot")
    archiveClassifier.set("")
    archiveVersion.set("")
    mergeServiceFiles()
}

// Keep `build` from depending on the fat jar by default; `shadowJar` is opt-in.
tasks.build {
    dependsOn(tasks.shadowJar)
}
