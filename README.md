# HitSelect Helper

Lightweight client-side Fabric mod for Minecraft Java 1.21.11. It has no in-game HUD, ESP, particles, shaders, or combat visuals. Settings use a vanilla screen, available from Mod Menu (optional) or the configurable **Right Shift** key.

## Controls and behavior

- **H** toggles the master panic switch; both keys can be rebound under **Options → Controls**.
- The settings screen has per-feature toggles, a hitselect mode selector, and delay/CPS/performance sliders. Changes are written asynchronously to `config/hitselect_helper.json`.
- PvP Core and UHC pages provide `MANUAL`, `AUTO`, and `SMART` modes, plus global presets. UHC has a separate master switch and tuning page. **J** (rebindable in Controls) triggers a manual UHC quick-swap action.
- **Auto-Fight & Kits** adds a kit profile selector/detector and manual quick-slot assists, estimated-reach/cooldown/crit/finisher audio cues, clutch and retreat item suggestions, an offline rule-based tactical cue, and an aim-alignment sound cue when the crosshair is already on a nearby player. **G** (rebindable in Controls) invokes the manual quick-swap action. The aim cue never moves the view or attacks. These features do not automate attacks or guarantee item placement; they do not implement server-side behavior. “AI advisor” is local rules, not a machine-learning model or cloud service.
- `MANUAL_HELPER` never generates attacks; when enabled, hit recovery plus a full attack cooldown can produce a short audio cue.
- `PAUSE` can defer a manually initiated attack until the selected timing/cooldown conditions are met. `BURST` can issue up to two follow-up attacks after a manual attack. Disable these modes or follow your server's rules if automated inputs are not allowed.
- UHC helpers include source-fluid scooping, hotbar selection for MLG, fire, healing, lava, and cobweb tools, plus durability sound warnings. Auto-selection does not automatically place every selected item; water/lava placement and projectile use may still require your own click. Server plugins can deny or alter interactions.
- `SMART` currently uses local FPS and limited target/health context. Ping compensation can adjust queued timing from client-reported player-list latency, but a client mod cannot read authoritative server TPS or guarantee hit registration.

The mod does not bypass server protections. Use only on servers where these input helpers are permitted.
Queued attacks are canceled if both Input Queuing and the active PAUSE timing helper are disabled, preventing stale queued actions after a feature is turned off.

## Build

Use Java 21 and run `./gradlew build` (Windows: `gradlew.bat build`). The remapped mod JAR is created under `build/libs/`. GitHub Actions builds the project and uploads the JAR as a workflow artifact.
