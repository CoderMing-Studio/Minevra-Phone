# Minevra Phone

A native Android Phone & Dialer application built with **Kotlin**, **Jetpack Compose**, and **Material 3**, inspired by the Chinese version of Xiaomi HyperOS / MIUI Dialer.

## Highlights

- **Default Dialer Role & Telecom Integration**
  - Registers `MinevraInCallService` (`android.telecom.InCallService`) and `MinevraCallScreeningService` (`android.telecom.CallScreeningService`).
  - Handles `RoleManager.ROLE_DIALER`, `ACTION_DIAL`, `ACTION_VIEW` (`tel:`), and `ACTION_CALL_BUTTON` so it appears reliably in Android & Xiaomi HyperOS *Default apps > Dial*.
  - Onboarding flow for setting Minevra Phone as the default dialer and granting runtime permissions.
- **HyperOS-Inspired Minimalist Design**
  - Crisp Light Mode and True OLED Black (`#000000`) / Neutral Charcoal Dark Mode with Xiaomi HyperOS Messaging-inspired vibrant green accents (`#26C958`) and neutral gray avatars.
  - Generous `20dp–28dp` rounded corners, spring animations, and bold tabular numerals (`tnum`) on the dialpad and live call timer.
  - Localized in **English** (default) and **Turkish** (`values-tr`).
- **2-Tab Navigation**
  - **Recents / Dialer:** Smart consecutive call grouping (e.g. `John Doe (3)`), `All` / `Missed` filter chips, top search bar, tap-to-call & right-side detail chevron, and a smooth slide-up **T9 Dialpad** with haptic feedback, DTMF tones, and **Dual SIM** (`SIM 1` / `SIM 2`) pills.
  - **Contacts:** Syncs directly with the device's standard Contacts provider (`ContactsContract`), with Favorites at the top, an interactive **A–Z fast-scroll index rail**, in-app Contact Detail + Call History, and in-app Create/Edit Contact.
- **Full-Screen In-Call & Incoming UI**
  - Lockscreen-ready `InCallActivity` with proximity sensor wake-lock.
  - Incoming call screen with spring **slide-to-answer** / **slide-to-decline** and **Quick-Reply SMS** chips (opens the default SMS app pre-filled without requiring `SEND_SMS`).
  - Active call grid: Mute, In-Call DTMF Keypad overlay, Speaker / Audio Route selector, Hold/Resume, Add Call, and Call Recording (`MediaRecorder` with graceful OS restriction notice & in-app playback in Settings).
- **Settings**
  - Theme selector (System / Light / Dark), Dialpad touch tones, Haptics, T9 search toggle, Auto-record calls toggle, Call Recordings manager, and Blocked Numbers manager (`BlockedNumberContract` + `CallScreeningService`).

## Build & Run

- **Min SDK:** 26 (Android 8.0)
- **Target SDK:** 35 (Android 15)
- **Package ID:** `com.coderming.minevraphone`

```bash
./gradlew testDebugUnitTest assembleDebug
```
