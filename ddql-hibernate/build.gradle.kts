plugins {
    kotlin("jvm")
    `java-library`
    `maven-publish`

    id("com.diffplug.spotless")
}

group = "io.github.duartqx"
version = providers.gradleProperty("version").orElse("SNAPSHOT")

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
}

java {
    withSourcesJar()
    withJavadocJar()
}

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
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
            }
        }
    }
}

configure<com.diffplug.gradle.spotless.SpotlessExtension> {
    kotlin { ktfmt() }
    kotlinGradle { ktlint() }
}
