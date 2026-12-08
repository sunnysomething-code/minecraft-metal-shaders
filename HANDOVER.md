# Metal Shaders Fabric 1.20.1 handover

Development moved from Cloud to Codex on an Apple Silicon M6 Mac mini on 9 December 2026, Brisbane time. Work on `backport/fabric-1.20.1` in the `sunnysomething-code/minecraft-metal-shaders` fork. The frozen source checkpoint is `cd8d9719d2ac623287e7309d74df0ad7b48d0b8b`. This handover and the status update follow it as documentation. The source baseline is GaelQuinta Metal Shaders v2.0.1-alpha at `471a0eb0a39d0a0667df297e8c32388ac4ae83bd`. The Cloud worktree's unrelated `work` branch was the already-published fork `main` revision `0e44a74`. The Cloud mcopt research checkout was a clean shallow clone at `7b1d0fb49b4aa03f0a8ebd31a42f93c5fa1cbc6c`.

- [Backport branch](https://github.com/sunnysomething-code/minecraft-metal-shaders/tree/backport/fabric-1.20.1)
- [Frozen implementation checkpoint](https://github.com/sunnysomething-code/minecraft-metal-shaders/commit/cd8d9719d2ac623287e7309d74df0ad7b48d0b8b)
- [Pinned Metal Shaders release](https://github.com/GaelQuinta/minecraft-metal-shaders/releases/tag/v2.0.1-alpha)
- [Research-only mcopt checkout reference](https://github.com/noahdunnagan/mcopt/tree/7b1d0fb49b4aa03f0a8ebd31a42f93c5fa1cbc6c)

## Status at transfer

| Subsystem | Implementation and validation |
| --- | --- |
| Build and JNI | Loom pins Minecraft 1.20.1 with Mojang mappings and emits Java 17 classes. `tools/backport/bindings.py` resolves the original typed C/Objective-C calls and builds the JNI adapters. The Java 17 suite and header generation passed at the final source checkpoint with 326 signatures. Apple CI has built the ARM64 dylib and validated its JNI exports at prior checkpoints. |
| Window and submission | GLFW Cocoa integration hosts a `CAMetalLayer` in a child view. `MetalBackend`, `MetalSurface` and `blaze/MetalSubmission` own frame presentation and ordered drawable/resource retirement. The frozen change moves the original scene encoder towards this same queue through a frame observer. Confirm ownership between it and the legacy `MetalDevice`, which still initializes a context. Shared-buffer retirement passed earlier on a CI Metal device. |
| Resources | Concrete `MetalBuffer`, `MetalBufferSlice`, `MetalTexture`, mip views, formats and samplers replace the corresponding RenderPearl resources. Blaze3D integer names resolve to Metal framebuffers and ordinary images. Attachment clears, masks, scissor, depth resampling, pixel-store layout, nonzero-mip texture uploads and readback have standalone GPU coverage. The newly shared texture/view allocation still needs an Apple run. |
| Blaze3D programs and vertices | `SpirvStage`, `BlazeShaderLayout`, `BlazeProgram` and `BlazeVertices` connect `ShaderInstance`, `EffectInstance`, `VertexBuffer` and `BufferUploader` through their mapped GL-facing methods. The Java 17 headless checks translated all 156 distinct game GLSL stages used by 61 core and 28 post-effect programs and verified 106 mapped selectors from the compilation subset. The new indexed color/depth GPU test awaits execution. Reload behavior and unhandled direct GL entry points remain open. |
| Upstream scene | The checkpoint adapts camera, reverse depth projection, sky/fog/night vision, End flash, shadow callbacks, TAA target routing and pre-hand resolve hooks. These edits record the intended 1.20.1 order but remain outside a passing full compile. The original shader registry, HDR pass redirects, blend/attachment variants and scene resources still need end-to-end integration. |
| Distant Horizons | DH 3.4.0 Fabric 1.20.1, Modrinth version `2Y2KXD2Z`. Real terrain interfaces exist for geometry, uniforms, atlas and opaque/translucent GPU draws. Prior Apple CI created all six terrain PSOs and read back DH atlas mips. `DhCompositor` now compiles in the headless subset and contains the original far-fade and LDR/HDR copy stages, resize/unload paths and exact depth reconstruction. It still needs a registered render definition, frame callbacks, lightmap routing and Metal pixel proof. |
| Materials and settings | Ported CPU labPBR atlas preparation and material mip filtering, foliage inputs, Java 17 clamps and frame recording. Existing MSL, shader presets and translation files match the pinned baseline byte for byte. The settings UI, FRAPI inputs and live visual parity still require work. |

The full compile reported **1,438 diagnostics in 135 Java source files** on the frozen source. This count includes cascading failures. There is no verified remapped Metal Shaders mod JAR. Minecraft has never been launched for this backport. Scene appearance, NoodleBox 4 compatibility and behavior on the M6 are unverified. The optional `fpshud` JAR is a separate mod.

## Full Java compilation blockers

| Root cause | Representative failures and where to resume |
| --- | --- |
| Removed RenderPearl API | `MetalDevice`, `MetalEncoder`, `MetalTransientMemory`, `MetalRenderPass`, `MetalPipeline`, `PassDelegate`, `AtlasDouble`, `AnimCopy` and `AnimOnePass` still reference device info, frontend/command encoders, render passes, pipeline descriptions, bind-group layouts, fences or the transient allocator. The frozen source also contains two `MetalEncoder.flushClear(MetalTexture)` declarations. First consolidate the methods and migrate the actual state and lifetime semantics to native-owned types. Audit the new frame observer and remove the second device allocation when the remaining callers migrate. |
| JNI factory name collisions | Java resolves a class's local `bind` method before its statically imported JNI factory. That produces wrong-signature errors in `ShadeNative`, `ShadowNative`, `DynLightNative`, `WaterNative` and similar wrappers. Qualify the factory calls and rerun generated-header and export checks if the declarations change. Audit the smaller set of stale native handle signatures separately. |
| Modern renderer and world-state classes | `SectionRenderDispatcher`, `SectionCompiler`, `RenderSectionRegion`, `ChunkSectionLayer`, `SectionMesh`, `LevelExtractor`, extracted camera/player state and modern fog APIs are absent. Adapt `OwnTerrain`, `OwnBlockRenderer`, `OwnMesher`, `OwnRegion`, shadows, LOD rendering and related mixins to the actual 1.20.1 `ChunkRenderDispatcher`, render layers, `BufferBuilder.RenderedBuffer`, camera and immediate traversal. Verify mixins outside the headless subset against mapped bytecode before marking them ported. |
| Models, textures, lighting and UI | Modern model parts, quad emitters, animation state, texture handles, color and light helpers, GUI widget signatures and block/biome methods differ. Representative symbols include `BlockStateModelPart`, `QuadInstance`, `AnimationState`, `ARGB`, `LightCoordsUtil`, and newer `isSolidRender` and `coldEnoughToSnow` signatures. Port against 1.20.1 model, sprite, block and Fabric Renderer APIs. Relevant files include `ShadeSettingsScreen`, `ShadeFluidLight`, the animated atlases and the renderer's entity/FRAPI hooks. |
| Generation, storage and LOD engine | `LodNoise` had 91 diagnostics and `LodNativeNoise` had 86. The newer density-function package, `DensitySampler`, `DensityVolume`, `DensityBuffer`, noise stack, chunk statuses, section layout, palette visibility and IO call sites need their real 1.20.1 equivalents. Keep CPU/native worldgen parity as its own validation track. |
| Java, signatures and mapped selectors | Java 25-era conveniences addressed earlier include `Math.clamp`, list/thread APIs and FFM. Check remaining JDK incubator-vector use against the actual Java 17 runtime. Re-evaluate `@Override`, type mismatches, field annotations, and runtime mixin selectors after resolving missing parents. The currently red `compileJava` does not validate every production mixin. |

Largest remaining compiler groups by file also include `OwnBlockRenderer` (90), `OwnMesher` (76), `MetalDevice` (43), `OwnRegion` (41), `OwnTerrain` (40), `LodColors` (39), `MetalRenderPass` (36), and `ShadeSettingsScreen` and `ShadeNative` (32 each). Use the exact compile below to regenerate diagnostics, including the source locations after further edits.

## Architectural decisions and target findings

- Keep upstream Objective-C, C, MSL, settings, presets and defaults. Adapt game and mod inputs around them. The release Gradle task compiles the entire production source set. The small source set in `compileBackportCore` exists for standalone checks only.
- Use Cocoa/Metal and the original native encoder. Do conventional GL to reversed `[0,1]` depth conversion at the boundary. Apply one Y flip for target orientation and preserve the corresponding winding. Shaderc uses the original preprocessed Blaze3D shader bodies and OpenGL GLSL semantics. SPIRV-Cross generates native MSL with attribute and varying locations reconciled by name. Vertex streams occupy slots 27–30. Preserve the upstream uniform binding contracts when installing shade replacements.
- Keep vanilla 1.20.1's sequential quad/thick-line index generators, sortable explicit indices and index-only translucent updates. Native buffer backing can be replaced without invalidating earlier draws. Direct GL calls outside the covered Blaze3D methods require explicit integration, including texture and blend state from other mods.
- In mapped 1.20.1, `GameRenderer.renderLevel` computes the actual projection and calls `LevelRenderer.renderLevel`. The latter sets fog, clears, draws sky, switches to terrain fog, then renders solid/cutout and later translucent, weather and clouds. The hand's depth clear happens after the call returns. This creates a deterministic resolve point before the hand and GUI. Preserve shadow preparation before packing uniforms, encode shadow draws before sky/terrain, finish world compositing before hand depth clear, then draw the hand and GUI to the output target. Audit each clear, viewport, transient target and resize across that interval.
- DH 3.4 has no Metal enum. The definition can truthfully identify itself using the API's `UNKNOWN` value and a Metal name. Validate DH's selection behavior before registering the complete definition. The earlier Vulkan identification and forced GL/config fallback were removed. DH's API requires meta, terrain, SSAO, fog, far fade, AA, debug, vanilla fade, test triangle, generic renderer, atlas and buffer factory contracts. Its actual `RenderParam` also exposes exact camera offsets, lightmap, target level and precomputed inverse projection. Use the 1.20.1 `LightTexture` dynamic texture and handle DH's separate lightmap upload/set lifecycle where applicable. In DH 3.4 the native API's `ILightMapWrapper` is a marker and its existing implementation's upload path goes straight to GL. `LightTextureAccess` gives the port the actual game texture and brightness input. DH's far fade is 0.5 to 0.9 of its far clip distance, and its separate opaque and deferred translucent paths need the same scene target and world lifecycle. The implementation records a level identity for compositor attachment teardown. World load/unload and reload wiring, target/depth sharing, native lightmaps, complete renderer registration and remaining effects are pending.
- Earlier Apple checks used an Apple paravirtual Metal device. CI builds with JDK 25 and runs standalone checks on JDK 17. A cancelled job supplies no GPU evidence. The native and shader parity suites already passed earlier and can be run selectively after affected changes.

## Local dependencies and exact commands

Install an ARM64 Temurin JDK 25 for Gradle, an ARM64 Java 17 runtime for validation, Python 3, Git and full Xcode with the macOS SDK and Metal toolchain. The checked-in wrapper pins Gradle 9.5.1. The native target requires macOS 15 or newer. Loom resolves official Minecraft 1.20.1, Fabric Loader 0.19.5, Fabric API 0.92.13+1.20.1 and the DH compile dependency. LWJGL core uses Minecraft's 3.3.1 ABI. The production JAR packages the matching shaderc and SPIRV-Cross modules and their ARM64 libraries. GitHub CLI with access to your fork is optional for CI inspection. Mod and pack JARs are unnecessary for these headless commands.

From the checkout root on the Mac, using Bash or Zsh:

```sh
git fetch origin
git switch backport/fabric-1.20.1
git pull --ff-only
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
export PATH="$JAVA_HOME/bin:$PATH"
export BACKPORT_JAVA17="$(/usr/libexec/java_home -v 17)/bin/java"
test "$(uname -m)" = arm64
java -version
"$BACKPORT_JAVA17" -version
xcrun --sdk macosx --show-sdk-path
xcrun --sdk macosx metal --version
./gradlew :metal:genSources
./gradlew :metal:compileBindingHeaders :metal:verifyBackportCore :metal:verifyBlazePrograms :fpshud:build \
  "-PbackportJava17=$BACKPORT_JAVA17"
```

On a fresh clone with only the remote branch, use `git switch --track origin/backport/fabric-1.20.1`. If Xcode lacks the Metal toolchain, install it with `xcodebuild -downloadComponent MetalToolchain`.

Regenerate the complete compiler inventory:

```sh
backport_tmp="$(mktemp -d)"
cat >"$backport_tmp/all-errors.init.gradle" <<'GRADLE'
allprojects {
    tasks.withType(JavaCompile).configureEach {
        options.compilerArgs.addAll(['-Xmaxerrs', '10000'])
    }
}
GRADLE
./gradlew :metal:compileJava -I "$backport_tmp/all-errors.init.gradle" \
  >"$backport_tmp/compile-java.log" 2>&1
```

Headless native verification and original shader fidelity:

```sh
./gradlew :metal:compileNative
python3 tools/backport/verify-artifacts.py
./gradlew :metal:verifyBackportGpu "-PbackportJava17=$BACKPORT_JAVA17"
bash tools/backport/shader-sources.sh "$backport_tmp/shaders"
bash tools/backport/compile-shaders.sh "$backport_tmp/shaders/metal" "$backport_tmp/shaders/compiled"
./gradlew :metal:verifyBackportShaders "-PbackportJava17=$BACKPORT_JAVA17" \
  "-PbackportShaderReference=$backport_tmp/shaders/metal"
bash tools/backport/compile-shaders.sh metal/build/backport/dh-shaders "$backport_tmp/shaders/target-compiled"
git diff --exit-code 471a0eb0a39d0a0667df297e8c32388ac4ae83bd HEAD -- \
  ':(glob)metal/src/main/resources/**/*.metal' metal/src/main/resources/mcopt/profiles metal/src/main/resources/mcopt/shade/lang
```

Once full Java compiles, use the full remapping and artifact checks:

```sh
./gradlew :metal:build :metal:remapJar
python3 tools/backport/verify-artifacts.py --jar "metal/build/libs/metal-2.0.1-alpha+mc1.20.1.dev.jar"
gh run list --branch backport/fabric-1.20.1 --limit 5
```

The workflow checks exactly one distributable in `metal/build/libs` and verifies the native payload and intermediary mixin class. If a local script changes the archive basename, pass the single non-dev, non-sources JAR printed by `ls metal/build/libs`. `GH_TOKEN`, signing keys and game credentials are unnecessary for local build and testing. Game launches require the user's permission.

## Cloud-only research and how to recover it

| Cloud location | Contents and local recovery |
| --- | --- |
| `/workspace/work/mc-src`, `mc-client.jar`, `mc-client_mappings.txt`, `1.20.1.json`, `versions.json` | Mapped game source, official artifacts and metadata. Regenerate from Loom with `./gradlew :metal:genSources`. The named game and sources JARs are beneath `.gradle/loom-cache/minecraftMaven` and/or Gradle's Loom cache. Use the official metadata for pristine game files. |
| `/workspace/work/dh-3.4.0.jar`, `dh-src`, `dh-more`, `dh-composite`, `dh-gl.txt`, `dh-indices.txt`, `dh-vbo.txt` | DH API and internal renderer investigation. The original pinned binary is recoverable through the Gradle dependency. Use `jar tf`, `javap -c -p` or CFR on locally extracted classes. Read `AbstractDhApiRenderDefinition`, `RenderParam`, `GlDhMetaRenderer`, `GlDhFarFadeShader`, `GlDhCopyShader`, `LightMapWrapper` and the vertex buffer wrappers. The conclusions used by this port are summarized above and embodied in `compat/dh`. |
| `/workspace/work/upstream-2.0.1.jar`, `ci-shaders`, `shaderdump`, `bindings` | Downloaded reference release, generated MSL and JNI output. The exact release SHA-256 is `e0c7c14faba7249dfe902daecbc1507b6cb3ac1ec3b80fd9d6ae05cebfd69cb3`. The checked-in build and scripts regenerate it and its derived artifacts. |
| `/workspace/work/handover-validation.log`, `vertex-full.log`, `full-port-errors.log`, assorted CI/GPU logs | Cloud compiler output and prior measurements. The current inventory and reproduction command are above. Historical remote results are linked in [BACKPORT_STATUS.md](BACKPORT_STATUS.md). |
| `/workspace/work/mcopt`, `/workspace/.mcopt-tools`, `/workspace/work/jdk17`, `glsl-check`, scratch migration scripts | A clean public upstream checkout, Linux JDK/Gradle caches, compiler probes and one-off scripts used to produce tracked code. The public commit reference, versions and supported commands are listed above. Tracked production bindings and checks supersede the scratch scripts. |
| Cloud attachment `Pasted text.txt` | Original requirements. Keep the supplied attachment with the Codex conversation. Preserve the upstream visual effects, resources, settings and optimizations, target Fabric 1.20.1 and Java 17 on Apple Silicon, complete DH support, keep play client-side, and wait for permission before launching Minecraft. |

Existing architecture, effect and compatibility research lives in `docs/research`, `docs/dev`, `docs/shader-bible.md`, and [BACKPORT_STATUS.md](BACKPORT_STATUS.md). Game sources, game binaries, dependency downloads, full machine logs and caches were kept outside version control.

## Recommended first milestone on the Mac

Make the complete original world frame compile against native-owned Java interfaces. Start with JNI factory qualification, the duplicate encoder method, and the shared queue/device, transient allocator, encoder and pipeline contracts. Run the existing indexed Blaze GPU readback and texture-view coverage on the M6 early to catch backend issues independently. Port the world and shadow hooks and connect original stage replacements and HDR redirection through the normal Blaze3D entry points. A milestone is complete when full mapped Java compiles, the standalone round trip proves scene color/depth and ordering, and macOS emits and verifies the remapped JAR. Then register the complete DH definition and exercise opaque, transparent, fade and composite paths across world switches, resize and reload, including both real lightmaps and the HDR route. Visual parity still requires separately authorized in-game validation.

## Relevant CI evidence

- Earlier ARM64 native compilation, original MSL linkage, Java 17 DH shader parity, six native DH terrain PSOs and framebuffer, image and DH atlas readback passed on an Apple paravirtual device. [Run 47856376720](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47856376720)
- The shared-buffer retirement GPU test passed. A later run at the shader translation checkpoint also passed its standalone GPU step. Those revisions still failed the full build. [Run 47991341343](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47991341343) · [Run 47992156911](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47992156911)
- `670f504` and `295cae5` failed full mapped Java and their Apple jobs were cancelled. This leaves the new indexed draw and mip-view GPU assertions without an Apple result at transfer. [Run 47993070678](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47993070678) · [Run 48050259186](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/48050259186)
- The push of the frozen implementation triggered CI. Check its job steps for the new indexed-draw and mip-view coverage. [Run 48118712832](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/48118712832)
