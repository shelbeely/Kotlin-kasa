# Releasing

## Prerequisites

- GitHub CLI (`gh`) installed and authenticated
- Android SDK configured in `local.properties`

## Steps

### 1. Prepare the release

Update the version in `library/build.gradle.kts`:

```kotlin
android {
    defaultConfig {
        versionName = "X.Y.Z"
    }
}
```

Commit the version bump:

```bash
git add library/build.gradle.kts
git commit -m "Bump version to X.Y.Z"
git push
```

### 2. Build the release AAR

```bash
./gradlew :library:assembleRelease
```

The output is at `library/build/outputs/aar/library-release.aar`.

### 3. Run tests

```bash
./gradlew :library:test
```

All tests must pass before tagging.

### 4. Tag and create GitHub release

```bash
git tag vX.Y.Z
git push origin vX.Y.Z

gh release create vX.Y.Z \
  library/build/outputs/aar/library-release.aar \
  --title "vX.Y.Z" \
  --notes "Release notes here"
```

### 5. Publish to Maven (optional)

To publish to Maven Local for local consumption:

```bash
./gradlew :library:publishToMavenLocal
```

To publish to a remote Maven repository, add the `maven-publish` plugin and configure the repository credentials in `library/build.gradle.kts`.
