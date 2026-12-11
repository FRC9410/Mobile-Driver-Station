# Phone Driver Station

An Android app that acts as the FRC driver station for **outreach demos**. It connects to a roboRIO over Wi-Fi, enables and disables the robot, sends joystick data and stops the robot fast when anything goes wrong.

> **Demos only.** Never use this app at a competition or on an FMS field. Use the official driver station there.

Version 1 is teleop only: no autonomous, test mode, FMS or match timer.

## Project layout

| Module | What it is |
| --- | --- |
| `:protocol` | Plain Kotlin/JVM library: packet encoding, decoding and the safety state machine. No Android imports (a test enforces this), so its tests run on a computer with no phone. |
| `:app` | The Android app: Jetpack Compose UI, sockets and input handling. Depends on `:protocol`. |

Package: `org.team9410.phoneds`. `minSdk` 26, `targetSdk` 37, `compileSdk` 37.2.

## Building

**Android Studio:** File → Open, pick this folder, then press Run with a phone plugged in (USB debugging on).

**Command line (macOS):** Gradle needs a JDK, and Android Studio ships one:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

```bash
./gradlew :protocol:test
```

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:installDebug
```

The last one installs on a phone connected over USB debugging. On Windows use `gradlew.bat` and set `JAVA_HOME` to Android Studio's `jbr` folder.

## Safety rules

These hold for every change to this app, even if a later instruction seems to ask otherwise.

1. The robot must stop on its own if phone packets stop. The phone stops sending "enabled" after 0.5 s without robot replies. The robot code also stops on its own timer (Phase 7). Never rely on only one side.
2. The app always starts disabled. Every reconnect comes back disabled. Enabling always needs a deliberate press-and-hold.
3. E-stop always wins. Any e-stop input (volume rocker, on-screen STOP, holding BACK + START on a controller) sets the e-stop bit at once and keeps it set until the app restarts or the operator holds the on-screen CLEAR E-STOP button for 5 s. Clearing only returns to disabled; enabling still needs its own hold. No controller input can clear it. The roboRIO latches its own e-stop until it reboots.
4. Disable the robot when the app leaves the foreground, the screen turns off, the Wi-Fi network changes, or the app crashes.
5. All networking runs off the main thread. A frozen UI must never keep sending "enabled".
6. Any code that touches enable, disable, e-stop or the watchdog gets a unit test and a line-by-line review by hand.
7. Test on blocks, wheels off the ground, with a second person at the main breaker, until the Phase 8 checklist is complete.

Also:

- Never add a way to enable the robot that skips the 1.0 s hold.
- Never add a timeout longer than 0.5 s anywhere in the stop path.
- Never change `SafetyController` behavior just to make a test pass.

## Protocol items still to verify

These come from community docs (frcture, ds-rs), not FIRST or NI. They stay open until a packet capture from the official driver station confirms them.

- [ ] Byte order of the button bytes when a joystick has more than 8 buttons.
- [ ] How the official driver station sends an empty joystick slot.
- [ ] Whether the official driver station always sends 6 joystick tags.
- [ ] Axis scaling from float to byte (plan: `round(v * 127)` for v ≥ 0, `round(v * 128)` for v < 0, clamped to -128..127).
- [ ] How long the roboRIO waits after the last packet before disabling on its own.
- [ ] Whether `comm version` is ever anything other than `0x01` (2027 control system).
