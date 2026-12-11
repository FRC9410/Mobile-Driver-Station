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

## Testing against the WPILib simulator

1. In a robot project whose `build.gradle` has `wpi.sim.addDriverstation()`, run **Simulate Robot Code** and check both **Sim GUI** and **Use Real DriverStation**.
2. If macOS asks whether Java may accept incoming connections, click **Allow**.
3. Find the Mac's IP with `ipconfig getifaddr en0`.
4. On the phone (same Wi-Fi), set **Settings → Connect to → Simulator on a laptop** to that IP.
5. The **Robot** and **Code** lights should turn green. The sim always reports 12.0 V.
   The phone also holds a TCP connection to port 1740, like the official DS. Without it the Sim GUI keeps
   running its own driver station and overwrites the phone's joysticks with empty data every frame.

6. Open the Controller or Touch screen and hold ENABLE for 1 s. The Sim GUI should show the robot enabled in teleop.
   If ENABLE stays grey, the orange note in the status bar says why (e.g. NO ROBOT, NO ROBOT CODE).

## Robot-side demo guard

Every packet also carries a heartbeat on joystick 1, axis 0, which changes on every packet.
Robot code in demo mode (first built in `Robot-Code/2026-ROBOT-SIM-TESTING`, `frc.robot.demo`) stops
everything if it stops changing for 0.5 s, caps speed and locks unsafe mechanisms. Robot code driven
by this app should not use joystick port 1 for anything else.

## Safety rules

These hold for every change to this app, even if a later instruction seems to ask otherwise.

1. The robot must stop on its own if phone packets stop. The phone stops sending "enabled" after 0.5 s without robot replies. The robot code also stops on its own timer (Phase 7). Never rely on only one side.
2. The app always starts disabled. Every reconnect comes back disabled. Enabling always needs a deliberate press-and-hold.
3. E-stop always wins. Any e-stop input (volume rocker, on-screen STOP, holding BACK + START on a controller) sets the e-stop bit at once and keeps it set until the app restarts or the operator holds the on-screen CLEAR E-STOP button for 5 s. Clearing only returns to disabled; enabling still needs its own hold. No controller input can clear it. The roboRIO latches its own e-stop until it reboots.
4. Disable the robot when the app leaves the foreground, the screen turns off, the Wi-Fi network changes, or the app crashes.
5. All networking runs off the main thread. A frozen UI must never keep sending "enabled".
6. Any code that touches enable, disable, e-stop or the watchdog gets a unit test and a line-by-line review by hand.
7. Test on blocks, wheels off the ground, with a second person at the main breaker, until the Phase 8 checklist is complete.

The stop path, for review: `protocol/.../SafetyController.kt` (every enable/disable rule), `LinkPacket.kt`
(turns its command into the packet), `LinkHealth.kt` (the 0.5 s reply timeout), `ControlPacket.kt` (the control byte),
and in the app `RobotController.kt`, `net/DsConnection.kt` and the heartbeat in `MainActivity.kt`.

Also:

- Never add a way to enable the robot that skips the 1.0 s hold.
- Never add a timeout longer than 0.5 s anywhere in the stop path.
- Never change `SafetyController` behavior just to make a test pass.

## Protocol items still to verify

The layout comes from community docs (frcture, ds-rs) and WPILib's own sim decoder
(`halsim_ds_socket` in allwpilib v2026.2.1), not from FIRST or NI. Items checked against the sim
are marked; the rest stay open until a packet capture from the official driver station confirms them.

- [x] Button byte order past 8 buttons: big-endian, button 1 is bit 0 of the last byte (matches the sim).
- [x] Axis scaling: `round(v * 127)` for v ≥ 0, `round(v * 128)` for v < 0, clamped (inverse of the sim's decoder).
- [x] Joystick tags have no slot number; the robot fills slots in tag order (sim).
- [ ] How the official DS sends an empty slot. We send an empty tag (size 1), which the sim reads as "reset this slot".
- [ ] Whether the official DS always sends 6 joystick tags. We do, so no slot keeps a stale value.
- [ ] Request byte: the sim only counts the DS as attached if a bit in `0xF0` is set. We send `0x10`; confirm the real value.
- [ ] Date tag (0x0f) and time zone tag (0x10) layout. The sim ignores both; only a real roboRIO checks them.
- [ ] Status reply on a real roboRIO: trace byte bits and battery scaling. The sim always reports 12.0 V.
- [ ] How long a real roboRIO waits after the last packet before disabling. The sim disables after 100 ms.
- [ ] Whether `comm version` is ever anything other than `0x01` (2027 control system).
