pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "InYourHand"
include(":app", ":fixture-meals")
project(":fixture-meals").projectDir = file("fixtures/meals")
