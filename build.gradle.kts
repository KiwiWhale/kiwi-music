plugins {
    kotlin("jvm") version "2.5.0"
    application
    id("com.gradleup.shadow") version "9.6.1"
}

group = "io.github.kiwiwhale"
version = "0.1.0"

val kiwi = "3.2.0"

dependencies {
    implementation("io.github.kiwiwhale.kiwi:kiwi-discord:$kiwi")
    implementation("io.github.kiwiwhale.kiwi:kiwi-lavalink:$kiwi")
    testImplementation("io.github.kiwiwhale.kiwi:kiwi-test:$kiwi")
}

kotlin { jvmToolchain(21) }

application { mainClass.set("io.github.kiwiwhale.kiwimusic.BotKt") }

val kiwiTest = tasks.register<JavaExec>("kiwiTest") {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("io.github.kiwiwhale.kiwi.check.Runner")
    args(sourceSets.test.get().output.classesDirs.asPath)
}
tasks.test {
    dependsOn(kiwiTest)
    enabled = false
}

tasks.shadowJar {
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    mergeServiceFiles()
    filesNotMatching(listOf("META-INF/services/**", "META-INF/*.kotlin_module")) { duplicatesStrategy = DuplicatesStrategy.EXCLUDE }
}
tasks.assemble { dependsOn(tasks.shadowJar) }
