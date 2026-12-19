# Version 2.2.7 Test Assessment Report

A total of 200 test runs passed. Nineteen independent tests covered title rules, response parsing, URLs, the episode queue, caching, resume playback, network behavior, numeric version comparison, and download link handling. Twelve shared scenarios were executed with Robolectric on each of 15 Android API levels.

| Android API level | Scenario runs | Result |
| --- | --- | --- |
| 23 | 12 | Passed |
| 24, 25, 26, 27 | 48 | Passed |
| 28, 29, 30, 31 | 48 | Passed |
| 32, 33 | 24 | Passed |
| 34 | 12 | Passed |
| 35 | 12 | Passed |
| 36 | 12 | Passed |
| 37 | 12 | Passed |

## Scenario Coverage

1. Navigating rows with a remote, selecting a poster, opening details, restoring the previous focus position on return, and searching on TV without touch input.

2. Right-to-left layout of screens and sheets when the device language is English, displaying episodes, and sending the stream URL to the VLC app.

3. Key behavior, adding a favorite without duplicate entries, restoring the list, and restoring the playback start position.

4. Launches the player screen with the sample file: pause, play, previous and next episode, subtitle menu, and back navigation.

5. Download queue behavior, duplicate prevention, pause and resume, partial file recovery, and the difference between deleting history and deleting the file.

6. Tapping both edges of the home card and swiping it in both directions, wrapping from the last suggestion to the first, cancelling gestures, ignoring vertical movement, and preventing a button tap from registering during a swipe.

7. Preserving TV remote focus on the previous/next button and opening details for the correct suggestion.

8. Tapping the timeline at two points on the left and right in Persian, requesting landscape mode, and returning to automatic orientation while keeping the RTL layout.

9. Showing the no-public-release state, retrying, receiving a mocked response containing a newer version, and sending the correct link to the browser.

10. Five consecutive cycles of exiting and re-entering fullscreen with touch events in landscape, changing the button icon and title, clearing simulated system bar insets, and restoring the player size to the window size.

11. Starting in normal mode, entering fullscreen, changing orientation, exiting and restoring window focus, rebuilding the controls, and double-tapping the center of the video.

12. Three round trips using the TV remote center key and toggling with the `F` and `F11` keys.

## Late System Bar Event Check

An additional test at API 37 simulated status and navigation bar inset sizes of 27 pixels at the top and 44 pixels on the right. Normal-mode bar events were also dispatched after returning to fullscreen. Across all 10 cycles, the player reserved space for both bars in normal mode and the insets remained zero after returning to fullscreen.

## Assessment Scope

The update check success path was evaluated with mocked responses. No token or login credential for the update service exists inside the app.

These test runs use a simulated framework. Video speed, hardware decoding, actual VLC execution, and compatibility with individual TV models require hands-on testing. The device-specific test in the `androidTest` source set was compiled. That test controls the visibility of system bars across six state changes on a connected phone. No Android device was connected in this environment, so that test is not counted in the totals above.

## Package Specifications

The delivered build was created and verified with the Kotlin compiler and the AAPT2, D8, zipalign, and apksigner tools. The workflow shell commands were checked with bash. After installing the Android tools, the package inspection, alignment, signing, and verification commands from the same workflow were run locally. The temporary key file was deleted after signing. The certificate fingerprint is the same as version 2.2.5. No changes were made to the remote repository or its private values. The workflow has not been executed on GitHub's servers, and the PowerShell tool has not been executed on Windows.

The Gradle project definition is included in the source package for rebuilding. Running Gradle was not evaluated in this environment. The validity of version 1, 2, and 3 signatures was confirmed.

APK SHA-256 fingerprint:

`cb1534917541dde34ae490058de5f3664f88acf71de29edbddb2a259b1f961a9`

Signing certificate SHA-256 fingerprint:

`7f02aa995289dea011c57ab2c3a56866e3fdca359946d121d8e38d8971da966b`
