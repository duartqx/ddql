import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.21"
    `java-library`
    `maven-publish`
    signing

    id("com.diffplug.spotless") version "8.10.3"
}

group = "io.github.duartqx"
version = providers.gradleProperty("version").getOrElse("SNAPSHOT")

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(kotlin("reflect"))
    compileOnly("jakarta.persistence:jakarta.persistence-api:3.2.0")

    testImplementation(kotlin("test"))
    testImplementation(kotlin("reflect"))
    testImplementation("jakarta.persistence:jakarta.persistence-api:3.2.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
}

kotlin {
    jvmToolchain(25)
    explicitApi()

    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

java {
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach { options.release.set(17) }

val e2e =
    sourceSets.create("e2e") {
        compileClasspath += sourceSets.main.get().output
        runtimeClasspath += sourceSets.main.get().output
    }

configurations[e2e.implementationConfigurationName].extendsFrom(configurations.testImplementation.get())
configurations[e2e.runtimeOnlyConfigurationName].extendsFrom(configurations.testRuntimeOnly.get())

dependencies {
    "e2eImplementation"("org.springframework:spring-jdbc:7.0.10")
    "e2eImplementation"("org.testcontainers:postgresql:1.21.4")
    "e2eImplementation"("org.postgresql:postgresql:42.7.14")
}

tasks.register<Test>("e2e") {
    testClassesDirs = e2e.output.classesDirs
    classpath = e2e.runtimeClasspath
    useJUnitPlatform()

    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
    }
}

tasks.test {
    useJUnitPlatform()

    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
    }
}

tasks.named("publishAggregationToCentralPortal") { dependsOn(tasks.check, "e2e") }

publishing {
    publications {
        register<MavenPublication>("maven") {
            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            from(components["java"])

            pom {
                name.set("ddql")
                description.set("Kotlin DSL for building SQL statements with named parameters")
                url.set("https://github.com/duartqx/ddql")

                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }

                developers {
                    developer {
                        id.set("duartqx")
                        name.set("duartqx")
                        email.set("duartqx@users.noreply.github.com")
                        url.set("https://github.com/duartqx")
                    }
                }

                scm {
                    connection.set("scm:git:https://github.com/duartqx/ddql.git")
                    developerConnection.set("scm:git:ssh://git@github.com/duartqx/ddql.git")
                    url.set("https://github.com/duartqx/ddql")
                }
            }
        }
    }
}

signing {
    val signingKey =
        providers.environmentVariable("GPG_SIGNING_KEY").orNull?.takeIf(String::isNotBlank)
    val signingPassword = providers.environmentVariable("GPG_SIGNING_PASSWORD").orNull

    if (signingKey != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
        sign(publishing.publications)
    }
}

configure<com.diffplug.gradle.spotless.SpotlessExtension> {
    kotlin { ktfmt() }
    kotlinGradle { ktlint() }
    java { googleJavaFormat() }
}
