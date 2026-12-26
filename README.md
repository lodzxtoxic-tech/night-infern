# NIGHT INFERNO Base Finder 0.1.0 (Minecraft 26.3, Fabric)
STATUS: source only. NOT compiled or tested.

## Build without a PC toolchain (GitHub)
1. Make a GitHub repo and upload everything in this folder, including .github.
2. Actions tab > build > Run workflow. Download the "jar" artifact.
## Build on PC
Install JDK 25, then run `gradlew.bat build`. Jar: build/libs/ (not the -sources one).

## Install
Fabric Loader 0.20.1+ and Fabric API 0.170.0+26.3; put the jar in mods/.

## Use
Right Shift opens the menu. Toggle keys are unbound: set them in Options > Controls (Miscellaneous).
Friends: add names to "friends" in config/nightinferno.json.
Works only in your own singleplayer world, or one you host to LAN.
Sees only loaded chunks, so real range is limited by render distance.

## Not included yet
RGB picker, transparency slider, 2D tracers, profiles, search bar, ancient debris, neon GUI styling.
