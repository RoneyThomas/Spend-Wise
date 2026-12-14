# SpendWise

SpendWise is an Android personal finance and expense tracking app built with Jetpack Compose,
Material Design 3, Room SQLite persistence, and Google Gemini AI receipt scanning.

## Setup: Configuring `GEMINI_API_KEY`

SpendWise uses the Google Gemini API to scan and extract merchant, amount, category, date, and notes
from receipt photos. To enable AI receipt scanning, configure your API key in `local.properties`:

1. **Get a Gemini API Key**
    - Sign in to [Google AI Studio](https://aistudio.google.com/apikey) and create an API key.

2. **Add the Key to `local.properties`**
    - Open (or create) `local.properties` in the **project root** directory
      (`SpendWise/local.properties`).
    - Add the following line (without quotes around the key):

   ```properties
   GEMINI_API_KEY=your_actual_gemini_api_key_here
   ```

   > **Note:** `local.properties` is listed in `.gitignore`, so your API key stays local to your
   machine and is never committed to Git.

3. **Sync & Rebuild**
    - In Android Studio, click **Sync Project with Gradle Files** and rebuild/run the app.
    - Gradle reads `GEMINI_API_KEY` from `local.properties` in `app/build.gradle.kts` and exposes it
      to the app via `BuildConfig.GEMINI_API_KEY`.

## Build & Run

- **Android Studio:** Open the project, select a device or emulator, and click **Run (`app`)**.
- **Command Line:**
  ```bash
  ./gradlew :app:assembleDebug
  ./gradlew :app:testDebugUnitTest
  ```
