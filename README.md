# PvP Helper

PvP Helper is a client-only Fabric mod for Minecraft Java 1.21.11. It registers **no keybindings** and sends no gameplay actions unless you explicitly click one of its buttons while an inventory or supported container is open. It does not automate attacks, use items, change hotbar selection, alter the camera, draw HUD overlays, or require a server-side mod.

## Access and controls

- Open settings from **Mods → PvP Helper → Settings** (Mod Menu is optional), or click the small **⚙** button in the player inventory.
- Inventory and supported chest/barrel/shulker screens can show compact **Sort**, **Stack**, **Take**, and **Dump** buttons. Each action only runs after a direct button click and uses ordinary container slot interactions. Sorting touches only the main inventory or container slots; it does not sort the hotbar or armor.
- Enable **Protect selected hotbar slots** and click the protected-slot selector in settings to cycle through hotbar positions. **Dump** skips protected positions.
- Settings are saved asynchronously to `config/pvp_helper.json`.

## Feedback and recommendations

The optional offline advisor can report sustained low FPS, summarize observed manual attack attempts after a quiet period, and offer a post-fight equipment/health tip. It runs locally without an external AI service. The kit tuner only labels the current hotbar profile; it never changes slots. Performance-mod detection is informational and writes detections to the log.

No HUD, crosshair tint, particles, or other in-game combat visuals are added. Attack summaries count client-side attack callback attempts, not server-confirmed hits. Server plugins and permissions can affect container interactions; test sorting/deposit behavior with valuable items protected.

## Build

Requires Java 21. Run `./gradlew build`; the remapped JAR is written to `build/libs/pvp-helper-<version>.jar`. GitHub Actions builds on Java 21 and uploads the JAR artifact.
