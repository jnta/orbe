import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.errorprone)
    alias(libs.plugins.spotless)
    alias(libs.plugins.pitest)
}

group = "dev.jnta"
version = "0.1.0-SNAPSHOT"
description = "Orbe — backend (monólito modular)"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(platform(libs.spring.modulith.bom))

    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.jdbc)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.spring.modulith.starter.core)
    implementation(libs.springdoc.openapi.starter.webmvc.ui)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.jspecify)
    implementation(libs.bouncycastle.prov)
    runtimeOnly(libs.postgresql)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.boot.starter.security.test)
    testImplementation(libs.spring.modulith.starter.test)
    testImplementation(libs.archunit.junit5)
    testImplementation(libs.jqwik)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.postgresql)
    testRuntimeOnly(libs.junit.platform.launcher)
    testRuntimeOnly(libs.postgresql)

    errorprone(libs.errorprone.core)
    errorprone(libs.nullaway)
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
    options.encoding = "UTF-8"
    options.errorprone {
        check("NullAway", CheckSeverity.ERROR)
        option("NullAway:AnnotatedPackages", "dev.jnta.orbe")
        option("NullAway:JSpecifyMode", "true")
        disableWarningsInGeneratedCode.set(true)
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // Determinismo: datas em UTC nas bordas; testes nunca dependem do fuso da máquina.
    systemProperty("user.timezone", "UTC")
}

val testTask = tasks.named<Test>("test") {
    description = "Testes rápidos: domínio (JUnit + jqwik), arquitetura e Modulith."
    useJUnitPlatform {
        excludeTags("integration")
    }
}

tasks.register<Test>("integrationTest") {
    description = "Testes de integração com PostgreSQL real via Testcontainers."
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("integration")
    }
    shouldRunAfter(testTask)
}

tasks.named("check") {
    dependsOn(testTask, tasks.named("spotlessCheck"))
}

spotless {
    java {
        target("src/**/*.java")
        googleJavaFormat(libs.versions.google.java.format.get())
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

pitest {
    pitestVersion.set(libs.versions.pitest.core.get())
    junit5PluginVersion.set(libs.versions.pitest.junit5.get())
    targetClasses.set(setOf("dev.jnta.orbe.tasks.domain.*"))
    targetTests.set(setOf("dev.jnta.orbe.domain.*"))
    mutators.set(setOf("STRONGER"))
    outputFormats.set(setOf("HTML", "XML"))
    timestampedReports.set(false)
    failWhenNoMutations.set(false)
    mutationThreshold.set(85)
    threads.set(2)
}

tasks.register("mutationTest") {
    group = "verification"
    description = "Gate profundo: mutação dos pacotes de regra de tasks.domain."
    dependsOn("pitest")
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    archiveFileName.set("orbe-backend.jar")
}

tasks.named("jar") {
    enabled = false
}
