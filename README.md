# Recipe Finder

A private Android app that suggests recipes from the ingredients you have, using the Gemini API.
Kotlin, Jetpack Compose, Room. Android 8.0 or newer. No sign-in and no server of its own.

## Add your key

1. Create a key at [Google AI Studio](https://aistudio.google.com/api-keys), and set a spending limit on its project.
2. In the app, tap the settings button, paste the key under **Gemini API key** and tap **Save key**.
   The list of models loads if the key works.

The key stays in the app's private storage on that phone and is left out of backups. Each phone needs its own entry.

### Or build the key in

To save the family from typing it, add `GEMINI_API_KEY=your-key-here` to `local.properties` (which Git ignores) before
building. The key is then **inside the APK**, and anyone who has the file can extract it. A key typed in Settings wins over
the built-in one.

## Build

You need Android Studio, or JDK 17+ and the Android SDK (platform 37.2).

```bash
./gradlew assembleRelease
```

On Windows, use `gradlew.bat`. The APK is `app/build/outputs/apk/release/app-release.apk`.

It is signed with your computer's debug key (`~/.android/debug.keystore`). Build updates on the same computer, or back up
that file: a phone refuses an update signed with another key, and uninstalling first deletes the saved favourites.
Raise `versionCode` in `app/build.gradle.kts` for each update.

## Install

- **By file:** send the APK to the phone (Drive, USB or a chat app), tap it, and allow "Install unknown apps" for that app
  when asked. Play Protect may warn about an unknown developer.
- **By USB:** turn on USB debugging, then:

  ```bash
  adb install -r app/build/outputs/apk/release/app-release.apk
  ```

## Test

```bash
./gradlew testDebugUnitTest
```

This also draws every screen into `app/build/screenshots`.

To try the app against a fake server, build with `./gradlew assembleDebug -PgeminiBaseUrl=http://10.0.2.2:8080/`.

## How it works

| Folder (`app/src/main/java/com/family/recipefinder`) | What is there |
| --- | --- |
| `data/gemini` | API client, prompt and JSON schema, parsing and checks, error messages |
| `data/local`, `data` | Room database, repositories, ingredient list |
| `data/photo` | Dish photos from Wikimedia Commons |
| `model` | Recipe and preferences |
| `ui` | Theme, shared components, one folder per screen, navigation |

- **API:** the [Interactions API](https://ai.google.dev/gemini-api/docs/interactions) over REST. Google recommends it for new
  projects and has no supported Android SDK that takes a plain key. `store` is `false`, so requests aren't kept for later turns.
- **What is sent:** ingredients, preferences and fixed instructions. For "Show different dishes", the dishes already seen are
  filtered out on the phone, not sent.
- **Checks:** broken recipes are dropped, and so are dishes that break the diet, time, allergy or extra-item preferences.
  If fewer than three are left, the app asks once more, so one tap uses one or two requests. The allergy check matches
  words. It is a safety net, not a guarantee.

- **Photos:** real photographs from [Wikimedia Commons](https://commons.wikimedia.org), found by the dish's name, which is all that
  is sent there. A photo is used only if its name matches the dish, and it was uploaded before July 2022 or carries camera
  data, and nothing marks it as AI-made. This makes AI pictures very unlikely, but can't rule them out. Without a match there
  is no picture, only a link to a web search. Photos of favourites are stored on the phone.

Fonts: [Fraunces](third_party/fonts/Fraunces-OFL.txt) and [Nunito](third_party/fonts/Nunito-OFL.txt), SIL Open Font License.
