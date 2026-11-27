plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
    application
}

group = "com.unclebob"
version = "0.2.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.4.21")

    testImplementation(kotlin("test-junit5"))
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("crap4kotlin.MainKt")
    applicationName = "crap4kotlin"
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

tasks.test {
    useJUnitPlatform {
        excludeTags("fixture")
    }
}

tasks.register<Test>("fixtureTest") {
    description = "Runs end-to-end tests against real Gradle fixture projects."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("fixture")
    }
    dependsOn(tasks.installDist)
    systemProperty("crap4kotlin.repo", layout.projectDirectory.asFile.absolutePath)
    systemProperty("crap4kotlin.launcher", layout.buildDirectory.file("install/crap4kotlin/bin/crap4kotlin").get().asFile.absolutePath)
    systemProperty("crap4kotlin.fixtures", providers.gradleProperty("fixturesDir").orElse("").get())
    outputs.upToDateWhen { false }
    shouldRunAfter(tasks.test)
}

kover {
    currentProject {
        instrumentation {
            disabledForTestTasks.add("fixtureTest")
        }
    }
}
