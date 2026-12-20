# Releasing Lanternfish Launcher

The [Release workflow](.github/workflows/release.yml) tests the tagged commit, signs and verifies its APK, then publishes `lanternfish-launcher.apk` with the annotated tag’s message as the release notes. Beside it go the APK’s start-up profiles, one for each range of Android, named after it: `lanternfish-launcher-sdk28-30.dm` and `lanternfish-launcher-sdk31.dm` (from Android 12 on). The launcher’s updater installs the one for the TV’s Android with the APK, so Android compiles the launcher’s start, home and settings as it installs it; without one, the update installs all the same.

## Cut a release

People read the notes on their TV, in **Settings › About › Updates**: write up to six short bullets about what changes for them.

Wait for CI to pass on `main`. Write the release notes in `notes.md`, then create and push an annotated tag for that commit. For example, for version `0.1.0`:

```sh
git tag -a v0.1.0 main -F notes.md
git push origin v0.1.0
```

Tags use `vX.Y.Z`, with minor and patch below 100. The version code is `X × 10000 + Y × 100 + Z`, so each new release needs a higher version. The website’s download points to the [latest signed APK](https://github.com/AndrianLeah/lanternfish-launcher/releases/latest/download/lanternfish-launcher.apk).

## Signing

Keep the Launcher’s PKCS12 keystore outside the repository and keep a separate backup. The Launcher key alias is `lanternfish-launcher`, and the key uses the store password. Android uses the same signing certificate to accept each update.

Configure these [GitHub Actions secrets](https://github.com/AndrianLeah/lanternfish-launcher/settings/secrets/actions):

- `RELEASE_KEYSTORE_BASE64` holds the Base64-encoded keystore.
- `RELEASE_STORE_PASSWORD` holds its password.

The workflow decodes the key into the runner’s temporary storage. Gradle reads `LANTERNFISH_KEYSTORE` and `LANTERNFISH_STORE_PASSWORD` from the environment, and the workflow deletes the temporary keystore after signing. A local `assembleRelease` without a key uses the debug certificate for testing. Providing `-Planternfish.version=X.Y.Z` requires release signing.
