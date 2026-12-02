# Softphone (Android)

A SIP/VoIP softphone for Android, built with Kotlin + Jetpack Compose on top of the
[Linphone SDK](https://linphone.org) (audio-only build). It follows the six-screen wireframe:
Dialer, Incoming call, Active call, Recents, Contacts and Account & settings.

## Features

- Registers to any standard SIP provider or PBX (Asterisk, FreePBX, 3CX, FreeSWITCH, Twilio SIP, etc.) over UDP, TCP or TLS, with optional outbound proxy
- Dial by extension, phone number or full SIP address
- Incoming calls: full-screen ringing screen + call-style notification (works on the lock screen)
- In call: mute, speaker, hold/resume, DTMF keypad, add a second call (first is held), blind transfer, live call quality, codec and encryption indicator
- Recents from the SIP call log with All / Missed / Incoming / Outgoing filters and call back
- Contacts from the phone's address book, with favourites and search
- Settings: do not disturb, keep running in background, voicemail number, echo cancellation, per-codec on/off, SRTP media encryption, STUN/ICE for NAT

## Get the APK without installing anything (GitHub)

1. Create a new GitHub repository and upload the contents of this folder (keep the `.github` folder).
2. Open the repo's **Actions** tab. The **Build APK** workflow runs automatically on every push (or press *Run workflow*).
3. When it finishes (about 4–5 minutes), the APK is published as a release. The newest build is always at
   `https://github.com/<you>/<repo>/releases/latest/download/Softphone.apk`
4. Open that link on your phone and install it (allow "Install unknown apps" for your browser).

## Build on your computer

Requires Android Studio (Ladybug or newer) or JDK 17 + Android SDK 35.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press Run.

## First use

1. Open the app and allow microphone and notifications.
2. Settings opens with the account form: enter username/extension, password and domain from your provider. Choose the transport your provider uses (UDP is most common; TLS for port 5061).
3. The status pill turns green ("Registered") when the server accepts you. You can now call.
4. Turn on **Keep running in background** to stay reachable when the app is closed.

## Known limits

- Background reachability uses a foreground service. Without push notifications (Firebase + a push-capable SIP proxy), Android may still stop the app on some phones with aggressive battery saving; exclude the app from battery optimisation if calls stop arriving.
- Transfer is blind (unattended). Attended transfer and conferencing are not implemented.
- Voice only; video is not included.
- The release build is signed with the debug key so it installs directly. Add your own signing config before publishing to Google Play.

## Licence note

The Linphone SDK is dual-licensed: **GPLv3**, or a commercial licence from Belledonne Communications.
If you distribute this app with the SDK under GPLv3, your app's source must be made available under GPLv3 too.
For a closed-source product, buy a commercial Linphone licence or swap the SIP engine (e.g. PJSIP has a similar licence model).
