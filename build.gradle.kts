import io.izzel.taboolib.gradle.*
import org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    java
    id("io.izzel.taboolib") version "3.0.4"
    id("org.jetbrains.kotlin.jvm") version "2.5.0"
}

val frameworkVersion = "6.5.0-3d05d45"

taboolib {
    env {
        install(Bukkit, Basic, BukkitUtil, Kether)
    }
    description {
        name = "InterData"
        dependencies {
            name("PlaceholderAPI").with("bukkit").optional(true)
        }
        contributors {
            name("ruge")
        }
    }
    version {
        taboolib = frameworkVersion
        kotlin = "2.5.0"
    }
}

repositories {
    mavenCentral()
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    implementation("ink.ptms.core:v12111:12111:mapped@jar")
    implementation("ink.ptms.core:v12111:12111:universal@jar")

    compileOnly(kotlin("stdlib"))
    val papi = file("../测试服/plugins/PlaceholderAPI-2.12.3.jar")
    if (gradle.startParameter.isOffline && papi.isFile) compileOnly(files(papi))
    else compileOnly("me.clip:placeholderapi:2.12.3@jar")
    compileOnly("com.google.code.gson:gson:2.13.2")
    testImplementation("com.google.code.gson:gson:2.13.2")
    // Offline builds can reuse the unmodified Maven artifacts cached by Paper.
    fun library(gav: String): Any {
        val (group, artifact, version) = gav.split(':')
        val path = file("../测试服/libraries/${group.replace('.', '/')}/$artifact/$version/$artifact-$version.jar")
        return if (gradle.startParameter.isOffline && path.isFile) files(path) else "$gav@jar"
    }
    val jedis = library("redis.clients:jedis:4.2.3")
    compileOnly(jedis)
    testImplementation(jedis)
    testImplementation(library("org.apache.commons:commons-pool2:2.11.1"))
    testImplementation(library("org.xerial:sqlite-jdbc:3.49.1.0"))
    testImplementation(library("com.mysql:mysql-connector-j:9.2.0"))
    testImplementation("org.openjdk.nashorn:nashorn-core:15.4")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly(library("org.slf4j:slf4j-api:2.0.17"))
}

tasks.test { useJUnitPlatform() }

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        jvmTarget.set(JVM_1_8)
        freeCompilerArgs.add("-jvm-default=enable")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}
