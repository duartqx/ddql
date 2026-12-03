plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("com.gradleup.nmcp.settings") version "1.6.2"
}

rootProject.name = "ddql"

include("ddql-hibernate")

val centralPortalUsername = providers.environmentVariable("CENTRAL_PORTAL_USERNAME").orNull.orEmpty()
val centralPortalPassword = providers.environmentVariable("CENTRAL_PORTAL_PASSWORD").orNull.orEmpty()

nmcpSettings {
    centralPortal {
        username.set(centralPortalUsername)
        password.set(centralPortalPassword)
        publishingType.set("USER_MANAGED")
    }
}
