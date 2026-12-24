.PHONY: publish-plugins publish-processor publish-annotation publish-all publish-local publish-reposilite format publish-docs update test-screenshots dokka

# Publish all build-logic plugins to Maven Local
publish-plugins:
	./gradlew \
	:build-logic:android-application-plugin:publishToMavenLocal \
	:build-logic:android-library-plugin:publishToMavenLocal \
	:build-logic:android-compose-plugin:publishToMavenLocal \
	:build-logic:dokka-plugin:publishToMavenLocal \
	:build-logic:autoshot-plugin:publishToMavenLocal \
	:build-logic:dokka-screenshot:publishToMavenLocal

# Publish the KSP processor to Maven Local
publish-processor:
	./gradlew :autoshot-processor:publishToMavenLocal

# Publish the KSP Annotation to Maven Local
publish-annotation:
	./gradlew :autoshot-annotation:publishToMavenLocal

# Publish everything to Maven Local
publish-all: publish-processor publish-annotation publish-plugins

# Alias matching anysdui-kmp convention
publish-local: publish-all

# Publish all Maven artifacts to Reposilite
publish-reposilite:
	./gradlew publishAllPublicationsToReposiliteRepository :build-logic:autoshot-plugin:publishAllPublicationsToReposiliteRepository --no-configuration-cache

# Apply Spotless formatting
format:
	./gradlew --init-script gradle/init.gradle.kts spotlessApply

# Generate documentation
publish-docs:
	./gradlew :docs:archiveDocumentation

# Update screenshots
update:
	./gradlew :example:autoshot-basic:updateDebugScreenshotTestDefaultTestSuite

# Verify screenshots
test-screenshots:
	./gradlew :example:autoshot-basic:testDebugScreenshotTestDefaultTestSuite

# Generate dokka
dokka:
	./gradlew :example:autoshot-basic:dokkaGenerate
