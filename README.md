# Nayan Tara AI Agent

A native Android Studio starter project written in Kotlin and XML. The app UI and source are in English; speech recognition is configured for Hindi (`hi-IN`) and replies are spoken using Android Text-to-Speech.

## Included
- Gemini `generateContent` chat integration with configurable API key and model name
- Recent-turn conversation context sent to Gemini
- Hindi speech input and spoken AI replies
- Live voice turn loop: after the spoken answer, the app opens speech recognition again; tap **Stop Voice** to end it
- On-device conversation history using SharedPreferences
- Web Research button that opens a browser search for the text in the message box
- Home, Chat, History and Settings navigation

## Open and run
1. Extract the ZIP.
2. Open the `NayanTaraAI` folder in Android Studio.
3. Allow Android Studio to sync Gradle and download dependencies.
4. Connect an Android phone with USB debugging enabled, or use an emulator.
5. Run the `app` configuration.
6. In the app, open **Settings**, enter your Gemini API key and an enabled Gemini model name, then Save.
7. Return to Chat and send a message. Tap **Live Voice** for Hindi voice conversation.

## Requirements
- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK 35 (installed by SDK Manager)
- Internet connection
- Android speech recognition service and Text-to-Speech voice data for Hindi

## Important limitations
- Live voice uses Android's speech-recognition activity and Text-to-Speech. It is turn-based (listen, answer, listen again), not a full-duplex streaming audio session.
- Web Research opens a browser search. Search results are not automatically read or grounded inside the Gemini conversation.
- The app does not autonomously operate other apps, send messages, or execute arbitrary phone actions. Android permissions and user confirmation are required for device integrations.
- Firebase sync, secure server-side API-key protection, background agent execution, and production-grade tool calling are not included. A key stored in app preferences is suitable only for personal testing; do not publish an APK with a private key embedded or shared.
- The project has not been built on a local Android SDK in this environment. Android Studio must complete Gradle sync and compilation on your machine.
