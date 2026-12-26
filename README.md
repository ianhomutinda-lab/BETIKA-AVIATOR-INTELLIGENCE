# BETIKA AVIATOR INTELLIGENCE — Android source project (v2.0)

This is an Android Studio/Gradle source project, **not a prebuilt APK**. It is designed to be buildable from GitHub Actions, including when you are using an Android phone.

## What has been upgraded

- **Local history database:** stores up to 5,000 user-confirmed multipliers on the phone using private app preferences. Data is not uploaded to a server.
- **Manual verification:** enter a result yourself before it is added to the dataset.
- **Statistical analysis:** sample size, mean, median, quartiles (middle 50%), sample standard deviation, proportions below 2x / 2x–4.99x / 5x+, and last-20 median.
- **OCR assistant:** uses on-device ML Kit text recognition on the screen the user explicitly shares. It displays up to five multiplier-like text suggestions, suppresses repeated identical frames briefly, and does **not** save OCR detections automatically. Verify each suggestion against Betika before entering it.
- **Floating overlay:** shows OCR suggestions and a summary of saved history while another app is visible.
- **CSV export:** share a local export of the saved multiplier history.
- **Safety and privacy:** no Betika credentials, no internal data access, no bet placement, and no attempt to bypass protected-screen restrictions.

## Important scientific limitation

Aviator crash outcomes are designed to be unpredictable. Historical outcomes and apparent streaks do not provide a dependable way to know the next crash point. This app deliberately does **not** invent a next-round prediction or a confidence percentage. The statistics describe only the data entered. A larger sample (for example, 500+ verified rounds) can describe historical frequencies more stably, but it still does not make the next result predictable.

There is no trained machine-learning predictor in this version. No model has been shown to beat a suitable baseline on unseen rounds, so it would be misleading to claim adaptive learning, prediction accuracy, Bayesian certainty, or a calibrated forecast. A future research module should only be added if it can be tested on chronological hold-out data and report its performance honestly.

## Build the APK using GitHub on your Android phone

1. Create a new repository on GitHub.
2. Upload the **contents** of this ZIP (not the ZIP file itself) to the repository's `main` branch, keeping folder paths intact.
3. Open the repository's **Actions** tab. Run **Build BETIKA AVIATOR INTELLIGENCE APK**.
4. When the workflow succeeds, open its run, scroll to **Artifacts**, and download `betika-aviator-intelligence-debug-apk`.
5. Extract the downloaded artifact ZIP and install `app-debug.apk`. Android may ask you to allow installation from the browser or file manager you used.

## First use

1. Open the app and grant **Display over other apps** permission if you want the floating overlay.
2. Add a few results manually first, checking every value carefully.
3. To use OCR, tap **Start screen reading**, approve Android's screen-capture prompt, and open the Aviator screen with its history/results visible.
4. Treat every OCR value as a suggestion. If it is correct, return to the app and add it manually.
5. Use **Export history as CSV** to keep a copy of your dataset.

## Known limitations / testing required

- OCR currently scans the shared screen and does not isolate Betika's history panel. Other on-screen multipliers may be detected, and some results may be missed.
- OCR suggestions are not automatically saved. Manual verification prevents unreviewed OCR errors from contaminating the dataset.
- Screen capture may be blocked by Android or the app being viewed. Never try to bypass a protected-screen restriction.
- The app has not yet been verified on your particular Android phone. A successful GitHub build is required before an APK exists; then the permissions and overlay must be tested on-device.
- Android 13+ may show a notification permission prompt depending on system settings.
- Never enter your Betika password or login details into this app.

## Technical stack

Kotlin, Android SDK 35, min SDK 26, Java 17, Android MediaProjection, ML Kit Text Recognition, SharedPreferences local persistence, and GitHub Actions Gradle build.
