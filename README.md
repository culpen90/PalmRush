# Palm Rush

A single-player, offline 3D driving and action game for Android. Explore Sol Bay on foot or by car. Run jobs, steal rides, shake patrols and collect the 24 hidden mixtapes.

**[Download the signed Android APK](https://github.com/culpen90/PalmRush/releases/latest/download/PalmRush.apk)** · [Release notes and checksum](https://github.com/culpen90/PalmRush/releases/latest) · [Gameplay video · 28 seconds](https://github.com/culpen90/PalmRush/releases/download/v1.0.0/PalmRush-gameplay.mp4)

![Palm Rush in Sol Bay, with the starting coupe on the beachfront](docs/palm-rush.png)

## Play

Use a device running Android 8.0 or newer with OpenGL ES 3.0. Download `PalmRush.apk` from [GitHub Releases](https://github.com/culpen90/PalmRush/releases), open it on your device and tap **Install**. For updates, install the new APK over the previous release to keep your progress.

Open **Palm Rush** in landscape. Tap **Hit the streets**, tap the yellow **Enter** button next to the coupe, and hold **Gas**. Follow the gold route north. Aim for the striped launch ramp on the right side of the boulevard.

| Action | Touch | Keyboard |
| --- | --- | --- |
| Run | Drag the left stick | W A S D or arrows |
| Look around | Swipe open space | Drag with the mouse |
| Enter or leave a ride | Door icon near a vehicle or while stopped | E |
| Jump or shoot on foot | Jump or crosshair, hold to fire | Space or F |
| Accelerate or brake | Hold Gas or Rev. Keep holding Rev to reverse. | W or S |
| Steer | Left and right arrows | A or D |
| Drift | Turn while holding Drift | Space |
| Boost | Hold the lightning bolt | Shift or N |
| City map | Tap radar | M |
| Garage | Pause → Garage | G |
| Pause or back | Pause button or Android Back | P or Escape |

The map shows the streets, bridges, ramps and remaining tapes. Tap a street to set a mint waypoint. Clear it to bring back the gold job route. Tap **Pause → Jobs** to start an unlocked contract, replay a completed job or leave the campaign for free roam.

In a chase, break line of sight and keep moving until the mint bar fills. At high heat, watch out for the helicopter. Earn money by completing jobs, collecting tapes, landing jumps, drifting and escaping. Spend it in the garage on power, armor, boost capacity and repairs. Garage paint changes are free. On foot, use **Garage → Call Coupe** to have your car brought nearby. Music, effects, lighting, aim assist and camera shake are adjustable in Settings.

### Arcade

Select **Pause → Arcade** to enter an event. An event starts a fresh run with its own vehicle and keeps your banked earnings and upgrades.

- **Coast duel** pits you against Ace over seven gates.
- **Five alarm** starts you with five stars. Survive for a minute and drive farther for more cash.
- **Cab rush** gives you 90 seconds to drop off three fares.
- **Stunt show** scores drifting, jumping and close passes. Reach 650 points in 75 seconds.

The game saves completed jobs, upgrades, money, paint, tapes, best scores and settings locally. Returning from the background resumes at the pause screen. A cold start returns you to Palm Drive at the start of your next job. In-progress encounters, event positions and current vehicles are transient.

## Build

The project uses the included Gradle wrapper, Java 17 language features, Android SDK Platform 36 and Build Tools 36.0.0. Use a Gradle-compatible JDK such as Android Studio's bundled JBR 25. Set `ANDROID_HOME` or point `local.properties` at the SDK.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug build is at `app/build/outputs/apk/debug/app-debug.apk`. Debug and release share the same application ID but use different keys. Install them on separate emulators to avoid removing saved data.

Run `./tools/package.sh` on macOS or Linux with Bash, OpenSSL and shasum to test, minify and sign the release APK. The script writes `dist/PalmRush.apk` and `dist/PalmRush.apk.sha256` and verifies the APK signature and zip alignment. The first run creates a private signing identity in the ignored `.signing/` directory. Back up the key and password privately to keep the ability to issue updates. Set `PALM_RUSH_KEY_DIR` to use a different signing directory. Never distribute this directory with the game. A fresh source checkout generates a different identity.

## Project layout

- `Game`, `Streets`, `City`, `AirPatrol`, `Contracts` and `Arcade` run the fixed 60 Hz world simulation.
- `Architecture`, `Models` and `Mesh` generate original scenery, vehicles, characters and effects. `Renderer` uses the GLES shaders in `res/raw`.
- `Hud` and `Art` render the native overlay and map multitouch pointers to actions.
- `Synth` sequences music and sound effects through AudioTrack. `SaveStore` persists progress with SharedPreferences.
- JVM tests in `app/src/test` cover navigation, campaign transitions, movement, combat, arrests, upgrades, scoring and a controlled head-to-head race.

The game runs offline using Android platform APIs. It has no third-party runtime dependencies, ads or in-app purchases.
