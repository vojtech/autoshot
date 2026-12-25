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

plugins {
    `kotlin-dsl` apply false
    alias(libs.plugins.vanniktech.mavenPublish) apply false
}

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
