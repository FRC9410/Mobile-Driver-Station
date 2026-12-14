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

## Problems found

-
