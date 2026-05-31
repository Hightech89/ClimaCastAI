# ClimaCastAI

ClimaCastAI is an Android weather app with live Open-Meteo forecast data, Open-Meteo air-quality/UV data, and AI weather advice through a Vercel backend proxy.

## Android MVP

- Debug builds point AI requests at `http://10.0.2.2:3000`, which is the Android emulator route to a local Vercel dev server.
- Release builds currently use `https://your-climacast-backend.vercel.app`; replace this in `app/build.gradle.kts` before distributing an APK.
- The Gemini API key is never stored in the Android app. The app only sends a shared client token to the backend.

## Backend Setup

1. Create a Gemini API key in Google AI Studio.
2. Copy `.env.example` to `.env.local`.
3. Set `GEMINI_API_KEY` and keep `CLIMACAST_CLIENT_TOKEN` in sync with the Android `BuildConfig` value.
4. Run `vercel dev` from the repo root for local emulator testing.
5. Deploy to Vercel and set the same environment variables in the Vercel project settings.

## Verification

Use Android Studio's bundled JDK if `JAVA_HOME` is not set:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat compileDebugAndroidTestKotlin
node --check api\weather-advice.js
```
