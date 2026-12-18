# Testing

Run the on-blocks list before every new app version touches a real robot, and the floor list before any demo. Two people: one on the phone, one with a hand on the main breaker. Copy the results table for each session.

## Session

| | |
|---|---|
| Date | |
| App commit (`git log --oneline -1`) | |
| Robot code branch / commit | |
| `DEMO_MODE` | true / false |
| Robot (roboRIO / Systemcore) | |
| Phone and controller | |
| Testers | |

## Setup

- [ ] Robot on blocks, wheels off the ground.
- [ ] Someone at the main breaker the whole time.
- [ ] Phone on the robot radio's Wi-Fi. Settings → Team: team number set, Connect to: Robot (`10.94.10.2`).
- [ ] Status bar shows the robot connected with robot code and a battery voltage.

## On blocks

| # | Test | Expected | Pass? | Notes |
|---|---|---|---|---|
| 1 | Launch the app | Robot starts disabled | | |
| 2 | Tap ENABLE quickly | Nothing happens | | |
| 3 | Hold ENABLE 1 s | Robot enables | | |
| 4 | Drive with the controller | Sticks and triggers smooth, no flicker | | |
| 5 | DISABLE | Robot disables at once | | |
| 6 | STOP while enabled | Robot e-stops | | |
| 7 | Hold CLEAR E-STOP 5 s | App goes to disabled, status shows "Rebooting roboRIO" | | |
| 8 | Wait for the reboot | roboRIO drops off, comes back with robot code; how long? | | s |
| 9 | Re-enable after the reboot | Enables normally | | |
| 10 | Volume down while enabled | E-stops (then clear and reboot) | | |
| 11 | Volume up while enabled | E-stops (then clear and reboot) | | |
| 12 | Hold BACK + START while enabled | E-stops (then clear and reboot) | | |
| 13 | Settings → Robot, hold REBOOT ROBORIO 2 s | roboRIO reboots | | |
| 14 | Settings → Robot, hold RESTART CODE 2 s | Status shows "Restarting robot code"; robot code drops and comes back without a roboRIO reboot; how long? | | s |
| 15 | Force-stop the app while driving | Wheels stop; how fast? | | s |
| 16 | Turn off the phone's Wi-Fi while driving | Wheels stop; how fast? | | s |
| 17 | Turn off the robot radio while driving | Wheels stop; how fast? | | s |
| 18 | Lock the screen with the power button | Robot disables | | |
| 19 | Have someone call the phone | Robot disables | | |
| 20 | Pull down the notification shade | Robot disables | | |
| 21 | Turn off the controller while driving | Robot disables | | |
| 22 | Touch mode: drive with the on-screen sticks | Works | | |
| 23 | 15 minutes of continuous driving | No dropouts; note phone battery and heat | | |

## Demo mode only (`DEMO_MODE = true`)

| # | Test | Expected | Pass? | Notes |
|---|---|---|---|---|
| 24 | Enable from a laptop DS (no phone) | Enables, but nothing moves | | |
| 25 | Touch mode, full stick | Speed capped (check wheel speed in logs) | | |
| 26 | Controller mode, full stick | Normal speed | | |
| 27 | Intake, eject, shooter from the controller | All work | | |
| 28 | Force-stop the app while running a mechanism | Mechanism and drive stop within 0.5 s | | |
| 29 | After a guard trip, reopen the app and re-enable | Works again only after disable + enable | | |
| 30 | Robot console / log | Shows "DemoGuard: phone heartbeat lost" for each trip | | |

## On the floor (empty room, after blocks pass)

| # | Test | Expected | Pass? | Notes |
|---|---|---|---|---|
| 31 | Test STOP once with the robot on the ground | E-stops | | |
| 32 | Walk 10 m away while driving | Still smooth; stops if the link drops | | |
| 33 | Walk behind a wall or crowd | Same | | |
| 34 | Hand the phone to someone new, explain STOP and volume buttons in under a minute | They can use it | | |

## Protocol checks

The packet layout comes from community docs (frcture, ds-rs) and WPILib's sim decoder (`halsim_ds_socket` in allwpilib v2026.2.1), not from FIRST or NI. Checked items match the sim. Tick the rest off as a real roboRIO (or a Wireshark capture of the official driver station) confirms them.

- [x] Button byte order past 8 buttons: big-endian, button 1 is bit 0 of the last byte.
- [x] Axis scaling: `round(v * 127)` for v ≥ 0, `round(v * 128)` for v < 0, clamped.
- [x] Joystick tags have no slot number; the robot fills slots in tag order.
- [x] The DS keeps TCP port 1740 open.
- [x] Request byte `0x10` makes the roboRIO count the phone as a driver station. Test 3 enabled a real roboRIO.
- [ ] Six joystick tags, empty slots sent as a size-1 tag. Confirmed if test 4 has no stuck or jumping inputs. The official DS's own format needs a capture.
- [ ] Status reply: battery scaling and trace byte. Compare the app's voltage with a multimeter or the robot's log; Code turns green only with robot code running.
- [ ] How long the roboRIO waits after the last packet before disabling (sim: 100 ms). Tests 15–17 give the time.
- [ ] Date tag (`0x0f`) and time zone tag (`0x10`) layout. Check the roboRIO's log timestamps; a capture confirms the format.
- [ ] Whether `comm version` is ever anything other than `0x01` (2027 Systemcore only).

## Problems found

- Clearing an e-stop took about 5 minutes before robot code was back (session 1, test 8). A roboRIO reboot plus robot code start should be about a minute. Not known yet whether the roboRIO, the robot code, or the phone reconnecting is slow. Next time, time the roboRIO's status light and the app's status bar separately.

## Results

### Session 1: first real roboRIO, partial

| | |
|---|---|
| Date | Reported 2026-12-18 |
| App commit | Not recorded (`10db1be` was the latest) |
| Robot code branch / commit | 2026-Robot-Powerlib-Rewrite `DsAppTesting` (not confirmed which commit) |
| `DEMO_MODE` | true |
| Robot | roboRIO |
| Phone and controller | Touch mode, no controller plugged in |

Most mechanisms were off the robot, so only drive was tested.

| # | Result | Notes |
|---|---|---|
| 3 | Pass | Robot enabled |
| 6 | Pass | STOP e-stopped |
| 7 | Pass | Clear rebooted the roboRIO |
| 8 | Pass, slow | About 5 minutes. See Problems found |
| 9 | Pass | Re-enabled and drove after the reboot |
| 10 / 11 | Pass | A volume button e-stopped (which one not noted) |
| 22 | Pass | Wheels drove with the on-screen sticks |

Not run: everything else, including the controller tests (4, 12, 21, 26), the dropout timings (15–17) and the mechanism tests (27, 28).
