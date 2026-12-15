# Wallora · Android Wallpaper App

The enclosed source code maintains the 17-module architecture defined in the technical specification. The development application ID is `com.wallora.app.dev`, and the production application ID is `com.wallora.app`. Release signing keys, production credentials, and pre-built APKs are not included.

## Getting Started from the Email Attachment

This package contains the 17 Android app modules, Android tests, images, developer utility tools, and authentication server integration documentation. The authentication server implementation and server tests are maintained separately. External login requires a running authentication server.

Please read the [Installation Guide](00_START_HERE.txt) first. The email attachment does not include Gradle executables. Install JDK 17, Android SDK 36, and Gradle 8.13, then build from the project root. Device installation requires Android 10 (API 29) or higher.

```powershell
gradle :app:assembleDebug
gradle :app:installDebug
```

The debug APK output path is `app/build/outputs/apk/debug/app-debug.apk`. Verification scope and reproduction commands can be found in the [Verification Log](VERIFICATION.md).

## Default Flows to Verify

- Search in the Gallery using keywords such as 'Aurora' ('오로라'), 'Forest' ('숲'), 'Ocean' ('바다'), 'City' ('도시'), 'Sunset' ('노을'), or 'Neon' ('네온') and enable the portrait filter. Out of 24 original images, 18 are portrait and 6 are landscape. All 24 4K originals and 24 thumbnails are located in `core/network/src/main/assets/studio`. The generator program is `tools/WalloraArt.java`.
- The Studio order under Popular reflects the recommended order of the built-in catalog. Real-time external popularity rankings are queried only when a remote provider is configured.
- While in guest mode, tap Download or Set Wallpaper on the photo detail screen, then log in. In debug builds, the social account test input dialog is available only when `AUTH_BRIDGE` is empty. Enter test-only information such as `test@example.org` for sample accounts. If you also want to set an ID and password, use the Sign Up tab from the beginning.
- Depending on the photo resolution, choose between fitting the device screen or saving at maximum resolution. The save directory is `Pictures/Wallora`. You can apply the wallpaper to the Home screen, Lock screen, or both, or proceed to the system editor. The behavior of the default device editor may vary depending on the manufacturer.
- After saving two or more photos to your Bookmarks, configure the target screen and photo source in Settings. Immediate wallpaper change as well as 1-, 6-, 12-, and 24-hour auto-rotation intervals are supported. Automated tasks respect network connectivity and battery constraints. The Wi-Fi option is based on an unmetered network (`UNMETERED`), and the OS may adjust the exact execution timing.
- From History, you can reopen saved and applied photos. Network downloads are recorded in History only after verifying the system's completion status and the downloaded file. Tasks canceled in the system editor are not recorded as directly applied.

## Production Integration

Add the required properties from `local.properties.example` to your existing `local.properties`. Refer to [Auth Server Configuration](auth-bridge/README.md) for details. Official social authentication requires app registration with each provider and a separate HTTPS authentication server. Test authentication is disabled in release builds.

Unsplash integration is disabled by default. Enable it only when you have secured appropriate usage permissions for your intended purpose and configured the provider settings. Public identifiers and access keys bundled in the app can be extracted, so please review the provider's policies carefully. Keep client secrets strictly on the server.

User accounts, ID/password verification, and personal bookmarks are stored locally on the device. The auth bridge handles external identity verification and token exchange. A dedicated membership server, cross-device data synchronization, and password reset services are not included. Clearing app data will permanently delete all device-only information.

## Modules and Changes

| Specification Item | Source Location | Implemented Behavior |
| --- | --- | --- |
| App Entry & Jetpack Navigation 3 | `app`, `feature/common`, `feature/*/navigation` | `@Serializable NavKey` & `NavDisplay` multi-backstack (`NavigationState`/`Navigator`), `ResultEventBus` auth return delivery, Hilt `@AssistedInject` route scoping, `DialogSceneStrategy` modal spec dialog, and Material 3 Adaptive `ListDetailSceneStrategy` 2-pane tablet/foldable layout with `NavigationRail` |
| Search & Feed | `feature/gallery`, `feature/popularphotos` | 10 recent searches, keyword and portrait filters, Paging 3, Room caching and refresh |
| Photo Detail | `feature/common`, `core/data` | Clock and date preview, device dimension calculation, MediaStore, DownloadManager, and WallpaperManager |
| Membership & Auth | `feature/auth`, `core/network`, `core/datastore` | Credential Manager, browser auth, issuer-specific user ID verification, Keystore-based token encryption |
| Bookmarks & History | `feature/bookmarks`, `feature/notification`, `core/database` | Owner-isolated bookmarks and history, duplicate download record prevention, navigation to detail screen |
| Settings & Auto-Rotation | `feature/setting`, `core/data` | Account and login timestamp re-validation on WorkManager execution, candidate deduplication, job cancellation on logout |
| Common Infrastructure | `core/model`, `core/common`, `core/domain`, `core/ui`, `baselineprofile` | Shared conventions, use cases, theme and UI components, startup performance benchmarking code |

Configured with Kotlin 2.2.10, KSP 2.3.6, AGP 9.4.1, Gradle 9.6.0, Android SDK 36, Compose BOM 2025.11.00, Jetpack Navigation 3 (`1.0.0`), Lifecycle ViewModel Navigation 3 (`2.10.0`), Material 3 Adaptive Navigation 3 (`1.3.0-alpha04`), and Hilt Lifecycle ViewModel Compose (`1.3.0`). All dependencies are managed in `gradle/libs.versions.toml`.

## Data Migration from Existing Installations

When migrating Room from v2 to v3, existing bookmarks without an assigned owner remain in the guest space. Existing history entries with a clear account association are linked to that account, while unattributable entries are separated under `legacy`. Existing tokens are cleared, requiring re-authentication. Only the 10 most recent device-wide search records are retained, and the popular feed cache is re-fetched. Installing with a different application ID uses a separate data directory, so update testing must be performed using the same package name and signing key.# Wallora
