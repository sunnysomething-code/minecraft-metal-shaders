# RC2 personal testing preview

* On DH 3.4.0, let the chunk update worker wait briefly for work or its existing deadline. This avoids repeatedly hashing the same coordinates before DH can process them.
* Reduce direction-dependent light trails between backlit objects while retaining the original shafts and still-camera filter.
* Skip whole groups of back-facing opaque DH rectangles before vertex execution. Keep complex, curved and transparent geometry on the existing path.
* Prepare Tool Trims ranged models during resource loading with ModernFix dynamic resources. Let Jade 11.13.3+fabric create its tooltip font at the title screen.
* At high gameplay caps with VSync off, let the client tick use the available wait time before turning the camera and rendering. Keep the original tick rate and game logic.
* Let Xaero World Map calibrate uploads without waiting for every preceding world draw. Keep synchronous downloads for operations that need their pixels immediately.
* Preserve the DH near fade and reduce hidden opaque fragment work farther out. Confirmed the stepped boundary and resource retirement after reload.
* Clarify the existing night tint control and preserve the original default. Preserve the Chipped lantern geometry reproduced in the clockwork test.

See the [RC2 report](FABRIC_1_20_1_RC2.md) for the measurements and open visual and performance issues. Use the matching adapters and a new disposable profile. The RC1 testing archive remains separate.

# Changes since the December 14 test build

This development series targets Minecraft 1.20.1, Fabric Loader 0.19.5, ARM64 Java 17 and Apple Silicon. Install the renderer and matching adapters together in the isolated test profile.

* Release conductor fake-player advancement listeners when the integrated server stops. Active conductor behavior is unchanged. Five consecutive rail-world reopens retained one observed server each time.
* Select on-demand model loading with ModernFix for this pack. The 6 GiB Java 17 configuration passed four factory reloads and three reopens. See PROFILE.md.
* Correct the Wet darkening percentage base and verify the slider and reset in game.
* Separate third-party shader libraries from the portable archive. Local assembly verifies the original remapped JAR byte for byte.
* Submit large sprite atlas uploads in ordered batches so Metal can retire staging pages during resource loading. Retain packed mip rows and writable replacement storage.
* Drain temporary Cocoa objects on return from game rendering. This addresses severe process memory growth observed with Metal API validation enabled. Development tests now monitor macOS pressure and process footprint and request an orderly save on sustained warnings.
* Corrected camera-relative lighting and duplicate directional shading in Create. Restored per-batch light sampling for contraptions using Create Better FPS 1.1.2. Kept the standard Flywheel rendering path.
* Kept the 16-byte terrain vertex and added reclamation for unused exact coordinates. The dictionary supports 25,088 simultaneously owned custom coordinates.
* Matched near atmospheric haze to Distant Horizons coverage in the final shader. Corrected double darkening at partially transparent LOD water edges. Changed the square outer fade to a horizontal radius. A finite edge remains visible at altitude, especially with 32 chunks.
* Use DH surface depth when lighting mist and resolving light shafts. Match aerial sunlight transmission over near and distant wet surfaces.
* Reuse one Metal index buffer for standard DH quads while preserving custom index data. Reduced first Nether device allocations by about 274 MiB in the matched updated-pack test.
* Preserved radiant armor blending, Moonlight map mipmaps and image export. Added RGB float framebuffer transfers for Custom Player Models.
* Added a Metal stencil plane for the Catnip mask sequence in Ponder 1.0.91 and fixed the framebuffer copy that aborted when entering Create configuration. Added the corresponding owo-lib 0.11.2+1.20 blur input copy.
* Added scoped diagnostics for residual OpenGL calls in Blaze3D and DH 3.4.0. Unsupported paths can still fail. See the release checklist and parity report.
* Reuse successful shaderc stages for identical preprocessed shader source within the same renderer. Program linking, attribute bindings and resource ownership remain independent.
* Reduced initial vanilla chunk buffer storage from 27 to 13.57 MiB per pack when OwnMesher handles the three opaque and cutout layers. Kept normal buffer growth and translucent sorting.
* The compatibility adapter closes Porting Lib Models 2.3.13+1.20.1 readers after parsing, releases the previous owo-lib 0.11.2+1.20 blur target on reload and avoids repeated shader registration in the known Fabric Rendering 3.0.10+54550fb677 injection sequence.
* Close the readers used by Porting Lib OBJ Loader 2.3.13+1.20.1 and Trinkets 3.7.2 for JSON lookups. Shader history checks now allow detached client levels to be collected.
* Release Fabric Resource Loader 0.11.13+1252e76c77 lookup lists after the call while preserving nested requests. Updated the isolated compatibility checks for NoodleChecklist 0.3.2, No Resource Pack Warnings 1.3.1 and the Starry packs.

## RC2 development preview after RC1

* Skip the private far-fade attachment load. Interpolate only the two unwrapped texture axes for each DH face and preserve the derivatives used for mip selection.
* Enable opaque hidden-surface removal beyond the near fade where all mesh coordinates justify it. Preserve the original fade and translucent paths.
* Avoid allocating a disposable tint cache per VanillaBackport 1.2.2 dry foliage fallback with the matching HUD adapter.
* Clarify the night blue tint control in the settings help. Shader defaults remain unchanged.
* Keep the RC1 Java profile, memory safeguards and adapter dependencies. The development filenames are reused. Verify the hashes before replacing the four files in an isolated copy.
