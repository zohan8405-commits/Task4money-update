Task4Money Smart Bot – updated source project

Per-feature Auto / Manual settings
- Comment preparation: Auto prepares one draft when a comment field appears; Manual prepares only after the user taps the prepare button.
- Comment posting: Auto queues the draft for a separate user approval; Manual leaves posting entirely under the user's control. Every public post requires an explicit approval tap; background/repeated posting is not performed.
- Task check: Auto taps an exact visible Check / Verify / Submit task control once per visible appearance in the allowlisted app; Manual checks only after the user taps the button.
- Resend / retry: Auto detects Resend / Try again and warns; Manual disables monitoring. The bot never taps Resend automatically.

Setup
1. Open the project in Android Studio.
2. Build the debug APK.
3. Install it on the Android device.
4. Enter the exact package name of the intended task app and save it.
5. Open Accessibility Settings and enable Task4Money Smart Bot.
6. Select Auto or Manual separately for each feature, then Start helper.

Important
- Automatic public comment posting is intentionally approval-gated; no repeated background posting.
- Review each task before approving a post or enabling Auto Check.
- Resend is never automated.
- Android Accessibility is a powerful permission. The package allowlist narrows scope but is not a guarantee of total device security.
- This archive contains source code, not a compiled APK. Build it with Android Studio / Android SDK.
