rootProject.name = "ElectronicPolicyMobile"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":androidApp")
include(":shared")

include(":core:common")
include(":core:network")
include(":core:database")
include(":core:cache")
include(":core:mvi")
include(":core:lifecycle")
include(":core:security")
include(":core:media")
include(":core:navigation")
include(":core:designsystem")
include(":core:resources")
include(":core:featureflag")
include(":core:testing")

include(":feature:consent")
include(":feature:auth")
include(":feature:home")
include(":feature:policy")
include(":feature:notification")
include(":feature:claim")
include(":feature:change")
include(":feature:payment")
include(":feature:settings")
include(":feature:contact")
