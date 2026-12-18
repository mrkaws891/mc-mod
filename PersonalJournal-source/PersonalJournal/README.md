# Personal Journal (Fabric, client-side, Minecraft 26.4)

A private medieval-book journal opened from a tiny book icon on the inventory screen.
Client-only: nothing is sent to servers, no server install needed.
Notes are stored in `config/personal_journal/notes.json` (with `notes.json.bak` from the previous save).

## Build the jar
**Easiest (no setup):** push this folder to a GitHub repo. The included workflow builds it with
Java 25 + Gradle 9.8.0 and attaches `personal-journal-*.jar` under Actions > latest run > Artifacts.

**Locally:** install JDK 25 and Gradle 9.8.0, then run `gradle build`. The jar is in `build/libs/`
(use the one without `-sources`). Put it in `mods/` with Fabric Loader 0.20.1+ and Fabric API for 26.4.

## If the build fails
This was written without being able to compile against 26.4. GUI method names change between
releases. Every draw call is isolated in `Ui.java`; screen opening is in `ScreenOpener.java`.
Likeliest spots: `Ui.text` (GuiGraphicsExtractor text method), `JournalScreen.extractBackground`,
the `MultiLineEditBox.builder()` calls, and `MouseButtonEvent` accessors.
