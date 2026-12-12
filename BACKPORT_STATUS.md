# Metal Shaders on Fabric 1.20.1

Development branch `backport/fabric-1.20.1`. The source baseline is GaelQuinta/minecraft-metal-shaders v2.0.1-alpha, commit `471a0eb0a39d0a0667df297e8c32388ac4ae83bd`. See the validation and feature records below before installing a build.

## Porting order

1. Resolve the official 1.20.1 client and mappings, Fabric Renderer API and Distant Horizons for this game version. Compile against the real classes.
2. Connect GLFW/Cocoa and the native Metal device, then adapt buffers, textures, upload and command ownership. Translate legacy projection/depth at the engine boundary.
3. Port Blaze3D draw dispatch, terrain, entity and GUI passes and frame ordering. Fit the upstream shader, resource reload and settings paths to those entry points.
4. Bind the 1.20.1 Distant Horizons render definition to the same targets and scene state. Exercise FRAPI and modded renderers against a supplied pack manifest.
5. Validate native symbols, shader and pipeline variants and production remapping on macOS ARM64. In-game tests require separate permission.

Full renderer integration is in progress. The remapped development artifact has passed offline checks. It has no client runtime verification yet.

## First checkpoint

- **Compile verified** — official mappings resolved and Loom generated the 1.20.1 source locally. The optional FPS HUD compiles and remaps separately. Its JAR contains only the HUD.
- **Compile verified** — the Java 17 API declarations for 314 original native entry points match the pinned C/Objective-C definitions and produce JNI headers. The C/Objective-C wrappers compile in the same translation unit as each implementation on macOS. Actual macOS compilation is pending.
- **Implemented but unverified** — GLFW/Cocoa child view hosting and teardown, conversion from OpenGL clip depth, and DH 3.4.0 terrain buffers, vertex layout, camera-relative uniforms and indexed draw encoding. Full game and DH dispatch are pending.
- **Blocked** — full target Java compilation currently reaches missing RenderPearl interfaces in AtlasDouble, MetalDevice, MetalEncoder and MetalRenderPass. The release build still includes every main source. It has not produced a shader JAR.
- The upstream release JAR with SHA-256 `e0c7c14faba7249dfe902daecbc1507b6cb3ac1ec3b80fd9d6ae05cebfd69cb3` assembled 39 standalone shader source variants. This is a baseline, not a compilation of the target renderer.
- Scratch research in the existing Cloud workspace is under `/workspace/work`. It includes the SHA-1-verified game client and mappings, Loom-generated sources, the DH jar and selected decompilations. These files are excluded from the repository.

## GLFW, submission and Java 17 checkpoint

The GLFW constructor now creates a no-API window for Metal, retains Cocoa's existing GLFW input view, and attaches the original CAMetalLayer presentation backend. The framebuffer-size callback, VSync setting, swap point and shutdown use the real 1.20.1 methods. The frame limiter uses 1.20.1's GLFW clock. Native draws and uploads use the original command queue with ordered command/drawable retirement. The optional output-size path now uses GLFW physical framebuffer dimensions and the actual resize event. Startup, macOS display changes, XDR, mailbox pacing and visuals need hardware verification.

`:metal:verifyBackportCore` compiled the production JNI, Metal surface/submission and DH geometry classes against their target dependencies. Its tests passed on an actual Java 17 runtime and inspected twelve mapped mixin selectors/shadows/invokers, including checking that the capabilities return value is discarded. This check is intentionally separate from the complete mod build. Re-run locally with `/workspace/.mcopt-tools/gradle :metal:verifyBackportCore -PbackportJava17=/workspace/work/jdk17/bin/java`. There are now 321 JNI signatures including target-specific additions.

## Compilation pipeline

The workflow in `.github/workflows/backport-1.20.1.yml` builds JNI on a standard macos-15 runner after checking ARM64 and the SDK, inventories every JNI export, links the reference shader variants, tests a real Metal device if exposed, then attempts a complete mod build and production remap. Artifact upload requires a verified mod JAR. The Linux job checks preserved resources, headers, target bytecode, the optional HUD, and full Java compilation. Java 25 runs Loom and the reference shader dumper. Target classes and supported game runtime use Java 17.

Locally the reference shader task exited successfully and assembled 39 variants including DH opaque, water, fade and copy. The authored Metal shader fragments require their upstream prelude and slot defines. CI compiles the assembled variants separately. Native ARM64, shader compiler/linker and GPU results await a macOS run. The workflow has not been submitted or run remotely.

## Blaze3D framebuffer checkpoint

`MetalTargets`, `MetalAttachments`, and the mixins in `mcopt.metal.mixin.blaze` own real RGBA8/Depth32Float Metal textures behind the 1.20.1 integer attachment names. MainTarget allocation preserves vanilla's 854 × 480 fallback. Selectors cover create, resize, filters, framebuffer completeness, release, read/draw binding, viewport, color/depth masks and scissor clears. Equal-size depth copies use a Metal blit. Unequal sizes use nearest-sampled depth writes in a depth-only pipeline. The final `Minecraft.runTick` blit retains the source through the render-call queue and the GLFW swap. Outline/post-chain blits and sampled shader draws still need their own pipeline integration.

The Linux Java 17 checks pass with 35 mapped target selectors and 325 JNI signatures. Standalone macOS tests now cover masked scissored clears, typed pixel readback, equal/unequal depth copies, resize with in-flight work and DH buffer replacement. These GPU tests have compiled on Linux and await a Metal device.

## Distant Horizons atlas and checkpoint recovery

DH 3.4.0 for Fabric 1.20.1 (`2Y2KXD2Z`) is the integration target. `DhAtlas` implements its real tile upload interface with RGBA8 Metal storage, ordered buffer-to-texture copies, the DH repeat/nearest sampler and tile-limited filtered mip levels. DH controls tile order and re-uploads after resizing. The render thread may release completed upload pages while in-flight Metal work retains them. The previous 26.3 Vulkan-identification mixin, OpenGL fallback and pre-launch DH TOML edits were removed. The four original DH quality presets are retained in `shade/dh/ShadeDh.java`.

The atlas, geometry and uniform components compile against the pinned DH artifact with Java 17. Before enabling the integration, bind the native terrain passes to DH's render definition, supply actual frame/lightmap and atlas state, and implement its meta renderer, fog, fade, AA, debug and generic rendering contracts. The remaining Minecraft work starts with shader program/vertex dispatch, texture uploads and the original world/shadow/post frame ordering. Apple SDK compilation and rendering validation are pending. No Minecraft session has been run.

## First Apple Silicon CI results and native DH terrain

[Run 47854461990](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47854461990) built against macos-15. The SDK linked `libmcmetal.dylib` for ARM64, all 326 JNI exports matched the Java headers, and 39 upstream reference shader variants compiled and linked. The job log records the standalone Metal GPU test passing, including masked/scissored framebuffer readback, depth resampling and command/resource retirement. The complete Java compilation failed on the unresolved RenderPearl and modern game interfaces. Neither job produced an installable mod.

`DhTerrainRenderer` now implements DH 3.4's terrain-renderer interface. It consumes DH's exact camera and declared depth convention, live render settings, opaque/without-SSAO/transparent container lists and events. `DhTerrainPipelines` links the unmodified DH shader bodies and original blend state for RGBA8, RGBA16Float and RG11B10Float. `ShaderSources` and `DhShaderSources` expose the original assembly routines to the renderer and tests alike. Six assembled target terrain/water/fade/copy stage files match the pinned release's assembled stages byte for byte. The renderer still needs a registered complete render definition, the lightmap, active frame globals, composites and world lifecycle.

## Blaze3D texture upload and readback

`TextureUtil.prepareImage` and `GlStateManager` now connect ordinary game images to the native backend. `BlazeTexture` maintains texture names, mip storage and sampler settings across uploads. `TextureUploads` batches copies into non-overlapping, retained shared pages. The NativeImage and IntBuffer paths honor pixel row length, alignment and skipped rows/pixels. R, RG, RGB and RGBA input are supported, including opaque alpha for RGB storage. Synchronous image downloads retire the producing command before returning pixels. These hooks cover vanilla's common atlas, dynamic/lightmap and font upload APIs. Pack animation scheduling, framebuffer-as-texture sampler resolution and other mods' direct GL calls still have separate integration work.

Forty-six mixin method targets passed inspection against mapped 1.20.1 bytecode. CI also exercises a positioned, row-padded RGB subimage in a nonzero mip level on a real Metal texture.

## Java 17, labPBR and animation inputs

The original Java native-call facade and capture hooks compile on Java 17. The recorder now uses the retained native frame texture, dimensions and command encoder from the GLFW presentation path. Shader setting clamps preserve the original numeric bounds, signed zero and NaN behavior on Java 17. The post-Java-17 List/Thread calls used in terrain and LOD code were replaced with equivalent Java 17 calls.

The 1.20.1 labPBR hook reads actual SpriteLoader preparations and native ABGR pixel words. The atlas coordinates have no per-sprite padding in this version. The original per-sprite normal renormalization, material ID and emissive sentinel processing are retained. The foliage class map now looks up weighted 1.20.1 BakedModel quads, state render layers and actual sprite UV rectangles. Visual verification on resource packs and FRAPI renderer-specific quads is outstanding. The Linux checks pass for labPBR mip filtering and the SpriteLoader selector.

[Run 47856376720](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47856376720) compiled and linked the six target DH stages and 39 reference stages. Its Apple paravirtual Metal device created all six native terrain pipelines (opaque/water × three color formats), generated and read back DH atlas mips, and passed the cropped ordinary texture upload/readback test. The full game adapter is still blocked by Java compilation. These standalone results establish shader/link and GPU resource behavior; the complete scene, gameplay, NoodleBox 4 and M6 hardware remain untested.

## Shared Metal buffers on Fabric 1.20.1

[Run 47857316400](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47857316400) for `6c1e744` failed during full Java compilation. Its macOS job was cancelled. The preceding successful Apple shader and standalone GPU measurements are recorded above.

The native renderer, terrain, animation and shadow callers now use the project's own MTLBuffer allocation, slices and mapped views. The resource owner can retire allocations on either the original encoder or the GLFW frame submission queue. Sub-slices check boundaries with 64-bit arithmetic, shared uploads preserve the caller's byte position, and an outstanding mapping holds its storage across buffer closure. The Java 17 headless core suite passed, including 47 mapped mixin selectors. A new standalone Apple test exercises a heap-to-Metal upload, nested mapping and closure around a real GPU blit. The workflow selects native, shader-reference and GPU checks based on changed components, with the full mapped compile and release build still enabled.

The full production compile still fails on the higher-level rendering interfaces and newer Minecraft APIs. Program translation, vertex dispatch, game frame ordering and DH definition registration remain open. No remapped Metal Shaders JAR was produced.

## Blaze3D program compilation

The target now uses the project's original SPIRV-Cross MSL translation path with the 1.20.1 LWJGL ABI. Shaderc accepts the game's preprocessed GLSL with OpenGL uniform and interface semantics. The linker reflects typed uniforms, reconciles sampler and buffer slots across both stages, resolves attributes and matches varyings by name. The vertex output applies reversed Metal clip depth and the original target Y orientation. The compiler reads game and resource-pack stage bodies directly.

On Java 17, `:metal:verifyBlazePrograms` read the mapped game's own assets, expanded the actual Mojang includes and translated all 156 distinct stages used by all 61 core and 28 post-effect program definitions. This checks GLSL compilation, SPIR-V reflection and MSL generation. Runtime program binding and draw calls are the next integration step. The legacy pipeline still has unresolved creation and render-pass types.

[Run 47991341343](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47991341343) passed the changed shared-buffer/retirement GPU suite on an Apple paravirtual device. Unchanged Apple reference compilation was skipped. Both full game compilation and packaging remain red.

## Blaze3D uniform, vertex and draw dispatch

ShaderInstance and EffectInstance now reach the native shader compiler through GlStateManager. Program objects own the two Metal libraries, resolve named uniforms and attributes, and cache PSOs by vertex layout, render-target formats, mask, blending and topology. Uniform uploads account for Metal's vector and matrix padding, including mat3 columns. Ordinary images and framebuffer textures resolve the game's sampler unit and filtering policy. The original JNI draw and capture hooks encode the result.

The normal VertexBuffer and BufferUploader paths now supply native storage through their actual VAO, attribute, map/unmap, upload and indexed draw calls. This preserves the game's sequential quad and thick-line generators, explicit sorted indices and index-only translucent updates. Metal handles unsigned-short/int indices directly. Byte indices, unaligned offsets and genuine indexed triangle fans use converted indices. Replacing in-flight storage keeps prior commands valid. Depth comparison, depth write, cull, polygon offset, wireframe, blend state and the existing viewport/scissor/mask hooks feed each draw.

Java 17 validation passed for 105 mapped targets and all 89 game program definitions. A standalone GPU test draws an indexed textured quad using real compiled GLSL, nonsequential attribute locations, a mat3, sampler and a fragment multiplier. It checks color and reversed depth after deleting the submitted resources. Apple execution for this revision is pending. These dispatch paths still need the original shade-registry replacements and world passes. They do not establish complete terrain, shadow, post-effect or Distant Horizons rendering.

## Native texture ownership and scene attachments

The ordinary framebuffers now own the same concrete Metal textures, pixel formats and mip views used by the original renderer. HDR/post code can resolve a 1.20.1 RenderTarget framebuffer to its real color and depth resources. Texture/sampler closure uses command retirement, and animation residency accounting lives with the native allocation. The original Metal format values and 24-bit depth fallback are preserved. A mapped Java 17 run passed all 105 target selectors with these changes. The standalone GPU check now also creates and closes a real subrange mip view.

[Run 47993070678](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/47993070678) for `670f504` failed in full mapped Java compilation. Its macOS job was cancelled. The new indexed pixel-readback test still requires a completed Apple job. The latest full compiler inventory at that checkpoint contains 1,877 diagnostics. No remapped JAR or Minecraft launch.

## Cloud-to-local handover

Existing source work was frozen at `cd8d9719d2ac623287e7309d74df0ad7b48d0b8b`. It includes the draft shared submission observer and pass descriptor, mapped world, shadow, TAA and pre-hand resolve hooks, 1.20.1 lightmap access, and DH native far-fade and copy code. The compositor compiles in the standalone source subset. Complete game scene integration and DH definition registration remain open.

The frozen workspace generated 326 JNI signatures and passed the Java 17 headless suite for 106 mapped selectors and 89 shader program definitions (156 distinct stages). An uncapped full Java compile reported 1,438 diagnostics across 135 source files. CI for the frozen source is tracked in [run 48118712832](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/48118712832). The finished CI at the prior texture checkpoint passed its mapped adapter and fidelity steps then failed full Java compilation. Its Apple job was cancelled. No installable JAR has been verified and Minecraft has never been launched. [Run 48050259186](https://github.com/sunnysomething-code/minecraft-metal-shaders/actions/runs/48050259186)

[HANDOVER.md](HANDOVER.md) contains the compilation blockers by root cause, current subsystem state, local dependencies, exact reproduce commands, and the retained inventory of Cloud-only material.

## Local Apple M6 checkpoint

- **Implementation** — the four JNI wrappers with a local `bind` method now qualify the typed JNI factory. The deferred clear has one implementation. The scene device, encoder and transient allocations use the same Metal context and submission as the GLFW/Blaze3D backend. The scene pass, pipeline description, texture binding, and fence use project types. Wiring the original scene pipelines and HDR redirects into the 1.20.1 draw path remains in progress.
- **Compile verified** — Loom generated the mapped 1.20.1 sources. The JNI header build generated 326 signatures, the Java 17 suite checked 106 mapped selectors, and the optional FPS HUD built and remapped separately. The full mod compile reported **1,198 diagnostics across 124 files**, down from 1,438 across 135 at transfer. The largest remaining groups are world generation and LOD, the near terrain mesher and region traversal, then settings, fluid lighting and animation. A release build still requires the full source set to compile.
- **Standalone GPU verified on Apple M6** — the macOS SDK built the ARM64 dylib and the export check matched all 326 JNI symbols. Java 17 ran the indexed Blaze draw and color/reversed-depth readback, framebuffer and ordinary texture readbacks, mip views, shared and transient buffer retirement, DH atlas sampling, and six original DH terrain pipeline variants. The first run exposed a Metal address-space mismatch when the depth wrapper passed loose uniforms by reference. Inlining the shader body while retaining reflected names fixed it. The updated check also compiles the native Metal stage libraries for all 89 vanilla program definitions (156 distinct GLSL stages).
- **Shader fidelity** — all six assembled target DH stages match the checksum-verified v2.0.1-alpha reference byte for byte. The checked-in MSL, presets and translations match the upstream commit. The separate offline link of the 39 upstream reference and six target variants requires Xcode with its Metal Toolchain.
- **Minecraft runtime** — Loom's client run uses `metal/run/backport-fabric-1.20.1` with the local Java 17 when passed `-PbackportJava17`. Its task graph was dry-run only. First frame, disposable test world, full renderer, DH game lifecycle, NoodleBox 4, visual parity and performance testing are pending. No Metal Shaders mod JAR has been verified.

The local Temurin JDK 25 and 17 archives and Gradle cache are under ignored `.gradle` paths. For this checkout, use `.gradle/backport-jdks/25/Contents/Home` for `JAVA_HOME`, `.gradle/backport-jdks/17/Contents/Home/bin/java` for `BACKPORT_JAVA17`, and `.gradle/backport-gradle` for `GRADLE_USER_HOME`, each expanded from the checkout root. The local logs are in `.gradle/backport-local`.

## Mapped settings and scene inputs

The shader options and disabled-shader screens now use 1.20.1's scrollable widget list, including the existing page controls, presets, translations, reset actions and on/off switch. The scene uses mapped cloud options and day time, Fabric's current water sprites, the native atlas handle for shadows, the actual world projection and tick for temporal reprojection, and the 1.20.1 output attachments for postprocessing. The own mesher now calls the mapped liquid renderer and retains fractional per-corner water light during vertex emission. These scene and UI changes still require game verification.

The lightmap optimization alternates native storage on complete uploads while keeping the vanilla texture name and sampler. The Java 17 check covers its mapped upload hook, for **107 distinct mapped targets**. The M6 GPU suite also read back the old and new lightmap copies and a partial update. The Xcode 27.2 SDK built the ARM64 JNI library with all 326 exports. The original 39 assembled reference variants and the six target DH stages compiled as source libraries through the Metal runtime on the M6. The separate offline `metal` and `metallib` build still needs the Xcode Metal Toolchain.

The full mapped build now reports **1,044 diagnostics across 107 sources**. The next substantial work is the chunk-renderer and region traversal, model/quad emission, and generation/LOD APIs. The isolated client has downloaded the official game assets and has only had its launch task dry-run. A production JAR, a usable world frame, full DH integration and NoodleBox 4 testing are pending.

## Chunk snapshot and palette checkpoint

The terrain region adapter now reads 1.20.1's `RenderChunkRegion` snapshots. Palette prefill uses the chunk's copied section palette. The FRAPI cache path reads the same snapshot on a miss. The AO cache uses the target's view-blocking and light-blocking test, and the brightness cache preserves 1.20.1's emissive and block-light rules. The palette lookup uses a remapped mixin accessor instead of reflective class, field and record names. Fabric validated the access widener, and the Java 17 suite checked **113 distinct mapped targets**. The ARM64 JNI and standalone GPU suites passed again. The original MSL, presets and translations remain byte-identical to the pinned source.

The full mapped build reports **957 diagnostics across 100 sources**. The remaining terrain blocker is the lifecycle around `OwnMesher`, `OwnTerrain` and their mixins. The target compiles sections inside `ChunkRenderDispatcher.RenderChunk.RebuildTask` using `BufferBuilder.RenderedBuffer` and `RenderType` layers. The old `SectionCompiler` result, compact mesh upload and publication hooks still depend on the newer game. The next implementation needs to carry compact geometry, sorted translucent buffers, visibility and block entities through the target's actual compile, upload and section-release lifecycle. Separately, `LodNoise` and `LodNativeNoise` need 1.20.1's density-function evaluation and native parity checks.

## M6 offline shader verification

Xcode 27.2 with Metal Toolchain 27B47 (metalfe-32023.922.4) compiled all 39 previously verified reference variants and all six assembled target DH variants to AIR and linked each variant to its own metallib. A standalone Metal client opened all 45 linked libraries on the Apple M6, enumerated their exported functions and created each function by name. The compiler reported unused shared shader helpers in individual variants. No shader edits were required. The first sandboxed run could not write Clang's module cache. The run with cache access completed. These checks used the cached sources and did not launch Minecraft.

## 1.20.1 section lifecycle checkpoint

The interrupted work at 818 diagnostics is now integrated with the target's RebuildTask, RenderChunk and ChunkRenderDispatcher. The rebuild still uses vanilla's traversal, model hooks (including Indigo), fluid rendering, block entities and transparency sort. The worker captures finished BLOCK quads in reusable builders, preserving the two compact opaque buckets and per-layer occupancy. Both cutout types feed the original alpha-tested bucket in compact mode. The target's separate non-mipped sampler needs an in-game comparison. Index-only resorts update the native order. The original upload futures gate publication, global block entity changes and retirement of the previous mesh. Cancellation, origin reuse and dispatcher shutdown guard arena ownership. Drawing hooks run after the target's translucent resort scheduling. The newer standalone FRAPI tesselator is superseded by the installed renderer's actual rebuild route.

Offline Java 17 task `:metal:verifyBackportTerrain` passed for packed and chained writes, four-vertex reuse, retained verification batches, 32-to-28-byte layout conversion, short and integer sorts and resorts, 100 section visibility comparisons and dispatcher shutdown exclusion. Loom validated the access widener. The complete compile reports **534 errors in 61 sources** in the local terrain-buckets.log. The largest groups are world generation and far terrain, texture animation and resource APIs. No terrain lifecycle source has a remaining javac error. Full mixin transformation, actual worker cancellation races, the compact arena and draw path on GPU, visual parity, DH and NoodleBox remain unverified in-game. No client launch or full remapped JAR yet. The 45 linked shader variants are unchanged.

## Sprite animation and native mip copies

1.20.1 tickers interpolate in NativeImage and submit finished pixels during TextureAtlas.cycleAnimationFrames. The target now packs those uploads into reusable Metal scratch pages and groups copies by mip. It uses the original compute kernel on eligible GPUs, with the single-encoder blit path available before terrain initialization or for non-writable storage. Optional alternating storage replays the previous dirty rectangles from scratch. Idle ticks do not swap. External texture writes synchronize both copies. Residency follows the atlas and scratch allocations. The verification flags compare complete mip readbacks against the CPU tick updates. The newer game's animation-state and UBO drawing hooks have been replaced at the point where 1.20.1 provides the pixels.

The dedicated Java 17 `:metal:verifyBackportAtlas` task passed on Apple M6. It created the compact terrain library and native pipelines with exact-position and quad-record defines, ran the animation kernel and blit path with both storage modes, and compared three mip levels through six ticks including an idle tick and external writes. The periodic verification path passed too. This is a standalone GPU result. Resource reloads, live ticker ordering and in-game appearance still need verification. Updated dynamic light entity types, XDR screen access, dimension time and volumetric light attachments. Full compile now reports **437 errors across 51 sources** (atlas-audit.log), including the separate built-in LOD generator. The client remains unlaunched.

## Mapped rendering, section storage and remaining inventory

The built-in far-terrain renderer now uses the mapped world pass, reversed projection, 1.20.1 fog ramp, atlas storage and actual CPU lightmap texel. Its texture lookup uses baked faces and unculled plant quads, ABGR sprite pixels and the target biome resolvers. Water fog, dimension haze, blob-shadow replacement, weather, model colours and entity culling use target hooks. The vignette optimization checks the effective blend after shader application. It must keep draws that can change destination alpha, even with zero RGB.

Section codecs wrap ChunkSerializer's block and biome codecs using the target registries. Block states use Name and Properties, including properties on default states. The random tick optimization starts after the original weather and lightning work. The dedicated Java 17 `:metal:verifyBackportPalette` check passed 22 synthetic block and biome palettes, including transitions to global IDs. Palette order, packed words and full unpacked contents matched 1.20.1. This did not exercise actual save files, registries or worlds. Loom validated the access widener.

Full offline compile inventory in pre-noise.log is **195 errors across six sources**. All are in the built-in LOD and generation subsystem. LodNativeNoise has 86, LodNoise 78, LodNoiseKernels 15, LodMaterialContextAccess 9, GenNoiseChunkMixin 4 and GenServerNoise 3. The newer batched density samplers, noise stacks and material contexts need a double-precision 1.20.1 evaluation path and native parity checks. This is separate from Distant Horizons. No production JAR, transformed client, Minecraft frame or modpack test yet. Mixin selectors outside the earlier core checks still need a full audit, including production remapping.

## 1.20.1 density graph and first full compilation

Full offline Java compilation succeeded with **zero errors**. The 1.20.1 generator now uses seeded density functions, strided double-precision array contexts, a worker-local graph of replaceable noise leaves, per-chunk aquifers, actual climate functions and surface rules with the sampled heights and slope. The optional server path wraps the router before NoiseChunk creates chunk-local caches. The float-only reference kernels cannot provide double-precision parity. The new ARM64 kernel uses paired double lanes, preserves octave order and disables contraction. The original float source remains available for comparison. The ARM64 library and all 324 currently used JNI signatures matched. The earlier count included five 26.x noise entry points replaced by three 1.20.1 calls.

The first standalone noise check needed the mapped registry bootstrap. With registry initialization it passed **380,700 bitwise comparisons** covering three seeds, sparse octaves, blended and horizontal noise, negative and near-border coordinates, odd grids and reordered batches on Java 17. No client or world was started. Entire tiles, surface materials, aquifers and modded generators still need integration tests. Loom built the first remapped development JAR, but reported six obsolete selectors. The existing artifact verifier also incorrectly expects the named access widener to stay byte-identical after intermediary remapping. Verification and a full selector audit are next. Do not install this intermediate build.

## First verified remapped development artifact

The full offline build, remap and Loom access widener validation passed. Java compilation has zero errors and the incubating vector module warning. The new Java 17 `:metal:verifyProductionTargets` task reads the packaged mixins and the actual intermediary 1.20.1 bytecode. It passed 535 checks across 108 targets in 17 configurations after correcting the startup fade, cache initialization, POI, view distance and dynamic light hooks. The additional audit found a stale worker class with inherited onStart, and a volumetric-light call site absent in 1.20.1. Volumetric light now runs at the end of LevelRenderer.renderLevel before the world resolve in GameRenderer, including when the hand is hidden. This test checks selectors, members and instruction matches. Actual mixin application, local capture and ordering remain runtime checks.

`python3 tools/backport/verify-artifacts.py --jar metal/build/libs/metal-2.0.1-alpha+mc1.20.1.dev.jar` passed. All 46 access rules were compared through the official, named and intermediary namespaces. The ARM64 binary, 324 JNI exports, metadata, Java 17 class versions, nested LWJGL libraries, packaged resources and licenses passed. SHA-256 at this milestone was `70a147457d21c7835e81e88946b2edb7618bdfb165b10d273aaf7076160bd75c`. Authored Metal resources, language files and profile resources have no diff from the source baseline. No repeated shader sweep.

Engineering estimates including runtime validation are build and remap 95%, native submission 85%, terrain 75%, world shading 55%, integrated DH 35% and NoodleBox validation 0%. Next check the no-GL startup path and shaded program dispatch. The mod has not run inside Minecraft. The optional DH renderer still needs a complete registered render definition. No pack or user profile was opened.

## OpenGL-free startup and ordinary HDR rendering

Resumed from `ac21ad6` with the interrupted edits intact. The no-API window now reports the Metal device and actual backend texture limit, bypasses the GL proxy allocation, answers framebuffer binding queries and avoids probing GL debug callbacks or ARB timer queries. Vanilla's optional GL timer is unavailable on this backend. Native Metal diagnostics remain separate. GUI bitwise color logic uses framebuffer fetch on RGBA8. Screenshot and depth downloads now recognize framebuffer names, including BGR output and reversed depth.

The frame update runs before the world clear. Ordinary draws borrow ShadePost's active HDR color texture while retaining the original main depth and LDR sampler name. The redirect ends before tone mapping. Program variants preserve the original post, GUI and hand destinations. The hand shader tag is scoped around renderItemInHand. Mapped entity, block and particle programs use their actual 1.20.1 position, lightmap, fog and color uniforms. The dynamic light patch accepts inlined texel reads and filtered samples. DH composite output now takes the handle matching the active attachment format. DH registration and full world integration still need work.

### Local verification on Apple M6

- Full offline build and remap passed with **zero Java errors** and one incubating vector module warning. The production bytecode audit passed **565 checks on 112 mixin targets**. Actual injection and class loading remain unverified.
- `:metal:verifyBackportWorld` ran standalone on Java 17 with the client runtime libraries. It linked 11 lit pipelines with dynamic lights plus a standard HDR conversion for both RGBA16Float and RG11B10Float, and linked the lit hand variant. It used the game's vertex format declarations. The first test incorrectly used the JSON attribute list and then an incorrect hardcoded short format. The final check uses the production format conversion. The test also corrected a texture-unit selection in the screenshot fixture.
- GPU readback passed for an indexed textured draw, RGBA16Float world color and clear against the packed look, LDR preservation, OR_REVERSE selection highlighting, RGBA and BGR screenshots and reversed depth. The standalone test supplies a packed look. Live scene globals, entity shadows, post processing, resource reload and visual fidelity still need client testing. The previously linked 45 shader variants were unchanged and were not rebuilt.
- Numbered copies of stale generated classes and resources appeared in the original build tree and caused duplicate remapper inputs. Copies were preserved in ignored local storage. The JAR task filters numbered copies and the artifact check rejects any that make it through. Final build used a fresh ignored output directory under `.gradle/backport-local/metal-build.nosync` via the local `isolated-output.init.gradle`. The verified remapped JAR was staged at `metal/build/libs/metal-2.0.1-alpha+mc1.20.1.dev.jar`. SHA-256 is `c68f86db2962ba2ebeddd437e93b8edc5793af76127bb77dfbb314f2e46db9a6`. The native binary and headers matched the original build, all 324 JNI exports and 46 remapped access rules passed, and the archive passed resource, license and class checks.

### Isolated client preflight

The runtime classpath initially lacked dev-launch-injector and fabric-log4j-util. Resolving the runtime configuration populated the cache. A second, offline inspection passed with no missing paths, the local ARM64 Java 17, Fabric Loader 0.19.5, Fabric API 0.92.13, both shader libraries and the first-thread flag. Loom applies its internal run directory at execution time. It resolves to `metal/run/backport-fabric-1.20.1`. All 3,577 unique asset files matched the sizes in the cached 1.20.1 index. No extra DH, Iris or Sodium mod is on this initial classpath.

**No Minecraft launch yet.** Await initial approval. First use the isolated client with default indie settings and collect startup, mixin, resource and first-frame diagnostics at the title screen. Continue into a disposable world only within the approved scope. Do not access the existing NoodleBox installation or personal saves. No in-game performance or appearance claims.

Rough estimates including runtime validation are build and remap 95%, native submission and startup 85%, terrain 75%, shading 65%, DH 35% and NoodleBox validation 0%. The next milestone is a controlled first launch and verification of live render ordering. Keep Astra High for first-frame rendering integration. Sol High becomes useful once the remaining fixes follow established patterns.
