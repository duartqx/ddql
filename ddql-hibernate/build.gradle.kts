import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    `java-library`
    `maven-publish`
    signing

    id("com.diffplug.spotless")
}

group = "io.github.duartqx"
version = providers.gradleProperty("version").getOrElse("SNAPSHOT")

repositories {
    mavenCentral()
}

dependencies {
    api(project(":"))

    implementation(kotlin("reflect"))
    implementation("jakarta.persistence:jakarta.persistence-api:3.2.0")

    testImplementation(kotlin("test"))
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

tasks.test {
    useJUnitPlatform()

    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
    }
}

publishing {
    publications {
        register<MavenPublication>("maven") {
            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            from(components["java"])

            pom {
                name.set("ddql-hibernate")
                description.set("Hibernate table and column resolution for DDQL")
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
}
