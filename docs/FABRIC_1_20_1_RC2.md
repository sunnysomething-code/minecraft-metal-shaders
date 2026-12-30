# RC2 investigation • 30 December

RC1 remains the released baseline. No RC2 binary approved. Only the isolated instances ran. Personal installation, logs, recordings and cached terrain were read-only. No server connection. All scene locations and raw diagnostics remain private.

## Personal evidence and run 176

* In the 08:49:49 recording, the overhead pattern at 3–6 s resembles the one visible with the overlay around 35 s. Sampled cached columns included 43 Chipped big soul lanterns with black stained glass panes directly above. An isolated lantern and pane reproduced a small blue, dark-framed suspended object in daylight and darkness without a contraption. This explains a plausible source of the pattern. Neither the cache nor a video proves the identity of every dot or whether additional hanging details should be visible. Do not cull these blocks.
* At 35 s DH identifies a client-only world without server DH support. Render Loader and LOD Builder show 12 and 31 pending. At about 55 s they show zero pending, with finished counts up by 316 and 75. The interval includes client work. It cannot establish server latency, upload time or when the initial request began.
* The 08:56:52 clip shows shafts changing across aligned tree trunks during lateral movement around 4–5 s. Backlit parallel logs at sunset gave bright broad bands in the isolated world. Three fixed poses, six consecutive frames each, had a 99th percentile red-channel change of 2/255 in the central 1380 × 565 region. A moving-camera defect remains possible.
* The 08:58:01 clip retains warm local lighting and coloured surfaces at night. The installed renderer and adapters matched RC1. Observed output was SDR at 1080p, Balanced at 75% internal. A saved preset alone does not identify the active configuration. The upstream look includes a luminance-dependent rod response with default strength 0.55. On an isolated green wool patch the mean RGB was 21/64/8 by day and 17/30/23 at night. A temporary zero rod response gave 13/34/8. Restoring the default returned 17/30/23 at both 75% and native. Purple under moonlight was 11/9/30 and under a torch 84/32/77. No grading changes justified by this test alone.
* Post-join model warnings included Hybrid Aquatic bottle variants and a Supplementaries sign loader fallback. The bottle error also occurs on the separate OpenGL stack. No post-join Metal command failure was identified. Successful personal connections do not resolve the historical LWJGL abort.

## Isolated workload

Java 17 and the RC1 memory profile. Same disposable forest overlook, 1920 × 1080, 8 chunks, DH 3.4.0 medium at 64, clear fixed time, VSync off. No API validation. No frame timing during teleportation or loading. External device counters include other processes.

177 used separate diagnostic GPU timers. At the settled view, cloud shadow, march, resolve and dome together cost about 0.6 ms, light shafts about 0.35 ms, near shadow and tint about 0.42 ms combined. These partial timings exclude other render work and overlap is possible. After the initial 8.49 s camera transition, geometry quiet took another 2.90 s. Switching to the 96 preset at 120 FPS went from 195 draws and 4.47 M vertices to 398 and 8.89 M. The probe recorded 2,144 uploads and 6.95 s until geometry quiet. Returning to 64 uncapped recorded 1,215 uploads and 5.70 s. These are separate transitions with different workloads.

178 loaded Mellow 3.5 with Iris 1.7.6, Sodium 0.5.13 and Indium 1.0.36. DH reported generic rendering unsupported on Mac and dereferenced a null shader in GlGenericObjectRenderer.preRender. No steady DH sample. The guard saved and exited at idle.

## Stationary comparison • runs 180 and 181

179 showed continued world generation with upload bursts. Excluded two aborted samples and one aborted warmup. Both comparison instances started from independent copies of the same closed 179 world with a byte-compared DH database. Used PRE_EXISTING_ONLY during timing to isolate rendering from further world generation. 180 disabled only the unsupported Mac DH generic-object path in the OpenGL copy. Its shader pack loaded, the probe observed stable nonempty DH render lists and the screenshot showed distant terrain. No numeric GL queue or vertex counts available. The Metal probe reported 195 draws, 4,483,148 vertices and an empty near queue. Those counts are not directly comparable to GL list lengths.

Each row measures 40 seconds after readiness and ten seconds of warmup. Open means the unlimited setting. The cap is requested FPS. The 1% low is the reciprocal of the mean of the slowest 1% of frame intervals. CPU uses 100% per core. GPU utilisation and IOReport Energy Model estimates include all processes. Power uses duration-weighted GPU energy deltas entirely inside the sample. No reliable GPU junction temperature, system watts or measured DRAM traffic available. The thermal state reported by the Metal probe is a pressure classification. Do not infer temperature from it. The isolated GL probe supplied no Metal lifecycle counters. Its guard journal, process exit, world save, activity samples and raw intervals are independently checked.

| Stack | Cap | FPS | 1% low | p50 / p95 / p99 / max ms | CPU % | GPU % | GPU W | Peak footprint MiB |
|---|---|---:|---:|---|---:|---:|---:|---:|
| Mellow 3.5 | Open | 227.07 | 107.31 | 4.168 / 7.542 / 8.587 / 15.521 | 133.7 | 98.3 | 9.83 | 4844 |
| Mellow 3.5 | 120 | 109.70 | 77.04 | 9.037 / 10.893 / 11.244 / 20.200 | 103.2 | 55.8 | 5.07 | 4992 |
| Metal 75% | Open | 198.77 | 121.10 | 4.983 / 7.413 / 7.996 / 9.589 | 98.9 | 100.0 | 15.02 | 4746 |
| Metal 75% | 120 | 120.00 | 96.23 | 8.338 / 9.983 / 10.276 / 10.784 | 61.1 | 62.9 | 9.25 | 4725 |
| Metal native | Open | 159.35 | 107.13 | 6.237 / 8.518 / 9.062 / 10.448 | 76.6 | 100.0 | 16.03 | 4817 |
| Metal native | 120 | 120.00 | 95.29 | 8.325 / 10.103 / 10.315 / 10.952 | 61.1 | 75.3 | 12.27 | 4803 |

GPU demand falls with the cap and rises with pixel count. Uncapped, the Metal 75% to native change adds about 1.24 ms per frame and the process CPU cost remains roughly 5 ms of aggregate thread time per frame. Device energy per frame is about 43 mJ on Mellow, 76 mJ on Metal 75% and 101 mJ on Metal native. These are workload observations. Clouds, atmospheric rendering, shadowing and grading visibly differ. The cap measures demand and pacing, with no change to shipped frame limits or quality. All four Metal windows stayed below 16.67 ms per frame and thermal pressure peaked at nominal. No memory guard warnings, swap unchanged. Further samples are needed for small differences.

## DH candidate dh183

Runs 182 and 183 compare RC1 and dh183 over 100 traced submissions each. The private far fade changed from load to dontCare. The shader writes all channels with a fullscreen triangle and has no discard, blending or depth test. The subsequent copy and vanilla fade still read the underlying scene. At 1440 × 810 the avoided logical load is 4,665,600 bytes per frame. Physical DRAM traffic depends on tiling, compression and caching. The projected texture coordinates remove one FP32 varying per DH vertex. The original vertex storage, normals, UV precision and interpolation, coverage and texture gradients are preserved.

The standalone Metal readback compares the production projection and UV function to RC1, including flipped axes, 6 faces, 2 projection cases and 5 gradient scales. All 1,966,080 pixels matched for UVs, gradients and trilinear results on the M6 with validation. Reproduce from the repository root with the client stopped and a healthy guard preflight.

```sh
xcrun clang -O1 -Wall -Wextra -fobjc-arc -framework Foundation -framework Metal tools/backport/checks/dh-face-readback.m -o .gradle/backport-local/launch.nosync/rc2/face-check
MTL_DEBUG_LAYER=1 .gradle/backport-local/launch.nosync/rc2/face-check
```

The paired traces averaged 6.868 ms and 6.849 ms per submission with instrumentation. The small difference and variable encoder boundaries prevent a reliable speedup claim. Settled captures showed intact distant terrain. No quality setting was changed. The remapped test renderer had SHA-256 `686362b10fbf86785a40c8a7be88dbdbd9e538140c888955e57eebd1ccf3c7c4`. It passed 867 bytecode checks, six DH pipelines, the atlas mip readback and existing native checks.

Across the three run 176 pans, compensating for yaw reduced central image differences compared with the unregistered frames. Adjacent p99 red-channel deltas after compensation were 16, 16 and 22 of 255. The control for the first pan without compensation was 95. Geometry edges and motion remain confounders. Test lateral translation separately.

## Untraced controls after recovery

Each row is a separate 40-second window. Same schedule in both processes, 75% uncapped, native uncapped, native capped. Both used the same disposable copy, with a small difference in active DH geometry across sessions (under 0.1%). Compare with the earlier Mellow test cautiously. It ran in a different time window, with different effects and no generic DH objects. The first run encountered heavier system compression. No guard warnings, normal thermal state and no swap growth.

| Run | Internal | Cap | FPS | 1% low | p50 / p95 / p99 / max ms | CPU % | GPU % | GPU W | Peak footprint MiB |
|---|---|---|---:|---:|---|---:|---:|---:|---:|
| RC1 185 | 75% | Open | 185.16 | 102.17 | 5.270 / 7.757 / 8.961 / 15.953 | 98.1 | 99.7 | 14.07 | 4845 |
| RC1 185 | Native | Open | 150.08 | 92.87 | 6.538 / 9.139 / 10.051 / 22.397 | 90.9 | 92.5 | 15.12 | 4948 |
| RC1 185 | Native | 120 | 120.00 | 94.45 | 8.303 / 10.226 / 10.529 / 10.755 | 76.1 | 85.8 | 12.42 | 4945 |
| dh183 184 | 75% | Open | 184.86 | 100.02 | 5.298 / 8.092 / 9.164 / 15.334 | 105.7 | 99.2 | 13.58 | 4730 |
| dh183 184 | Native | Open | 150.14 | 87.08 | 6.523 / 9.455 / 10.445 / 22.696 | 93.6 | 99.7 | 14.86 | 4827 |
| dh183 184 | Native | 120 | 120.00 | 90.65 | 8.316 / 10.394 / 10.788 / 13.495 | 79.6 | 83.7 | 12.25 | 4822 |

Relative to the fresh RC1 control, average FPS changed by −0.16% at 75% and +0.04% at native. Native 1% low fell 6.2% in this pair. Native GPU power estimates changed −1.7% open and −1.4% capped. This does not establish an efficiency improvement. Native average was 33.9% below the earlier Mellow result. Pressure stayed normal but peak compressor occupancy was 3,788 MiB in 184 and 2,558 MiB in 185. Estimated device power is not a thermal measurement. Cached startup in 184 needed 4.95 s for the near queue to drain after an 8.48 s camera transition, and 8.20 s total following the transition, including settling. For 185 the corresponding times were 4.20, 8.50 and 7.45 s. Neither represents a network download. Native MetalFX upscaling would require changing input resolution and cannot explain the native cost.

## Sideways camera test and night controls • 186

Tracked the centres of five log faces 11.5 blocks away over six consecutive frames. At 0.35 blocks per frame the red-channel means on one backlit face were 72, 73, 74, 76, 77, 78 at 75% and 72, 73, 74, 77, 78, 78 at native. With shaft strength temporarily at zero the same samples stayed at 9. With 50% strength they ranged from 26 to 29. No global flash or scale-dependent jump on that path. In the faster 0.65-block step series the same face fell from 75 to 38 in the final step near an occlusion boundary. This warrants closer inspection before classifying the reported motion as intended or defective.

Colour and camera → Night blue tint sets the original Purkinje gain. Default 100%, 50%, then 0% yielded green wool patch RGB 17/30/23, 15/32/15 and 13/34/8. Saturation at 120% with default tint changed that sample to 15/30/22. Both resets matched the original nine patch means. Lowering tint retains night colour without changing saturation everywhere. Preserve upstream defaults. The personal log recorded SDR, 1.0 EDR headroom. It had no newer modification since the first review. The historical native abort still lacks a Java caller.

## Cached terrain timing and the foliage adapter

Run 187 recorded about 104 ms vertex and 20 ms index upload time summed across the 64 to 96 switch. Geometry quiet took 7.353 s, plus 3.149 s of settling. DH preparation summed to 30.67 worker-seconds including 13.53 worker-seconds inside the column mesh builder. Sums across threads are not wall time. 3,557 of 3,719 sampled render loader stacks during the separate profiled switch sequence included getAndBuildRenderData. The expensive work includes preparing neighbouring sections, resolving biome tints and constructing vertical faces. Section bounds could reject only 21,548 of 4,316,812 opaque vertices at the base camera. Finer 2,048-vertex batches projected 189,348 rejected vertices at the cost of raising draws from 98 to 126 and additional work on upload. No culling changes.

The HUD compatibility adapter targets only VanillaBackport 1.2.2 and the exact disposable cache instruction sequence. It leaves the null-world branch, biome-specific rules, original tint function and input position unchanged. It stores no new colour data. Offline bytecode verification covered an unmatched method, repeated application, stack verification and the original override call. Three custom dry foliage rules loaded and the runtime reported application on a DH worker. A resource reload settled with distant geometry visible. No unsupported replacement of the mod JAR.

Two separate 27-second JFR profiles recorded 954 versus zero allocation samples for the one-use cache in getAverageDryFoliageColor on DH render loader threads. Sampled weight there was 3,177.8 versus 0 MiB. These are estimates of temporary allocations and cannot be interpreted as retained heap or steady-state memory savings. Non-JFR 64 → 96 → 64 geometry quiet times were 7.353 / 4.853 s before and 7.251 / 4.800 s after. The profiled expansion itself took longer after the change. No reliable loading speedup established. These tests used existing terrain and did not measure network transfer or new terrain generation.

## DH opaque fragment work • 189 and 190

Matched native 1920 × 1080 encoder traces, 1,400 submissions per client ending 150 before shutdown. Identify the DH pass by its clear with depth directly before the private fullscreen far fade. Both views settled at 195 indexed DH draws, 4,483,744 vs 4,485,624 vertices. Neither trace is an FPS benchmark.

| GPU interval | Median before / after, µs | p90 before / after, µs |
|---|---:|---:|
| Vertex | 993.90 / 982.20 | 1066.57 / 1056.08 |
| Fragment | 1035.30 / 824.35 | 1109.28 / 881.26 |

The median fragment interval fell 20.4%. The three successive thirds measured 1034, 1037, 1036 µs before and 825, 827, 822 µs after. GPU stages can overlap. Do not add these intervals or extrapolate the percentage to whole frames.

The new opaque variant uses the original shader without a discard only when every vertex lies beyond the same side of the square enclosing the 1.5× fade radius, plus a block for the 0.01 offset and precision. The interpolated position stays in that half-space. There the dither cannot reject a fragment, since the largest threshold is 15/16 + 0.001. All other draws keep the original fade, including water, wireframe and curved terrain. No geometry sorting, reduced distance or temporal changes. The measured result is consistent with earlier hidden-surface removal. We did not measure individual rejection counts or DRAM bandwidth.

Checked unsigned high coordinates, nonzero buffer position, fade margins and replacement bounds. All three formats compiled on the M6 with the three terrain variants. Matched settled captures show the same terrain and horizon. Time-varying clouds, particles and small differences in active mesh counts preclude claiming identical gameplay frames. Guard peak for 190 was 5,034 MiB, zero warnings and a saved world.

## Clean gameplay measurements • 191

Same schedule as 185, no encoder trace or Metal validation. Three 40 s windows. Each settled view had 195 DH draws. Only the native open sample included background updates, with 64 uploads in both 185 and 191. The latter gained four vertices. Initial readiness took 11.698 s including 8.498 s of camera movement and 3.200 s until settled. This cached scene was already largely available by the end of the transition.

| Internal | Cap | FPS | 1% low | p50 / p95 / p99 / max ms | CPU % | GPU % | GPU W | Peak footprint MiB |
|---|---|---:|---:|---|---:|---:|---:|---:|
| 75% | Open | 204.80 | 118.79 | 4.815 / 7.246 / 7.957 / 15.447 | 103.9 | 95.0 | 14.86 | 5033 |
| Native | Open | 165.10 | 107.18 | 5.988 / 8.340 / 8.848 / 15.076 | 101.7 | 100.0 | 16.02 | 4912 |
| Native | 120 | 120.00 | 93.69 | 8.314 / 10.097 / 10.341 / 19.431 | 71.4 | 75.2 | 11.81 | 4886 |

Against RC1 run 181 the open averages rose 3.0% and 3.6% respectively. Against 185 the differences were +10.6% and +10.0%. Different compression and clocks can influence these single windows. Native capped estimated GPU power was 3.7% below 181 and 4.9% below 185, with one 19.431 ms outlier. Native open power was essentially unchanged from 181. No consistent improvement in 1% lows across controls. Averages remain 9.8% and 27.3% below Mellow 180, which omitted the unsupported DH generic-object pass. No temperature in degrees was available. Thermal state stayed nominal. Guard peak compression 2,095 MiB, swap unchanged at 221 MiB, no warnings. All dimensions saved.

Tested renderer SHA-256 `2523575729163eb750e3357b7faa7fa8a02c287d99ee92db48602e03e8b00018`, HUD `532b6adef1d203b07b48e01278d29d938dfbcbdcb4826d89d2212cbc38df0f63`. Axiom and maps unchanged. No release approval or final package.

## 180 Hz frame budget

Reprocessed the original untraced 40 s samples with `frame_report.py --pacing`. Each low uses the reciprocal of the mean duration of the slowest rounded-up fraction. The 0.1% figures depend on just 5–10 frames per window. Percentiles use the same zero-based floor index as the probe. Strict decimal thresholds differ slightly from exact refresh periods. An exact 120 FPS interval exceeds 8.33 ms. The probe samples the return from GameRenderer.render before swap and limiter waits. These are rendered intervals and cannot establish how many unique frames reached the panel.

| Open 1080p output | 0.1% low FPS | p99.9 ms | >5.56 ms | >6.94 ms | >8.33 ms | >16.67 ms |
|---|---:|---:|---:|---:|---:|---:|
| Mellow 180 | 82.12 | 10.142 | 14.68% | 8.64% | 1.49% | 0.00% |
| RC1 181 75% | 109.93 | 8.762 | 14.48% | 9.37% | 0.26% | 0.00% |
| RC1 181 native | 100.18 | 9.745 | 87.28% | 15.52% | 7.50% | 0.00% |
| RC2 191 75% | 101.32 | 8.855 | 12.94% | 7.98% | 0.40% | 0.00% |
| RC2 191 native | 86.63 | 9.543 | 86.45% | 13.52% | 5.12% | 0.00% |

The slowest 5% at 75% in 191 averaged 7.69 ms, followed by 2.44 ms. Native showed 8.71 then 3.73 ms. Many slow intervals were 50 ms apart. To separate client work from queue waits, 192 restored the optional per-frame logging at MetalSurface.swap with the zero-based encoder index. A separate 20 s slice at each scale included 400 ticks. At 75% the tick averaged 2.53 ms including 1.22 ms for texture ticking. Average in-flight waits shortened from 4.21 ms on ordinary frames to 1.50 ms on tick frames. End-of-submit intervals were 5.19 versus 5.21 ms. Native showed 6.41 versus 6.52 ms. Only 20 of 193 and 21 of 156 slowest post-submit intervals contained a tick. The slowest 75% interval coincided with a collection. The largest native interval (18.58 ms) did not. Preserve separate pre-swap, submission and display metrics. No throughput comparison from this instrumented run.
