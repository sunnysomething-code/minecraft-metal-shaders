# Fabric 1.20.1 on the M6 Mac mini

For RC2 motion see RC2.md, especially runs 215–219 and 230. Run 173 below covers the earlier RC1 configuration. The earlier OpenGL controls used a different pack.

## Historical baseline

Measured on 14 December 2026 with renderer revision 8c905f6, ARM64 Java 17, Fabric Loader 0.19.5, Fabric API 0.92.13 and a 6 GiB heap limit. These are local results from a controlled single-player scene. Keep the separate 1024×600 baseline in BACKPORT_STATUS.md for regression comparisons.

## 1920×1080 results

| Run | Renderer and scene | Near / DH chunks | Internal pixels | Seconds | Mean FPS | Median FPS | 1% low FPS | Frame ms, p50 / p95 / p99 / max |
|---|---|---|---|---:|---:|---:|---:|---|
| 63 | Metal, effects off | 12 / off | 1920×1080 | 40 | 1229.52 | 1244.04 | 535.14 | 0.804 / 0.869 / 1.757 / 5.852 |
| 60a | Balanced | 12 / off | 1728×972 | 40 | 264.98 | 268.87 | 180.45 | 3.719 / 4.829 / 5.326 / 6.463 |
| 60b | Balanced, Native | 12 / off | 1920×1080 | 40 | 247.69 | 252.06 | 172.52 | 3.967 / 5.009 / 5.617 / 6.515 |
| 64a | Balanced, DH Balanced | 12 / 64 | 1536×864 | 40 | 202.72 | 203.93 | 155.66 | 4.904 / 5.942 / 6.280 / 7.190 |
| 64b | Balanced, DH Performance | 16 / 32 | 1536×864 | 40 | 230.35 | 231.83 | 175.66 | 4.314 / 5.199 / 5.478 / 9.183 |
| 62a | Combined pack, Balanced | 12 / 64 | 1536×864 | 60 | 175.38 | 184.92 | 85.27 | 5.408 / 9.091 / 10.030 / 38.058 |
| 62b | Combined pack, Native | 12 / 64 | 1920×1080 | 40 | 148.55 | 155.52 | 88.70 | 6.430 / 10.150 / 10.538 / 20.117 |

| Run | JVM CPU | Device GPU | RSS MiB mean / peak | Metal allocations MiB start / end | FPS by successive frame-count quarters |
|---|---:|---:|---:|---:|---|
| 63 | 51.7% | 97.1% | 2893 / 2988 | 217 / 217 | 1227, 1233, 1229, 1229 |
| 60a | 40.4% | 100% | 2729 / 2798 | 570 / 570 | 266, 264, 265, 265 |
| 60b | 29.1% | 100% | 2881 / 2922 | 570 / 570 | 248, 249, 247, 247 |
| 64a | 45.0% | 94.7% | 3301 / 3383 | 783 / 783 | 203, 203, 203, 202 |
| 64b | 38.1% | 100% | 3276 / 3279 | 626 / 626 | 230, 230, 230, 231 |
| 62a | 106.7% | 99.7% | 3875 / 4515 | 1340 / 1364 | 167, 178, 179, 179 |
| 62b | 99.9% | 100% | 3634 / 4319 | 1401 / 1401 | 148, 148, 149, 149 |

## Conditions and limits

* Measured intervals between completed game renders using the remapped production client outside Loom. VSync and the FPS cap were off. The Metal drawable was 1920×1080 inside a 1600×900 window to avoid the macOS work-area limit. The probe checked the main render target throughout. Client throughput can exceed the monitor refresh rate. The Metal launcher used the cached LWJGL 3.3.2 libraries. Metal API validation and profiling were off.
* Separate disposable worlds, seed 1620201. First-person spectator at (24.5, 106.62, −88.5), yaw 170°, pitch 10°, clear daylight fixed at 2000, hidden HUD. The combined profile included all 12 copied packs, the Low Fire overlay and the optional Copycats data pack. Dynamic FPS stayed installed with idle limits suspended in memory. Grand Teleport stayed active. Modded generation changes the landscape. These results cannot isolate the overhead of a single mod or reproduce the historical Mellow figures.
* The shader preset remained Balanced. Auto reached 90% without DH and used a fixed 80% with DH 3.4.0. Native uses 100%. DH Performance also changes horizontal and vertical quality and maximum horizontal resolution. Both distance and LOD detail changed in 64b.
* Mean FPS is frame count over elapsed time. Median FPS is the reciprocal of the middle sorted interval. The 1% low uses the mean of the slowest 1% of frame times, rounded up in count. JVM CPU uses 100% per logical core. Sampled resident memory and device-wide GPU activity about once per second, excluding one second at each boundary. RSS and Metal allocations overlap in unified memory. Peak macOS thermal state sampled once per second was nominal in each measured Metal window. No sustained thermal limit can be inferred from these short trials.
* The 60-second pack run had six frames over 16.67 ms. The 40-second native pack run had two. No other listed Metal window had one. Resolution alone did not explain the pack's reduced 1% lows.

## Streaming and settling

Keep streaming separate from the FPS windows. Wait for the controller to finish, the first-person camera and player to match the requested pose, nearby chunks to arrive, section queues to drain, and visible geometry to remain stable for three seconds and 96 frames. Check exposure across three spaced readbacks. For timing, exclude significant upload activity and wait a further ten seconds. Reject drift during warmup or measurement.

Run 62's Grand Teleport flight took 8.49 s. Nearby work drained 0.15 s after landing. Visible geometry passed the stability gate after 3.40 s from landing, with 132 DH uploads after arrival. Reloading the packs took another 25.30 s through geometry readiness. In run 64a the cached scene drained nearby work at 0.50 s and reached geometry readiness at 6.80 s from pose acquisition. Changing both distances in 64b required 6.20 s for nearby work and 10.05 s for geometry readiness, with 1,148 DH buffer uploads. These checks describe rendered geometry and do not establish completion of all off-screen world generation.

## Disposable OpenGL comparison

The same 12-chunk scene, camera, world seed, time, Java heap and 1920×1080 framebuffer ran for 40 seconds per configuration. Sodium 0.5.13, Iris 1.7.6 and the game's LWJGL 3.3.1 libraries ran in separate profiles without the Metal renderer. The log confirmed the shader pack in run 66. The saved images show matching landmarks. With Sodium's section counters unavailable, the helper waited 15 seconds after pose acquisition, checked camera stability and exposure, then excluded a further 10 seconds of warmup. Thermal state was unavailable on this path.

| Run | OpenGL | Mean / median / 1% low FPS | Frame ms, p50 / p95 / p99 / max | CPU / device GPU | RSS MiB mean / peak | FPS by quarter |
|---|---|---|---|---|---|---|
| 69 | Shaders off | 815.27 / 827.84 / 421.87 | 1.208 / 1.371 / 2.253 / 4.977 | 68.0% / 98.6% | 2698 / 2698 | 815, 814, 818, 815 |
| 66 | Mellow 3.5 | 365.72 / 368.20 / 202.13 | 2.716 / 4.474 / 4.729 / 10.211 | 58.5% / 99.0% | 3958 / 3958 | 365, 366, 366, 366 |

Mellow and Metal Shaders render different effects. These comparisons describe the complete rendering configurations, including differences in window presentation. The historical 630, 230 and 153 FPS readings have no matched camera, timing window or resolution record and are excluded.

## Pack frame pacing

A separate 35-second Java Flight Recorder trace in run 67 matched render-thread samples to 6,274 frame intervals. Of the 313 intervals above the 95th percentile, 294 included a client tick. The 700 tick frames averaged 9.23 ms wall time and 4.79 ms CPU time. The other 5,574 averaged 5.12 ms and 1.10 ms respectively. Of the samples on slow frames, 199 were in buffer-to-texture transfers, ahead of 179 in command completion waits. The stacks led through animated sprite uploads. Sampling establishes where to investigate, without attributing all tick costs to sprite animation.

### Matched combined profile after batching animated uploads

Run 70 used renderer SHA-256 313adb9a4d0406789470b73f6c9abfeb8b00472740a337f3753ace77947700e2. The near / DH distance remained 12 / 64. At the start of 62a and 70a, both scenes had 195 DH draws and 4,406,064 vertices, with 572 and 571 visible near sections respectively. Run 70 excluded an 8.64 s flight, 3.30 s of post-landing settling, the 23.09 s reload through geometry readiness, exposure stabilisation and timing warmup.

| Run | Scale and duration | Mean / median / 1% low FPS | Frame ms, p50 / p95 / p99 / max | CPU / device GPU | RSS MiB mean / peak | Metal MiB start / end | FPS by quarter |
|---|---|---|---|---|---|---|---|
| 70a | Balanced 80%, 60 s | 186.57 / 189.65 / 104.05 | 5.273 / 8.200 / 8.700 / 28.558 | 105.4% / 99.9% | 4514 / 4872 | 1318 / 1326 | 187, 186, 187, 186 |
| 70b | Native, 40 s | 157.60 / 159.54 / 97.61 | 6.268 / 9.155 / 9.641 / 18.293 | 102.9% / 100% | 4372 / 4677 | 1355 / 1359 | 158, 158, 157, 158 |

Compared with 62a and 62b, mean FPS increased by 6.4% and 6.1%. The 1% lows rose by 22.0% and 10.0%. Two and one frames respectively exceeded 16.67 ms. Sampled peak thermal state stayed nominal. RSS was higher in the repeats. The new CPU snapshots occupy 512 KiB per standard scratch page, with larger pages for oversized sprites. JVM memory varies with allocation and collection. These paired windows do not establish causality for the entire difference.

### 20 December 2026 compatibility build

Renderer revision `1a833c0`, SHA-256 `59ba0c6262501c4149a05e0961fe0bc8985113d0bbe537de9f27348018b37662`. Run 89 used the combined isolated profile at 1920×1080 with Balanced, Epic, 12 ordinary chunks and 64 DH chunks. It used the same benchmark camera, time, 6 GiB Java heap limit, 10-second warm-up and pack selection as run 70. Grand Teleport took 8.50 seconds. Geometry passed its readiness check 6.05 seconds after landing. The pack reload took another 22.22 seconds through the geometry gate. Timing excluded these intervals. Metal validation and the GL observer were off.

| Run | Internal size | Seconds | Mean / median / 1% low FPS | Frame ms, p50 / p95 / p99 / max | CPU / device GPU | RSS MiB mean / peak | Metal MiB start / end | FPS by quarter |
|---|---|---:|---|---|---|---|---|---|
| 89a | 1536×864 | 60 | 170.97 / 174.44 / 95.85 | 5.733 / 8.624 / 9.613 / 19.351 | 103.4% / 99.9% | 2938 / 3151 | 1350 / 1350 | 172, 169, 171, 171 |
| 89b | 1920×1080 | 40 | 145.71 / 148.35 / 86.77 | 6.741 / 9.765 / 10.713 / 23.364 | 94.0% / 97.4% | 1893 / 1966 | 1388 / 1388 | 145, 146, 146, 146 |

Each window had two frames over 16.67 ms. The thermal state stayed nominal during sampling. Both runs began with 195 DH draws and 4,443,792 vertices. The first had no DH uploads and the second had 64, with a net change of four vertices. The device was busy throughout. Utilisation alone cannot separate game and desktop workloads.

Compared with run 70, mean FPS fell 8.4% at 80% scale and 7.5% at Native. The OS changed from macOS 27.2.1 to 27.3 and the LOD vertex count increased by 0.86%. System compression and swap were in use. Falling resident memory in run 89 does not demonstrate a reduction in allocations. These short windows cannot establish thermal equilibrium or exclude slow leaks.

### Same-session control

Run 90 used the archived run 83 renderer (`e9b7e256ea67e72fc67a02415d3a7b43fa3aee14cf4a9e85ac67dfd4a16b8b72`) and matching HUD adapter with the same camera, OS and Balanced configuration as 89a. A DH upload burst cancelled the first warm-up eight seconds in, before sampling began. The fresh 60-second window recorded 10,381 frames, 195 draws, 4,443,772 visible DH vertices and no DH uploads.

| Run | Internal size | Mean / median / 1% low FPS | Frame ms, p50 / p95 / p99 / max | CPU / device GPU | RSS MiB mean / peak | Metal MiB start / end | FPS by quarter |
|---|---|---|---|---|---|---|---|
| 90 | 1536×864 | 173.02 / 177.63 / 91.73 | 5.630 / 8.779 / 9.692 / 41.985 | 102.0% / 100% | 3293 / 3679 | 1286 / 1286 | 173, 174, 173, 172 |

Thermal state remained nominal. Four frames exceeded 16.67 ms. Run 89a averaged 1.2% below this control with a higher 1% low. Neither that small difference nor the single long frame in the control establishes a causal effect. Most of the difference from run 70 also occurs with the earlier renderer. This pair does not isolate the OS, desktop load, memory pressure or individual shader costs.

Use `python3 tools/backport/checks/pack/frame_report.py PATH/89.log PATH/90.log` in the source checkout with the local frame interval files and per-process activity CSVs beside their logs. The report checks frame counts, clocks, FPS calculations and device sample coverage. It reports a cancelled DH warm-up separately and rejects invalidated samples.

## December 27 combined pack memory comparison

Runs 123 and 124 used the updated pack, the same 6 GiB heap limit, 1920 × 1080 output, Grand Teleport, all selected packs, the Balanced DH distance and Metal API validation. Both runs exercised coordinate recycling. These are settled Metal device allocation samples in MiB. They include all renderer allocations. Compare only within this pair. The earlier steady-state frame benchmarks used a different profile with validation disabled.

| View | Per-mesh indices, 123 | Shared standard indices, 124 | Reduction |
|---|---:|---:|---:|
| Factory after pack reload | 1198.48 | 1105.11 | 93.37 |
| First Nether cave | 1863.84 | 1590.22 | 273.62 |
| First factory return | 1896.50 | 1622.88 | 273.62 |
| Factory after the End | 2022.61 | 1716.83 | 305.78 |

The first Nether view held 1,321 DH buffers in both runs. Each standard quad used to carry six private 32-bit indices. Run 124 verified their order before drawing from one shared prefix. Nonstandard uploads retain their original data. World activity produced small differences in vertex bytes. The two runs returned to 685 DH wrappers on rejoin. Measure upload cost and frame pacing separately before drawing speed conclusions.

## Updated December 27 pack at 1080p, run 125

Production Fabric, renderer 3e18c828, 131 mod JARs, 6 GiB heap, all selected resource packs, clear daylight at 2000, pose 24 105 -89 170 10. Balanced effects, 12 ordinary chunks and 64 effective DH chunks (saved radius 96). VSync off, 260 FPS limit, Metal validation and GL tracing off. Each 60 s sample follows camera and terrain readiness and a separate ten-second warmup.

| Scale | Frames | Mean / median / 1% low FPS | Frame ms p50 / p95 / p99 / max | >16.67 ms | CPU / GPU | RSS mean / peak MiB | Metal start / end MiB |
|---|---:|---|---|---:|---|---|---|
| Auto 1536×864 | 11383 | 189.72 / 192.96 / 108.15 | 5.182 / 7.872 / 8.468 / 17.469 | 1 | 94.3% / 73.2% | 5069 / 5404 | 1254 / 1246 |
| Native 1920×1080 | 9602 | 160.03 / 162.19 / 100.81 | 6.166 / 8.818 / 9.300 / 21.015 | 3 | 85.0% / 100.0% | 4384 / 4756 | 1287 / 1295 |

Thermal state peaked at nominal. Both windows began and ended at 195 DH draws and 4,489,132 vertices. Auto accumulated 64 background uploads, Native zero. Retain this distinction for comparisons. No claim of a speedup against different profiles, older versions or the forthcoming volumetric change.

For subsequent comparisons, keep the memory guard enabled across warmup, sampling and shutdown. Report kernel pressure, compressor size, swap and the process physical footprint alongside frame times and RSS. Never add heap, GPU and physical footprint together. A guarded interruption invalidates the sample. Do not run vmmap during a timed window. See [system diagnostics](FABRIC_1_20_1_MEMORY.md) for the separate validation-on investigation.

## Run 173 — Java 17 production memory configuration

December 29, renderer da22b88c, ModernFix on-demand models and G1 settings in the memory report. Same 1080p pose, eleven packs, Balanced, 12/64 distances, cap and VSync as 125. No Metal validation or GC tracing. Completed a reload before measuring. Both 60 s windows followed readiness and ten seconds of warmup. Raw intervals, sampler and guard checked by frame_report.py.

| Scale | Frames | Mean / median / 1% low FPS | Frame ms p50 / p95 / p99 / max | >16.67 ms | CPU / GPU | RSS mean / peak MiB | Metal start / end MiB |
|---|---:|---|---|---:|---|---|---|
| Auto 1536×864 | 11151 | 185.84 / 189.09 / 100.22 | 5.288 / 7.823 / 8.480 / 19.018 | 2 | 106.1% / 99.7% | 3691 / 4236 | 1242 / 1242 |
| Native 1920×1080 | 9462 | 157.70 / 159.83 / 100.50 | 6.256 / 8.755 / 9.261 / 17.780 | 1 | 98.8% / 100.0% | 3425 / 3444 | 1275 / 1275 |

Thermal peak nominal, process CPU in core equivalents (100% per core). Both windows held 574 visible sections and 195 DH draws at endpoints. 63 and 24 background DH uploads. Mean FPS fell 2.05% and 1.46% against 125. Low FPS fell 7.33% and 0.31%. Both pass the predefined pacing margins. GPU activity differed from 125, particularly Auto. These comparisons cover the complete configuration and cannot isolate the cost of any single change. No updated matched Mellow comparison.
