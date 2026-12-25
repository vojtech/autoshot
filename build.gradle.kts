/*
 * Copyright 2026 The Fediim Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
import org.gradle.api.credentials.PasswordCredentials
import org.gradle.api.publish.PublishingExtension
import org.gradle.authentication.http.BasicAuthentication

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.vanniktech.mavenPublish) apply false
    alias(libs.plugins.fediim.dokka) apply false
    alias(libs.plugins.fediim.android.application) apply false
    alias(libs.plugins.fediim.android.library) apply false
    alias(libs.plugins.fediim.android.compose) apply false
}

// GitHub Packages and Reposilite are configured alongside Maven Central (matching anysdui-kmp).
// Credentials come from ORG_GRADLE_PROJECT_GitHubPackagesUsername /
// ORG_GRADLE_PROJECT_GitHubPackagesPassword for GitHubPackages, and reposilite.user /
// reposilite.token (or ReposiliteUsername/ReposilitePassword or
// REPOSILITE_USERNAME/REPOSILITE_TOKEN) for Reposilite; they are only resolved when publishing to
// the respective repository, so mavenLocal publishing needs none.
subprojects {
    plugins.withId("com.vanniktech.maven.publish") {
        group = providers.gradleProperty("GROUP").get()
        version = providers.gradleProperty("VERSION_NAME").get()
        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "GitHubPackages"
                    url = uri("https://maven.pkg.github.com/fediim-dev/autoshot")
                    credentials(PasswordCredentials::class)
                }
                val reposiliteBaseUrl =
                    providers
                        .gradleProperty("reposilite.url")
                        .orElse(providers.environmentVariable("REPOSILITE_URL"))
                        .orNull
                        ?.trim()
                        ?.trimEnd('/')
                if (!reposiliteBaseUrl.isNullOrEmpty()) {
                    val publishVersion =
                        providers
                            .gradleProperty("VERSION_NAME")
                            .orElse(provider { version.toString() })
                            .get()
                    val reposiliteTargetUrl =
                        if (publishVersion.endsWith("-SNAPSHOT")) {
                            "$reposiliteBaseUrl/snapshots"
                        } else {
                            "$reposiliteBaseUrl/releases"
                        }
                    maven {
                        name = "Reposilite"
                        url = uri(reposiliteTargetUrl)
                        isAllowInsecureProtocol = reposiliteTargetUrl.startsWith("http://")
                        credentials {
                            username =
                                providers
                                    .gradleProperty("reposilite.user")
                                    .orElse(providers.gradleProperty("ReposiliteUsername"))
                                    .orElse(providers.environmentVariable("REPOSILITE_USERNAME"))
                                    .orNull
                            password =
                                providers
                                    .gradleProperty("reposilite.token")
                                    .orElse(providers.gradleProperty("ReposilitePassword"))
                                    .orElse(providers.environmentVariable("REPOSILITE_TOKEN"))
                                    .orNull
                        }
                        authentication { create<BasicAuthentication>("basic") }
                    }
                }
            }
        }
    }
}
