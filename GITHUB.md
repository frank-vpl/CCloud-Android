# Building and Publishing CCloud on GitHub

Move the project files into the root of the [frank-vpl/CCloud-Android](https://github.com/frank-vpl/CCloud-Android) repository. The hidden `.github` folder must be moved as well. At the repository root, `gradlew` and `settings.gradle.kts` sit alongside the `app`, `gradle`, and `.github` folders. Keep the private key, password, and encoded key text outside this folder.

## Four Private Values

Register the following four values under `Settings → Secrets and variables → Actions → Secrets` using `New repository secret`. To sign future releases, use the same key that signed the installed version.

| Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | All bytes of the `CCloud.p12` file, Base64-encoded on a single line |
| `KEYSTORE_PASSWORD` | Keystore password with no trailing newline |
| `KEY_ALIAS` | `CCloud` |
| `KEY_PASSWORD` | Private key password, which is the same as the keystore password for this file |

## Registering with PowerShell on Windows

To register the four values automatically, you need PowerShell 7 and the GitHub CLI on your computer. Sign in with an account that has repository admin permission. Replace the two sample paths with the actual locations of your two private files. This command creates or replaces the four same-named values in the target repository. The tool verifies the certificate fingerprint and does not print the password in the command or its output.

```powershell
gh auth login
.\tools\Configure-Signing.ps1 -KeyStorePath "D:\Private\CCloud.p12" -PasswordFile "D:\Private\CCloud-password.txt"
```

For manual registration, copy the Base64 value directly to the Windows clipboard with the command below. After pasting it into the GitHub secrets section, clear the clipboard and its history. The Base64 text is the recoverable private key itself.

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("D:\Private\CCloud.p12")) | Set-Clipboard
```

## Building the Installer

1. After placing the code on the default branch, open the `Actions` section, select the "Build and Sign CCloud for Android" workflow, and press `Run workflow`. This workflow runs from the default branch.

2. To obtain the installer without a public release, leave the publish checkbox cleared. After a successful run, download the artifact named `CCloud-2.2.10-universal` from the `Artifacts` section and extract it. The signed build and its `.sha256` checksum file are inside. The temporary `unsigned-apk` output is intended for the signing stage.

3. To publish publicly, deliberately enable the `publish` option. This stage is enabled only for the `frank-vpl/CCloud-Android` repository. The release tag is read from the APK itself. For this version, the stable release `v2.2.10` is created along with the installer and its digest. For each later update, first increase `versionCode` and `versionName` in `app/build.gradle.kts`. Do not reuse a previous tag or version number for a new release.

## In-App Update Check

Select "Check for updates" in the Settings screen. The app fetches the latest stable public release of the [Android repository](https://github.com/frank-vpl/CCloud-Android/releases) from the [GitHub API](https://api.github.com/repos/frank-vpl/CCloud-Android/releases/latest) and compares version numbers numerically. If the new release contains a universal APK, a direct download button appears. The changelog screen is available as well. The suggested file name for a manual release is `CCloud-2.2.10-universal.apk`. If the repository is private, no public release exists, or the service is unavailable, the app shows the corresponding error or unavailable state separately. No signing key or GitHub token is stored inside the app.

## Access Boundaries and Maintenance

The build stage runs tests and Gradle without access to the private key. The signing stage runs on a separate machine and receives only the unsigned APK. The four private values are available only in the signing step. The temporary key file is deleted even if the signing command fails. Before the package is delivered, version 1, 2, and 3 signatures and the certificate fingerprint are verified. Only the optional publish stage has write access to the repository. Review changes to `.github/workflows` before running a release build.

[GitHub Actions secrets guide](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets) · [Project workflow](.github/workflows/android-release.yml)
