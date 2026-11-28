# SRML Game Tools

An independent Android toolkit for managing supported Slime Rancher Mobile save data.

[**Download SRML Game Tools 0.1 (APK)**](https://github.com/forzamanagment-arch/SR-Mobile-Save-Editor/releases/tag/APK)

## Features

- Browse available game worlds
- Edit supported save data, including Newbucks and supported inventory entries
- Create, browse, and restore save backups
- Shizuku integration for accessing game save files
- English and Russian interface
- Dark and light themes

## Requirements

- Android 7.0 (API 24) or newer
- Slime Rancher Mobile
- Shizuku installed, running, and permission granted

The current save access implementation targets Slime Rancher Mobile 1.1.1103. Other game versions may use different save formats and are not guaranteed to work.

## Build from source

1. Install JDK 17 and Android SDK (platform 35).
2. Install Gradle 8.9.
3. Clone this repository.
4. Run:

   ```bash
   gradle assembleDebug
   ```

5. The APK will be created at `app/build/outputs/apk/debug/app-debug.apk`.

The GitHub Actions workflow also builds a debug APK on pushes to `main` and can be started manually. It downloads the interface/game icon and font resource archives from the original development repository during the build.

## License

The application source code and project files are available under the MIT License. See [LICENSE](LICENSE).

## Disclaimer

SRML Game Tools is an independent community project. It is not affiliated with, endorsed by, or officially supported by Monomi Park or Playdigious. Slime Rancher is a trademark of its respective owner. Use save-editing features at your own discretion and keep backups of important saves.
