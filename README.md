# AI Keyboard (Android, Kotlin)

Open this folder in Android Studio (Koala or newer), let Gradle sync, run on a device.

1. Launch the app → **Enable keyboard** → **Switch to AI Keyboard**.
2. Enter a server URL + key (testing) → **Save**.
3. Type a draft in any app, pick tone + length, tap **✨ Rewrite**. **↩ Undo** restores it.
4. Auto-reply: **Grant notification access**, tick the chat apps, write a short "about me",
   then switch **🤖 Auto-reply** ON from the keyboard bar.

## Before you ship
- Do NOT ship an API key inside the APK. Point "Server URL" at your own backend that holds the key,
  authenticates the user, and rate-limits. The app already speaks the /v1/messages format.
- Google Play restricts notification-listener and keyboard apps: you need a clear privacy policy,
  in-app disclosure, and must not log or sell typed text. Don't send password fields (add a check on
  EditorInfo.inputType for password/visible-password types before calling the API).
- Auto-reply only answers via inline-reply notifications, so it skips group chats, has a per-contact
  cooldown, and the model returns SKIP for OTPs, payments and sensitive requests.
