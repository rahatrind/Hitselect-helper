# HitSelect Helper

Lightweight client-side Fabric mod for Minecraft Java 1.21.11. It has no in-game HUD, ESP, particles, shaders, or combat visuals. Settings use a vanilla screen, available from Mod Menu (optional) or the configurable **Right Shift** key.

## Controls and behavior

- **H** toggles the master panic switch; both keys can be rebound under **Options → Controls**.
- The settings screen has per-feature toggles, a hitselect mode selector, and delay/CPS/performance sliders. Changes are written asynchronously to `config/hitselect_helper.json`.
- `MANUAL_HELPER` never generates attacks; when enabled, hit recovery plus a full attack cooldown can produce a short audio cue.
- `PAUSE` can defer a manually initiated attack until the selected timing/cooldown conditions are met. `BURST` can issue up to two follow-up attacks after a manual attack. Disable these modes or follow your server's rules if automated inputs are not allowed.
- The sprint, strafe, queue, and hotbar helpers are local input conveniences. The optimization option samples local FPS and client tick duration; a client mod cannot accurately read server TPS or guarantee hit registration over the network.

The mod does not bypass server protections. Use only on servers where these input helpers are permitted.

## Build

Use Java 21 and run `./gradlew build` (Windows: `gradlew.bat build`). The remapped mod JAR is created under `build/libs/`. GitHub Actions builds the project and uploads the JAR as a workflow artifact.
