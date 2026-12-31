# Metal Shaders for Fabric 1.20.1

This client-side release candidate targets the December 27 NoodleBox 4 inventory on Apple Silicon. Its native shader suite is built in. Keep the supplied licences and notices with the binaries. The renderer retains its original alpha development version in Fabric metadata. This bundle is for a separate profile while compatibility testing continues.

Read `PROFILE.md` for JVM settings and memory precautions, `READINESS.md` for the validation scope, `CHANGELOG.md` for recent fixes, `PARITY.md` for visual evidence and `COMPATIBILITY.md` for the mod inventory. `REVISION.txt` identifies the packaging checkpoint. Use `SHA256SUMS` to identify the binaries, since the development filenames can recur across builds. Previous performance results in `BENCHMARKS.md` describe specific test runs.

## RC2 preview on a 180 Hz display

In a separate test instance replace the renderer and all three adapters together. The filenames are unchanged from RC1. Start with Balanced, 75% internal scale, 8 near chunks and DH 64 at 1080p. Try VSync on with a 180 FPS limit for display cadence. The measured software-cap comparison used VSync off. Consistent 180 FPS during travel remains out of reach in some views. See RC2.md for details.

For more colour in dark scenes try **Colour and camera → Night blue tint** at 50%, or 0% to remove the rod response. 100% restores the upstream default. This is separate from overall saturation.

## Verify and prepare the renderer

The ready-to-copy local installation has the complete JAR directly under `renderer/`. Use that file and the three matching adapters for the combined pack. **Never put the file under `renderer/core/` into mods.** It contains remapped code without the external shader libraries.

The portable ZIP excludes third-party binary payloads. Extract it to a new directory. From that directory verify `shasum -a 256 -c SHA256SUMS`. If the complete renderer is absent, supply these four original Maven artifacts from org.lwjgl, version 3.3.1, in one directory. You can also point the script to the `org.lwjgl` directory under an existing Gradle modules cache.

* `lwjgl-shaderc-3.3.1.jar` and `lwjgl-shaderc-3.3.1-natives-macos-arm64.jar`
* `lwjgl-spvc-3.3.1.jar` and `lwjgl-spvc-3.3.1-natives-macos-arm64.jar`

Run the following from the extracted directory. Skip the Python command if the renderer is already assembled.

```sh
python3 -B tools/assemble_renderer.py "/path/to/local/libraries"
(cd renderer && shasum -a 256 -c SHA256SUMS)
```

The tool works offline and verifies the exact dependency and final JAR hashes. If assembly or verification fails, stop and check the library versions and extraction. A different compression implementation may produce a different hash. Use the verified local copy on the test Mac.

## Install in a separate instance

1. Create a new Minecraft 1.20.1 instance on macOS 15 or later. Select ARM64 Java 17 and Fabric Loader 0.19.5. Keep a separate game directory, saves and configuration.
2. Install Fabric API 0.92.13+1.20.1 from its publisher. Copy the renderer from `renderer/` to the new instance's `mods/` directory.
3. For distant terrain install Distant Horizons 3.4.0 for Fabric 1.20.1. The integration targets that version's Metal interfaces. Use the shader settings to select the DH preset. Balanced sets an effective 64-chunk LOD distance, independent of the larger distance displayed in the saved DH configuration.
4. For the tested NoodleBox combination start from separate copies. Use all three adapters below. Match the runtime hashes and resource priority in COMPATIBILITY.md. Set the per-instance Java 17 arguments in PROFILE.md before launching. Supply the mods yourself. The archive omits third-party mod JARs and resource packs.
5. Keep the original profile closed. Launch the new profile into a disposable single-player world. Check the client log for Metal initialization and the expected TAA and DH settings. After a teleport, let the first-person camera return and wait for section queues, distant terrain and exposure to settle. Reload resources with F3+T and check moving objects against their bases.
6. Start with the Balanced preset. The resolution control selects the internal world scale. The output control determines the image handed to the display. For a fixed one-to-one test use Native for both and verify the framebuffer size. Restart after changing a setting marked for restart.

## Renderer conflicts and optional adapters

Omit Sodium and Iris from the Metal instance. Indium and Sodium Extra depend on Sodium. The Fabric API supplies Indigo. Sodium Extra's additional options have no full equivalent. ImmediatelyFast 1.5.5+1.20.4 aborts on an OpenGL call during startup. Leave it out. The isolated configuration also holds back the Essential bootstrapper for offline testing. That hold is separate from the rendering conflicts. External Iris packs require their own OpenGL profile.

| Copy from adapters/ into mods/ | When to install |
|---|---|
| mcopt-metal-hud-0.1.0.jar | For the combined pack, including Create Better FPS 1.1.2, Ponder 1.0.91, owo-lib 0.11.2+1.20, Armor Model API 1.0.0+1.20.1, Moonlight 1.20-2.16.39, Custom Player Models 0.6.27a, HUD integrations and Axiom. Keeps Create's standard vertex path and buffer reset. |
| mcopt-metal-axiom-0.1.0.jar | With Axiom 6.1.5 and the HUD adapter. Supplies the native ImGui draw path. |
| mcopt-metal-maps-0.1.0.jar | With **both** Xaero's Minimap 26.6.0 and World Map 1.47.0. Supplies texture and map state handling and services shape queries during emergency saves. |

Keep Create, Flywheel, Copycats, Grand Teleport and Dynamic FPS installed in the combined pack. Flywheel uses its standard rendering path. Automated tests temporarily suspend Dynamic FPS idle limits in memory and disable voice chat in the isolated profile. Neither setting is a player installation requirement. Use a fresh map cache. Existing compressed caches, multiplayer, online services and every individual mod screen have not been tested.

## Diagnosing a native exit

Selected Blaze3D and DH 3.4.0 calls now raise an exception identifying the Java caller before an unsupported OpenGL operation. Other mods can still call LWJGL directly.

For a controlled local reproduction only, add `-Dmcopt.metal.traceGL=true` to the Java arguments. Check the launch log for the resolution trace message. When a new LWJGL OpenGL native resolves, the client writes its Java stack to `logs/mcopt-gl-<pid>.log` or standard error if the file cannot be opened. The file may never be created. Calls already bound or made through generic JNI pointers can escape detection. Keep the matching client log and macOS diagnostic report private. Remove the flag for normal play and timing. Leave Metal validation off for timing.

## Optional local overlays

Run the Python 3 scripts from the extracted folder against your own copies. Use new output paths. Neither generator rewrites its input. If a check reports an unexpected layout, keep the error and check the source version before proceeding.

```sh
python3 tools/prepare-low-fire.py "/path/to/Low Fire.zip" "zz-Low-Fire-JSON.zip"
python3 tools/prepare-copycats.py "/path/to/copycats-3.0.10+mc.1.20.1-fabric.jar" "copycats-advancements.zip"
```

**Low Fire (legacy profiles only)** — Skip both the original and the correction for the December 27 NoodleBox profile. Put the generated ZIP in `resourcepacks/` above the original Low Fire pack. Keep the original enabled. This converts eight trailing author and licence comments into valid JSON metadata and preserves the original model fields. Reload resources.

**Copycats** — Only for a disposable single-player world using Copycats 3.0.10 with the affected advancement data. Close the world first. Place the generated ZIP directly in `saves/<test-world>/datapacks/`. Reopen the world and check the log for loading errors. This optional data pack adjusts recipe discovery in that world. It preserves feature conditions and the recipe files. It is unnecessary for the renderer and cannot repair remote server data. To remove it, close the world and move that ZIP out of the data pack directory.

Keep these generated files local. Original third-party permissions apply. To roll back the client, select the previous profile and leave this test directory separate.
