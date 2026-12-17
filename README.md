# ERYDON Metrakron

![Animated ERYDON Metrakron logo](docs/branding/metrakron-logo.gif)

ERYDON Metrakron is a client-side Fabric mod that shows an honest,
self-measured loading clock. One universal JAR contains a small, tested adapter
for each supported Minecraft version; Fabric selects the one exact match and
rejects versions Metrakron has not tested.

Metrakron does not depend on the ERYDON mod.

The universal bundle stores the unchanged textures and fonts once, shared by all
12 exact-version adapters. Keep the universal JAR intact: its small nested adapters
are not standalone installs. The desktop helper loads its selected adapter together
with the outer bundle to access those same assets.
Only the small Mod Menu icon is retained locally in each adapter, because Mod Menu
resolves icons within each mod's own container.

## What's new in 1.2.1

Mod Menu now shows the full Metrakron name on its icon. The optional loading
log animates all six Collection names in both the desktop window and the
in-game timer. If the header has too little space for the logo or the artwork
cannot load, the timer shows the Metrakron name in text.

## Appearance

With the matching **Mod Menu** installed, open **Mods → ERYDON Metrakron → Configure**.
Choose all 27 ERYDON gallery stones, with pale Glacium as the default; classical Cinzel, clean Lato,
or monospaced Space Mono type; and bronze or silver
inlay. The preview updates immediately. Save applies the choices to future loads.
**Randomise appearance** previews a different font and a new combination of stone
and inlay. It keeps your timer position and loading log settings.
Cancel or Escape discards edits, and Reset restores the original choices.
Text colour and an opposing drop shadow are selected automatically for readability.
Stones retain their original colours, with no tint or colour wash; veined stones
remain available and pale Glacium is the default.
Mod Menu is optional; the timer still works without it.

Turn on **Loading log** in Configure and choose **Save** to show recent messages
in a black box below the timer during startup and world loading. Regular lines
are white, warnings are orange, and up to five recent errors stay pinned at the
top in red. ERYDON, Daedalon, Themelios, Lithotheca, Metrakron and Botanikos
appear as animated full-name plaques in both the desktop window and the
in-game timer. A line with plaques takes two rows to keep names legible.
If a plaque is unavailable or too wide for the log, its name stays as text.
**Log text** has three sizes for the messages and logos. Normal is the default
and fits up to 20 rows. **Wrap log** fits long messages over several rows and
is on by default. These settings affect the display only. The loading log
defaults to off.

Use **Export log** in Configure to save warnings, errors, or both from the
current Minecraft log. The export includes any attached stack traces and is
saved as a text file in the instance's `logs/metrakron` folder.

The **Position** control cycles through the four corners and the centre of each
edge of the Minecraft window. It applies to both the floating desktop window and
the in-game fallback. **Save** remembers the choice; **Cancel** restores the previous
settings, and **Reset** returns the position to the top left. Older configurations
keep their existing appearance and default to the top left.

The countdown bar starts full and empties against Metrakron's own learned time,
not Minecraft progress. During learning or overtime it remains empty, with the
learning/relearning heading explaining why. Timer digits use fixed-width slots.

Source and issue tracking are public at
[`erydon-mod/metrakron`](https://github.com/erydon-mod/metrakron).

## Install

Install `metrakron-fabric-universal-1.2.1.jar` and the matching Fabric API for
the game version. Do not install one of the internal adapter JARs separately.
Metrakron follows the minimum Loader version already required by that Fabric
API instead of forcing every older modpack onto the newest Loader.

The current universal download supports these exact releases:

| Java used by Minecraft | Minimum Fabric Loader | Supported Minecraft versions |
| --- | --- | --- |
| Java 17 | 0.16.10 | 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4 |
| Java 21 | 0.16.10 | 1.20.6, 1.21.1, 1.21.4 |
| Java 21 | 0.16.13 | 1.21.8 |
| Java 21 | 0.17.3 | 1.21.11 |
| Java 25 | 0.18.4 | 26.1.2 |
| Java 25 | 0.19.3 | 26.2 |

Those are exact compatibility points, not an untested claim that every release
between 1.18.2 and 26.2 is interchangeable.

## What it measures

- Startup timing begins on the first rendered Mojang splash frame and ends on
  the first genuinely usable screen after the loading overlay has gone. This
  includes first-run accessibility screens and custom main-menu routes.
- Singleplayer timing begins when a world entry is played, remains visible
  through reading, generation, and joining screens, and ends only after three
  consecutive ready frames. A loaded world behind the pause menu also counts as
  ready, so background loading does not include time spent waiting to resume.
- Launcher singleplayer Quick Play (including CurseForge's world dropdown and
  Modrinth's world shortcut) uses
  one continuous timer from the first Mojang splash frame through three ready
  world frames (including behind the pause menu). It detects Minecraft's `--quickPlaySingleplayer` argument and keeps
  its own history for each save, separate from menu startup and manual world loads.
  Newer versions' bare Quick Play flag is resolved when Minecraft opens the save.
  Detection is launcher-independent; multiplayer and Realms shortcuts are not
  treated as singleplayer Quick Play.
- Elapsed time is displayed to whole-second precision.
- The clock uses Java's monotonic `System.nanoTime()` source. It never reads
  Minecraft's percentage, progress-bar value, elapsed time, estimated time, or
  time remaining.
- The smaller technical line describes the observed lifecycle stage and common
  work areas, such as registries, data packs, tags, recipes, chunks, terrain,
  lighting, player state, or the first render meshes. It is descriptive only;
  it is not treated as a progress source.

## Learning and countdowns

- A game instance or world with no completed history says `LEARNING` and counts
  elapsed time upwards.
- Later loads say `MAIN MENU IN` or `WORLD READY IN` and count down from
  Metrakron's own average of the latest three completed runs.
- If a load exceeds that average, the heading changes to
  `RELEARNING LOAD TIME` and continues upwards as overtime from `+00:00`.
- Startup history carries across modpack changes in the same game instance.
  World history carries across changes only for the same save folder.
- Cancelled and incomplete loads are never added to the average.
- The first Quick Play launch for a save learns the full duration; subsequent
  launches use the latest three completed Quick Play runs for that same save.
  Existing startup and manual-world measurements are preserved but are not used
  to estimate this different loading route. Quick Play history also survives
  modpack changes within the same game instance.

Earlier single measurements are migrated into the rolling history. Timing data
is local to the game instance at `config/metrakron/baselines.json`.
Clients sharing one instance safely combine their completed timing runs, so one
client cannot overwrite another client's recorded history.

## Freeze-resistant desktop overlay

On Windows, macOS, and Linux/X11, a lightweight child Java process draws the
same upper-left panel and advances its own monotonic display clock even when
Minecraft's window thread stops responding. It starts and exits with Minecraft;
it is not a service, launcher hook, or pre-launch timer. On macOS it runs as a
background UI element so it does not request a Dock icon or menu focus.

The independent loading window includes an underlined `erydon.co.uk` footer.
Clicking it asks the desktop to open `https://erydon.co.uk` in the default
browser when one is available; the window itself remains non-focusable and
never opens the site without a deliberate click.

Linux/Wayland and desktops without dependable Java AWT positioning use the
in-game renderer instead. The measurement remains correct, but that fallback
cannot draw a new frame while Minecraft itself is frozen.

Runtime presentation files are kept under `config/metrakron/`: session-specific
state, helper status and helper logs, timing history, and a SHA-256-named cached
copy of the selected internal adapter. Session-specific names prevent concurrent
Minecraft clients from overwriting one another. They contain no Minecraft
progress estimate.

The loading interface places the animated Portorium logo above the timer on
pale Glacium, with a bevelled edge and recessed polished bronze or silver inlay.
The appearance screen uses matching Portorium controls. Both the independent
window and the in-game fallback animate the logo; saved appearance choices are
preserved. A pre-baked Cinzel atlas makes the text available before Minecraft's
own fonts. The reflection loop is presentation only and never affects timing.
The compact appearance-screen header uses a square animated emblem.
Animation frames are 512x152 pixels, downsampled from the lossless marketing
master; the settings menu and loading panel reuse the same texture. The desktop
helper starts with a 16 MiB Java heap and permits growth to 128 MiB for the
higher-resolution animation. It copies the visible 512x152 frame into one reusable
buffer before desktop drawing, so graphics drivers never convert or cache the
complete animation sheet for a single frame.

## Licence

The current primary licence for Oliver-owned code, assets and documentation is
Oliver's Minecraft Mods Restricted License 1.0 (`LicenseRef-Oliver-Restricted-1.0`).
See [LICENSE](LICENSE) for the permitted personal use, free modpack inclusion
and other conditions. This is a proprietary licence.

Earlier MIT and CC BY-SA 4.0 grants remain intact for material already supplied
under those terms. [LICENSING.md](LICENSING.md) explains that boundary and links
the retained licence texts. Fonts and other third-party material keep their own
terms in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Build and test

Open this folder as a Gradle project in IntelliJ IDEA. Gradle itself requires a
JDK 25 runtime for the newest adapter, plus Python 3 for the universal audit;
the build selects Java 17, 21, or 25 for each Minecraft target.

On Windows, use `gradlew.bat checkAdapters`; on macOS or Linux, use
`./gradlew checkAdapters`. This compiles and tests all advertised adapters
and checks the bundle-audit guard without packaging a JAR.
Replace `checkAdapters` with `auditUniversalJar` to
build the universal download and audit its metadata, nested hashes, resources,
bytecode, and deterministic ZIP layout. Set `-Pmetrakron.python=<command>` if
Python 3 is not available as the platform's normal `python` or `python3`
command. The result is written to
`build/libs/metrakron-fabric-universal-1.2.1.jar`.

To regenerate the runtime animation, install Pillow and run
`python tools/import_logo_animation.py --frames-dir <lossless-metrakron-logo-frames>`.
The source is the 209-frame, 24-fps marketing sequence; the runtime retains its
174-frame, 20-fps loop. After compilation, the actual desktop panel can be checked
under its helper memory limit without opening a window:

```text
java -Xms16m -Xmx128m -XX:+UseSerialGC -Djava.awt.headless=true -cp "versions/1.20.1/build/classes/java/client;src/client/resources" tools/VerifyLogoRendering.java build/reports/logo-memory-check
```

Use `:` instead of `;` as the classpath separator on macOS and Linux. The tool
checks every animation frame and renders the desktop panel with three stones
and all fonts, saving sample preview images under the specified report folder.

The headless check does not exercise Windows Direct3D or other desktop graphics
pipelines. With a desktop session available, this additional check paints the
actual panel to an off-screen accelerated surface for two animation loops. It
creates no window and does not interact with Minecraft:

```text
javac --release 17 -encoding UTF-8 -cp versions/1.20.1/build/classes/java/client -d build/graphics-probe tools/VerifyDesktopGraphics.java
java -Xms16m -Xmx128m -XX:+UseSerialGC -Dsun.java2d.uiScale=1 -cp "build/graphics-probe;versions/1.20.1/build/classes/java/client;src/client/resources" VerifyDesktopGraphics --require-accelerated
```

Run the compiled check with the same Java runtime used to launch Minecraft when
investigating a platform-specific graphics failure. Omit `--require-accelerated`
to allow a software-only surface; the output states which path was exercised.

Disposable nested-bundle launch checks are available as
`:smoke1201:runClient`, `:smoke12111:runClient`, and `:smoke262:runClient`.
They use isolated folders under `build/smoke-runs` and do not alter normal
Minecraft or CurseForge instances. Each mirrors the full 12-candidate nested
layout while replacing only its selected adapter with a development-mapped copy
for the Loom client. These checks therefore exercise Loader selection as well
as startup, but complement rather than replace the strict audit of the
production-remapped universal JAR.

## Known compatibility edges

The runtime-tested path covers vanilla/Fabric startup, the first usable menu,
singleplayer world-list launches, vanilla's blocking world-data wait, intervening
screens, and the first playable world frames. Launcher Quick Play has automated
lifecycle/history tests and exact world-open hook checks against all 12 adapters;
in-game launcher validation is still needed. A mod with a completely custom
world-launch route may need a small compatibility hook.
