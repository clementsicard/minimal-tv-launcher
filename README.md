# Minimal TV Launcher

A minimalist, Apple TV (tvOS)-inspired launcher for built-in Android TV and Google TV sets.

## What It Includes

- **Apple TV (tvOS) Visual Language**
  - Dynamic **Top Shelf** hero that smoothly shifts its ambient glow and spotlight artwork to match the focused input or app (draw-phase animated backdrop with zero Dock/Apps recomposition).
  - Translucent floating glass **Top Dock** for your live favorite inputs with GPU-composited focus lift and specular glass rims.
  - Four ambient appearance presets: *Dynamic Ambient*, *Obsidian Night*, *Midnight Aurora*, and *Warm Graphite*.
- **Favorite Inputs Designed by Device**
  - Auto-discovers physical TV HDMI / AV inputs via Android's `TvInputManager`, reads live HDMI connection state (*Connected*, *Standby*, *No Signal*), and reads HDMI-CEC device names when exposed by your TV.
  - Abstracts away raw `HDMI 1/2/3/4` labels on the Home screen and defaults to showing only **Live Connected Inputs** (toggleable in Settings), with **Apple TV** and **Game Consoles** prioritized first.
  - 12 custom-drawn 4K vector device cards: **Apple TV (`tv`)**, **Xbox**, **PlayStation 5**, **Nintendo Switch**, **Game Console**, **Retro Console**, **Mac / PC**, **Streaming**, **TV Box (Cable/IPTV)**, **Blu-ray 4K**, **Audio / AVR**, and **External Device**.
  - Customize any input directly from the TV remote (hold **OK** or press **Menu** on any input card, or open **Inputs** in the top-right bar) to assign its device design, custom label, favorite visibility, and dock order.
- **Curated Minimalist Apps Row + All Apps Menu**
  - Shows a clean single-screen row (**YouTube**, **Stremio**, **Tuner**, **Netflix**, **Paramètres**) plus a compact **`☰`** menu button that opens the full **All Apps** grid.
  - Supports pinning additional apps to the Home row, hiding apps, and syncing system-wide recency via `UsageStatsManager`.

## Remote Controls

| Action | Behavior |
|---|---|
| **D-Pad** | Navigate Top Dock (Favorite Inputs), Recent Apps, and top-right pills |
| **OK / Select** | Switch to HDMI input or launch app |
| **Hold OK** or **Menu** | Customize focused input device, or open app actions (Pin / Remove / App Info) |
| **Back** | Close current sheet/overlay |

## Build the APK (No Android Studio Needed)

Builds a sideloadable R8-minified release APK inside Docker (`linux/amd64` with JDK 17 + Android SDK 35 + Gradle 8.11.1):

```bash
make build
```

Output: `dist/minimal-tv-launcher.apk`

## Install & Set as Default Launcher on Your TV

1. On your Android TV / Google TV, enable **Developer Options** (*Settings → System → About → tap Build 7 times*) and turn on **USB debugging** (or **Network debugging**).
2. Connect over your local network:
   ```bash
   adb connect <TV_IP_ADDRESS>:5555
   ```
3. Install the APK:
   ```bash
   make install
   ```
4. *(Optional, recommended)* Grant system-wide usage access so apps launched with hardware remote shortcut buttons also appear in **Recent Apps**:
   ```bash
   make grant-usage
   ```
5. Try it first by opening **Minimal TV** from your TV's app list. When ready to make it your default Home screen:
   ```bash
   make set-default
   ```
   *(On some Google TV models, pressing Home may still return to stock Google TV until you disable the stock launcher with `adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx` — you can always restore it with `adb shell pm enable com.google.android.apps.tv.launcherx` or `make restore-default`.)*
