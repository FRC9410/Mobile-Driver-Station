<div align="center">

<img src="branding/9410-powerhouse-logo_full-color_transparent.svg" alt="Team 9410 Powerhouse logo" width="160">

# Powerhouse Driver Station

**Drive an FRC robot from an Android phone, for outreach demos.**<br>
Plug in a controller or use the on-screen sticks, hold ENABLE, and drive.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![FRC](https://img.shields.io/badge/FRC-Team%209410-0066B3)

</div>

> [!WARNING]
> **Demos only.** Never use this app at a competition or on an FMS field. Use the official driver station there.

## Contents

- [What it does](#what-it-does)
- [How enabling works](#how-enabling-works)
- [Getting started](#getting-started)
  - [Using it with your robot code](#using-it-with-your-robot-code)
  - [Demo mode (robot side)](#demo-mode-robot-side)
  - [Testing against the WPILib simulator](#testing-against-the-wpilib-simulator)
- [Safety rules](#safety-rules)
- [Development](#development)
- [Robot testing checklist](TESTING.md)

![Touch driving screen](docs/images/touch.png)

| Menu | Controller mode |
| --- | --- |
| ![Menu](docs/images/menu.png) | ![Controller mode](docs/images/controller.png) |
| **Settings: team and connection** | **Settings: theme** |
| ![Team settings](docs/images/settings-team.png) | ![Theme settings](docs/images/settings-theme.png) |

## What it does

- **Two ways to drive:** a USB-C or Bluetooth controller (Xbox, PlayStation, Backbone-style), or on-screen sticks and buttons. Robot code sees an Xbox controller on joystick port 0.
- **Hold to enable:** ENABLE needs a 1 s hold. DISABLE and STOP act the moment you touch them.
- **Many ways to stop:** STOP, either volume button, or holding BACK + START on the controller e-stops. Clearing an e-stop takes a 5 s hold and only goes back to disabled.
- **Live status:** robot connection, robot code and battery voltage, plus a note saying why the robot disabled or why ENABLE is grey.
- **Any team:** set your team number and connect through the robot radio, Systemcore Wi-Fi, a simulator on a laptop, or a custom address. Pick any accent color.

Teleop only: no autonomous, test mode, FMS or match timer.

## How enabling works

Every 20 ms the phone sends the robot one small UDP packet (port 1110), just like the official driver station. Byte 3 of each packet is the control byte: bit `0x04` means **enabled**, bit `0x80` means **e-stop**. The rest of the packet carries the joystick values. The robot answers every packet (port 1150) with its battery voltage and whether robot code is running.

```mermaid
sequenceDiagram
    participant P as Phone
    participant R as Robot
    loop every 20 ms
        P->>R: control byte (enabled? e-stop?) + joysticks
        R->>P: battery, robot code running
    end
```

The phone sets the enabled bit only while the `SafetyController` allows it:

- **To enable:** you held ENABLE for 1 s, the robot replied in the last 0.5 s with code running, and the app's screen is responding.
- **To disable:** the next packet simply has the bit cleared, so the robot disables within 20 ms. This happens when you press DISABLE, replies stop for 0.5 s, robot code stops, the controller disconnects, you leave the app, or the app freezes.
- **If the phone dies:** packets stop, and the robot disables itself on its own timer.

The phone also keeps a TCP connection open on port 1740, like the official driver station. It carries no commands, but WPILib's simulator needs it (see below).

## Getting started

1. **Install:** open this folder in Android Studio and press **Run** with your phone plugged in (USB debugging on).
2. **Set up:** in **Settings**, enter your team number and pick how to connect. **Robot radio** uses `10.TE.AM.2`.
3. **Connect:** join the robot's Wi-Fi. **Robot** and **Code** turn green.
4. **Drive:** pick Controller or Touch, then hold **ENABLE**.

> [!TIP]
> The first time it opens, Android 17 asks to let the app reach devices on your local network. Tap **Allow**.

### Using it with your robot code

No changes are needed to drive. Write robot code as usual with `CommandXboxController(0)`. Don't use **joystick port 1**, because the phone sends its demo heartbeat there.

### Demo mode (robot side)

For public demos, robot code can add a second safety layer that doesn't trust the phone. The phone's heartbeat on joystick 1 (axis 0) changes on every packet, and demo-mode robot code stops everything if it freezes for 0.5 s. Touch driving is speed-capped; a real controller (button 1 on joystick 1) drives at normal speed. Autonomous is off.

The reference version is in `Robot-Code/2026-ROBOT-SIM-TESTING`, package `frc.robot.demo` (`DemoConstants`, `DemoGuard`, `DemoDriveLimiter`). Turn it on with `DemoConstants.DEMO_MODE`.

### Testing against the WPILib simulator

1. In a robot project whose `build.gradle` has `wpi.sim.addDriverstation()`, run **Simulate Robot Code** and check both **Sim GUI** and **Use Real DriverStation**.
2. If macOS asks whether Java may accept incoming connections, click **Allow**.
3. Find the laptop's IP. On a Mac: `ipconfig getifaddr en0`.
4. On the phone (same Wi-Fi), set **Settings → Connect to → Simulator on a laptop** to that IP.
5. **Robot** and **Code** turn green (the sim always reports 12.0 V). Hold ENABLE and drive.

> [!NOTE]
> - The Sim GUI runs its own driver station until a real one connects on TCP port 1740. Until then it overwrites joystick 0 with empty data every frame, which makes held buttons flicker. The phone keeps this connection open for you.
> - The sim disables the robot after 100 ms with no packet, and phone Wi-Fi can hiccup longer than that. Raise it in `build.gradle` with `wpi.sim.envVar("DS_TIMEOUT_MS", "500")`.

## Safety rules

> [!IMPORTANT]
> These are how this app is built and how we change it. They aren't enforced on anyone else: if you fork it and change or remove them, the safety of your robot is on you.

1. The robot must stop on its own if phone packets stop. The phone stops sending "enabled" after 0.5 s without robot replies. The robot code also stops on its own timer (demo mode). Never rely on only one side.
2. The app always starts disabled. Every reconnect comes back disabled. Enabling always needs a deliberate press-and-hold.
3. E-stop always wins. Any e-stop input (volume button, on-screen STOP, holding BACK + START on a controller) sets the e-stop bit at once and keeps it set until the app restarts or the operator holds the on-screen CLEAR E-STOP button for 5 s. Clearing only returns to disabled; enabling still needs its own hold. No controller input can clear it. The roboRIO latches its own e-stop until it reboots, so clearing also asks it to reboot (about a minute). Settings → Robot has 2 s holds to restart robot code or reboot the roboRIO any time the robot is disabled.
4. Disable the robot when the app leaves the foreground, the window loses focus (notification shade, call screen, system dialog), the screen turns off, the Wi-Fi network changes, or the app crashes.
5. All networking runs off the main thread. A frozen UI must never keep sending "enabled".
6. Any code that touches enable, disable, e-stop or the watchdog gets a unit test and a line-by-line review by hand.
7. Test on blocks, wheels off the ground, with a second person at the main breaker, until the real-robot checklist is complete.

Also:

- Never add a way to enable the robot that skips the 1.0 s hold.
- Never add a timeout longer than 0.5 s anywhere in the stop path.
- Never change `SafetyController` behavior just to make a test pass.

### The stop path, for review

| Module | File | What it does |
| --- | --- | --- |
| `:protocol` | `SafetyController.kt` | Every enable and disable rule |
| `:protocol` | `LinkPacket.kt` | Turns its command into the packet |
| `:protocol` | `LinkHealth.kt` | The 0.5 s reply timeout |
| `:protocol` | `ControlPacket.kt` | The control byte |
| `:app` | `RobotController.kt` | The screen's handle on `SafetyController`; buttons call in here |
| `:app` | `net/DsConnection.kt` | Sends the packets |
| `:app` | `MainActivity.kt` | The UI heartbeat and focus hook |

## Development

| Module | What it is |
| --- | --- |
| `:protocol` | Plain Kotlin/JVM library: packet encoding and decoding, the safety controller and input math. No Android imports (a test enforces this), so its tests run on a computer with no phone. |
| `:app` | The Android app: Jetpack Compose UI, sockets and input handling. Depends on `:protocol`. |

Package `org.team9410.phoneds`. `minSdk` 26, `targetSdk` 37, `compileSdk` 37.2.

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

The last one installs on a phone connected with USB debugging. On Windows use `gradlew.bat` and set `JAVA_HOME` to Android Studio's `jbr` folder.

The packet layout comes from community docs and WPILib's sim decoder, not from FIRST or NI. What still needs a real roboRIO to confirm is in [TESTING.md](TESTING.md#protocol-checks).
