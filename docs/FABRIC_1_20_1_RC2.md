# RC2 investigation • 30 December

RC1 remains the released baseline. The local RC2 preview requires a matching external verification record after extraction. Only the isolated instances ran. Personal installation, logs, recordings and cached terrain were read-only. No server connection. All scene locations and raw diagnostics remain private.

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

## Near fade and retirement • 193 and 194

Compared leaf188 and clip190 with identical HUD adapter, native resolution, 8 near chunks and DH 64. Each client completed four Grand Teleport transitions, two 32-block steps towards the ridge and a return. The settled near section counts matched at 280, 299, 356 and 280. Both recorded 195, 185, 198 and 195 DH draws. Vertex counts differed by up to 0.25%. Visual comparison showed continuous terrain through the near transition in the sampled poses. This was a sequence of settled views, not an every-frame moving comparison.

The 194 reload returned to 195 draws and 4,476,628 vertices in 9.763 s. One fewer near section was visible after reload, with no missing chunks, no queued builds and no visible gap. Device allocation was 1,231,224,832 bytes and pending and deferred counts were zero at both matching endpoints before readback. Further snapshots showed two in flight while completion advanced from 9,848 to 11,398. Deferred counts of 12 and 14 were associated with these active frames. Both worlds saved normally. 194 peaked at 5,935 MiB footprint and 3,131 MiB compressor, zero swap and no warnings.

## Where the 180 cap loses time • 195

Enabled the original GPU timing recorder on the 1.20.1 presentation path. The diagnostic used 17-second slices beginning one second after each settled screenshot. Timestamp slots for 14,572 submissions were exported without overflow. Metal returned zero for every sampled displayed time. Handler arrivals can measure callback delivery only. Keep comparisons to GPU command completion separate from both display refresh and the clean GameRenderer benchmark.

At 75% uncapped, the 1% low was 118.36 at submission and 169.11 at GPU completion. No completion interval in that slice exceeded 7 ms. At the 180 cap, 340 of 3,059 intervals exceeded 7 ms. Completion intervals averaged 7.85 ms on tick frames versus 5.27 ms otherwise. Corresponding GPU spans were 4.96 and 4.89 ms. This points to a submission timing problem under the software cap. The post-swap limiter waits before the next client tick, so periodically the tick runs after the wait budget has already been spent. Native uncapped remained GPU limited, with 129 of 2,775 completion intervals above 7 ms. A separate 21 s flight recording after the timing export identified texture atlas animation in 81 of 235 sampled client tick stacks.

## Clockwork, panes and sunset motion • 196

The isolated lantern row in frames 5–7 disappeared when just the three Chipped big soul lanterns were removed. Thin pane lines remained. Replacing the lanterns restored all three shapes in the same locations. A single hand and then unpowered assembly attempts returned Running 0 despite client interaction success. With two separately glued hands and restored motor power, the server reported Running 1, speed −16 and hour/minute angles −120°/0°, −30°/90°, then −120°/0° at the original time. Settled images 17–19 show those rotations with a stable centre and the same separate lanterns. The temporary access platform was removed. No detached hand geometry was reproduced. This is evidence for the observed fixture, not an exhaustive identification of every object around the personal tower.

Revisited the last 0.65 block of the earlier lateral sunset sweep in five 0.13-block steps. The red means on the backlit face were 56, 56, 56, 55, 50, 38. The reverse pass starting after a fresh settle gave 23, 24, 26, 31, 36, 40. Disabling only shafts for a control gave six readings of 9. Reinstated the original strength. There is a spatial gradient and also direction or history dependence. Different starting history, clouds and exposure prohibit attributing this to one shader operation. Preserve the report as open.

## High-rate cap candidate • 197

The candidate puts the software wait after client ticks, before mouse rotation and rendering. It checks that the previous frame actually requested the same high cap. Low caps, direct VSync and menu waits keep their old behaviour. The experimental comparison switch is `-Dmcopt.metal.afterTickLimit=false`. The implementation uses the existing precise timer and preserves event polling and original graphics settings.

Paired 17-second instrumented slices from 195 and 197, 75% internal at 1080p, with 3,059 intervals each at 180. GPU completion p99 fell from 8.427 to 6.255 ms. The GPU completion 1% low rose from 115.46 to 149.24 FPS and counts above 7 ms fell from 340 to 7. Tick versus ordinary completion means moved from 7.850 / 5.268 to 5.802 / 5.525 ms. Uncapped control completion lows measured 169.11 and 170.10. No panel timestamp was available. These are diagnostic results, separate from clean gameplay. The 120 cap also held its requested mean. No measurements from the 21 s CPU profile enter these slices.

## Clean cadence comparisons from 198 onwards

Java 17 with the unchanged RC1 memory profile, 1920 × 1080 output, 1440 × 810 internal, clear midday, 8 chunks plus 64 DH, VSync off. No internal frame logger, GPU callbacks, Metal validation or flight recorder. External counters include other GPU work. CPU % is for the game process with 100% per core. Power is a device estimate. Each sample includes every interval in the 40 seconds after readiness and warmup. See the frame budget section for interval definitions. The percentages are independent strict thresholds in order.

The travel control moves a spectator out 165.6 blocks and back through cached terrain, at 4.3, 5.6, 10.8 and 10.35 blocks/s with yaw sweeps and a 145° turn over two seconds each way. Keep streaming and turns inside the sample. It does not measure first generation, server latency, dense machinery or walking physics. After motion, a delayed DH update invalidated one **stationary** attempt in 198. The report retained the complete travel window. 199 completed all four windows and saved on the command idle cutoff. Exclude 199 from accepted results under the existing session rule.

| Run | Cap | Scene | FPS | 1% low | 0.1% low | p95 / p99 / p99.9 / max ms | >5.56 / 6.94 / 8.33 / 16.67 ms | CPU % | GPU % | GPU W | Peak MiB |
|---|---|---|---:|---:|---:|---|---|---:|---:|---:|---:|
| 198 | 180 | still | 179.86 | 126.72 | 115.46 | 7.299 / 7.672 / 8.144 / 9.782 | 38.78% / 10.83% / 0.06% / 0.00% | 79.4 | 89.0 | 13.14 | 4751 |
| 198 | 180 | travel | 177.78 | 94.17 | 63.24 | 7.801 / 9.098 / 11.957 / 21.173 | 47.53% / 12.73% / 2.45% / 0.04% | 306.6 | 91.3 | 14.20 | 4998 |
| 198 | 120 | still | 120.01 | 96.23 | 91.69 | 9.975 / 10.247 / 10.709 / 11.081 | 100.00% / 85.21% / 50.41% / 0.00% | 61.9 | 60.5 | 8.82 | 4986 |
| 198 | 180 | still | 180.00 | 131.21 | 123.25 | 7.081 / 7.443 / 7.904 / 8.521 | 36.35% / 10.14% / 0.01% / 0.00% | 70.5 | 87.5 | 13.21 | 4990 |
| 200 | 180 | still | 179.79 | 147.86 | 104.02 | 5.832 / 6.175 / 7.565 / 19.611 | 37.32% / 0.18% / 0.06% / 0.01% | 83.3 | 89.5 | 12.67 | 4739 |
| 200 | 180 | travel | 178.06 | 106.93 | 79.88 | 6.286 / 8.496 / 10.492 / 15.524 | 41.51% / 2.47% / 1.24% / 0.00% | 174.3 | 89.4 | 13.73 | 4927 |
| 200 | 180 | still | 180.00 | 152.40 | 128.26 | 5.839 / 6.016 / 7.245 / 9.625 | 41.93% / 0.18% / 0.01% / 0.00% | 85.6 | 93.5 | 13.33 | 4899 |
| 200 | 260 | travel | 186.30 | 99.01 | 78.69 | 8.247 / 9.325 / 11.476 / 15.751 | 36.41% / 13.12% / 4.49% / 0.00% | 139.5 | 100.0 | 14.91 | 4938 |
| 200 | 120 | still | 120.00 | 108.08 | 100.52 | 8.607 / 8.791 / 9.859 / 10.060 | 100.00% / 99.79% / 47.46% / 0.00% | 72.7 | 69.9 | 9.25 | 4996 |

198 used clip190. 200 used phase197, SHA-256 `f82c686a23932ce190ead522f9547b2837506d62cd78818afff397fdfd58c8df`. 260 means unlimited in Minecraft 1.20.1. The timing helper kept Dynamic FPS from throttling the unattended window. An initial 120 countdown in 200 lost the pose gate (171.2° / 10.3°) before sampling. Reacquired 170° / 10° and a fresh READY. Use `--separate-warmups --pacing` on 200 and `--separate-streaming --pacing` on 198. All completed windows and outliers are included. The repeat stationary 180 in 200 included 64 DH uploads and four additional vertices. No GPU command failures, thermal state nominal. Guard peak 4,999 MiB, compressor 2,864 MiB, zero swap, zero warnings, world saved.

* Stationary 180 p99 improved by 19.5% and 19.2%. The 1% lows rose 16.7% and 16.1%. The first 0.1% low **fell** to 104.02 FPS with an isolated 19.611 ms interval. At 120 the low rose from 96.23 to 108.08, while estimated GPU power rose 8.82 to 9.25 W. The power estimates at 180 FPS also moved in opposite directions across repeats. No reliable energy saving.
* At 180 in motion the 1% and 0.1% lows increased by 13.6% and 26.3%. Each of the three routes covered 800 ticks with no absent centre chunks. There were 1,724 DH uploads in 198, 742 in 200 capped and 342 in 200 open. This is a warm cache with changing background work. The 180 return leg in 200 averaged 175.23 FPS and had p99 of 8.88 ms. The cap reduced outliers above 8.33 ms compared with open in this sample. No fixed-cost attribution from the travel comparison alone.
* These measurements improve the repeated tick pattern but miss the 180/144 FPS low targets. Native, uncached traversal and dense machinery need separate evaluation. The historical stationary Mellow and Metal open controls above do not provide a matched moving comparison.

## Moving frame diagnostics • 201–203

At 180 requested, 201 recorded 800 travel ticks. Its longest observed adjacent GPU completion interval (18.12 ms) included 11 ms reported GC. At +5.41 s a 9.39 ms tick contained 0.76 ms of texture time. In the 36–38 s return view the waiting time for in-flight GPU work averaged 5.17 ms per render frame. The associated settled view looks across sunlit water towards ice structures. The render-thread wait overlaps earlier GPU work. Avoid adding it to the encoder times.

In 202 the fragment span of the pass reopened after the water copy averaged 166 µs during the first 16 s and 1,540 µs during seconds 36–38. The pass includes other translucency. 203 tried jumping across runs of empty depth blocks in the exact quad reflection traversal. Three comparisons each used 1,048,576 synthetic rays on Metal with validation, including a behind-surface variant and budgets 32, 5 and 1. All result vectors matched bit for bit, with 519,278, 364,688 and 78,906 positive hits. In matched settled images the water, ice and horizon were intact. Moving waves preclude direct frame equality. Median fragment time during seconds 36–38 was 1,472.7 vs 1,473.5 µs, so the experimental edit was removed. Retain the private patch only.

Unlike 195 and 197, 201–203 reported positive drawable presentedTime values. In 201 there were 6,432 positive timestamps among 7,010 scheduled presents between the first and last movement tick. Median spacing was 5.556 ms, p95 11.111 and p99 16.667 ms. Keep missing timestamps separate. These diagnostic values illustrate why a render average alone cannot establish a smooth 180 Hz experience. All three clients saved with normal pressure and no swap.

## Map upload calibration • 204–206

During travel in 201–203 the CPU waited for a full GPU drain in 36, 39 and 80 render frames respectively. Measured totals were 218, 236 and 571 ms. Run 204 recorded distinct drain callers. World Map 1.47.0 brackets the first upload in a batch and the end of each timed operation with GL11.glFinish while calibrating its upload budget. The other stacks involved probe screenshots, terrain teardown or client shutdown. The route performs no screenshots during movement.

In the RC2 adapter the two timer boundaries close Metal staging pages and measure the render thread's work to encode uploads. Command buffers retain their sources until completion. This changes the cost estimate used by Xaero to schedule later batches. Its upload requests, timer logic, texture lifetimes and blocking downloads remain in place. Other glFinish calls still wait. Tests require precisely those two sites in the supported mods, across 172 translated calls and 37 target classes. The paired renderer SHA-256 matches phase197. Map adapter SHA-256 `e71868319875755f5fa1e27e6d46d94fa2c95310ba4b0395d4cf4d6d1db6959e`.

205 stopped at BCLib's world migration prompt. No migration, benchmark or world save occurred. Pre-existing patch markers matched a second isolated copy. Identical binaries in 206 recognised those markers without intervention. The full 800-tick travel trace had 0 drains across 7,038 scheduled presentations, compared with 27 across 7,015 and 159.628 ms of waiting in 204. Different map caches and diagnostic logging prevent attribution of an FPS gain. Positive presented times still had p99 of 16.667 ms. The settled World Map showed the coastline, ice, forests and marker. Closing it returned to the same scene. All dimensions saved. Peak footprint 5,225 MiB and no swap or memory warnings.

Use `tools/backport/checks/pack/presentation_report.py PATH_CSV CADENCE_CSV FRAMELOG_CSV` for diagnostic routes. It joins the scheduled presents to the wait records by submission ID and excludes non-present command buffers. Positive drawable timestamps are the only values used for refresh spacing. Zeros remain unclassified. Do not combine these diagnostic intervals with clean benchmark results.

## 180 Hz display delivery • 206 and 207

Both traces used phase197, maps205, 75% internal and the 180 cap on the same 800-tick path. The second used Minecraft's VSync option with the existing native direct presentation path. No FPS comparison to an uninstrumented build is implied.

| Mode | Positive / scheduled | Positive rate Hz | p95 / p99 / p99.9 / max ms | Positive intervals >5.56 ms | Drain frames |
|---|---:|---:|---|---:|---:|
| VSync off, queued | 6,449 / 7,038 | 161.47 | 11.111 / 16.667 / 16.667 / 22.223 | 660 / 6,448 (10.24%) | 0 |
| VSync on, direct | 7,034 / 7,034 | 176.07 | 5.556 / 11.111 / 11.111 / 16.667 | 153 / 7,033 (2.18%) | 0 |

The direct path showed steadier presentation on this monitor. Direct VSync did not deliver a new frame on every refresh. The missing 589 values with queued presentation prevent a precise missed-frame count. Earlier VSync-off movement traces 201–204 also had roughly 161–163 Hz among positive timestamps. End-to-end input latency is unmeasured. The choice remains with the player.

## User-requested stop • 208

Phase197 and maps205 with the clean helper. Three completed 40 s VSync-off samples before stopping in the next warmup. These are provisional raw results. The strict whole-session report rejects the unfinished countdown. Retain all intervals and original logs.

| Mode | FPS | 1% low | 0.1% low | p95 / p99 / p99.9 / max ms | >5.56 ms |
|---|---:|---:|---:|---|---:|
| 180 still | 180.00 | 160.16 | 137.78 | 5.842 / 6.030 / 6.372 / 8.135 | 43.39% |
| 180 travel | 175.47 | 84.09 | 32.77 | 6.965 / 8.984 / 10.332 / 162.170 | 47.94% |
| Open travel | 186.23 | 102.88 | 93.75 | 8.060 / 9.233 / 10.322 / 11.597 | 37.34% |

The 162.170 ms interval at +27.913 s in 180 travel remains unexplained. The ten-second lifecycle bucket containing it had just 16 ms total GC. Normal pressure, no swap. The open pass did not repeat that stall. Both traversals recorded 800 ticks with no absent centre chunks. Do not infer causality. VSync on was interrupted before sampling. No 120 sample in 208. Exit 0 with all dimensions saved, 5,449 MiB peak footprint, 2,814 MiB peak compressor and no guard warnings.

## Completed missing controls • 209–210

209 reached the compressor warning threshold on three samples during startup, saved and exited before any timing window. Kernel pressure stayed normal and swap stayed zero. After separate preflights showed restored headroom, 210 ran the two missing windows. Unchanged phase197 and maps205, 1920 × 1080, 1440 × 810 internal, 8 + 64 chunks, cap as shown. No validation, GPU timers, frame logs or stack sampler. Readiness checks and 10 s warmup outside each 40 s sample. Both strict frame and lifecycle reports passed. These are render intervals. Keep 208 separate.

| Setting | FPS | 1% / 0.1% lows | p95 / p99 / p99.9 / max ms | >5.56 / 6.94 / 8.33 / 16.67 ms | Process CPU | Device GPU | Estimated GPU W | Peak footprint MiB |
|---|---:|---:|---|---|---:|---:|---:|---:|
| 180 direct VSync travel | 173.95 | 83.30 / 41.83 | 8.655 / 9.790 / 14.622 / 63.491 | 48.94% / 15.97% / 7.26% / 0.09% | 183.9% | 97.7% | 14.54 | 4994 |
| 120 VSync off still | 120.00 | 107.79 / 96.56 | 8.627 / 8.904 / 10.172 / 10.631 | 100% / 99.79% / 53.75% / 0% | 81.5% | 71.2% | 9.35 | 5004 |

Travel had 294 DH uploads, 800 movement ticks and no missing centre chunks. Quarter rates rounded to 179, 178, 179 and 160 FPS. Six intervals exceeded 1/60 s including a 63.491 ms frame ending at +14.484 s. This differs from the timing and location of the 162.170 ms interval in 208. Neither has stack evidence. Guard peak 5009 MiB, compressor 2482 MiB, thermal state 0, zero swap and warnings. All dimensions saved.

The earlier 206 and 207 traces also allow per-frame submission-to-presentation comparisons. Among positive timestamps the median and p95 were 23.747 / 26.393 ms queued and 21.372 / 21.538 ms direct. These omit input and CPU preparation. Unreported drawable times have no latency estimate.

## Bounded movement diagnosis • 211

A private helper marks each GameRenderer return against its upcoming submission. During the timed window a daemon samples the render stack after 12 ms without a mark, at most six times per stall and 96 total, for at most 90 s. It discards samples crossing a frame boundary. Marks and stacks are written after sampling. JVM GC and safepoint logs are independent. Stack collection can perturb a long interval (including ThreadDump safepoints). Use this only for attribution. The recorded 7030 intervals match successive mark differences exactly.

The 40.02 ms interval ending at +22.893 s was in a mob's ItemInHandLayer. Six samples showed ZIP reads via Porting Lib, ModernFix first-use model resolution, generated item edge construction, FerriteCore deduplication and Indigo's first render. Render thread allocation was 39,752 KiB, CPU 30.27 ms, render 36.65 ms. A 2.9 ms G1 pause overlapped. The preceding swap had no measured in-flight, drawable or drain wait. This explains a specific long frame and does not retrospectively identify the 208 or 210 stalls. Later spikes included 6–7 ms in-flight waits in reflective views.

Among 7021 scheduled presentations in the travel span, CPU submit and GPU completion rates were 175.76 and 175.74 Hz. Positive drawable rate was 161.14 Hz (6437 positive). Median / p95 flipFrame return to next presented drawable 26.946 / 29.115 ms. This proxy starts after the second poll in vanilla flipFrame. The software limiter can poll again. No physical input or panel response is measured. Saved and exited with no swap, warnings or GPU drains.

## Held weapon loading • 212–213

212 repeated direct VSync movement with a timer around ItemModelShaper's ItemStack lookup. Pillagers were present in the isolated route region. Tool Trims 3.0.7 supplies 245 crossbow overrides and 163 bow overrides. At +24.013 s the 34.77 ms render interval contained a **20.264 ms crossbow lookup** and 39,788 KiB of allocations on the render thread. The stacks included item model baking and deduplication. No GC coincided. The diagnostic itself requested thread dumps. A different 19.46 ms frame at +5.461 s reached Jade's first tooltip font construction.

With the documented dynamic-resources JVM property, ModernFix and Tool Trims, trim213 resolves those two weapon trees through Minecraft's ItemModelShaper after the normal resource reload cache rebuild. This moves work to loading. It adds no independent cache, resource reads outside the loader, changes to override predicates or per-frame checks.

* The offline build passed 872 intermediary bytecode checks across 123 targets, the guarded-call audit, Metal readbacks, stage cache checks and all 89 program libraries. Renderer SHA-256 `ead1e37300f76c9d93fb8f25be145a007e29308466bc5eea7f3ff363be611132`.
* In 213, measuring the inner Item overload, startup cost 16.391 ms crossbow and 10.485 ms bow. Neither had a slow lookup on the 800-tick route. Subsequent valid model identities matched the initial values (3.083 and 0.875 µs). A live reload built **different** identities in 15.338 and 10.168 ms. Settled lookups returned those replacements in 2.000 and 0.250 µs. Zero pending or deferred work at both settled captures. Peak including reload 6454 MiB footprint and 3473 MiB compressor. No pressure warnings or swap. All dimensions saved.
* The longest **instrumented** interval fell from 34.77 to 15.12 ms. These windows measure different timer sites and the visible mobs can vary. They prove that the model work moved, without establishing a general FPS gain. The 208 stall has no stack trace and remains unattributed.

| Diagnostic | Positive / scheduled | CPU submit / GPU completion / positive display Hz | Display gaps >5.56 ms | Longest gap | Poll boundary to positive display p50 / p95 |
|---|---:|---|---:|---:|---:|
| 212 direct | 7040 / 7040 | 176.22 / 176.22 / 176.22 | 146 / 7039 | 27.778 ms | 26.544 / 27.053 ms |
| 213 direct | 7044 / 7044 | 176.34 / 176.34 / 176.34 | 144 / 7043 | 16.667 ms | 26.549 / 27.058 ms |

These results support keeping direct VSync available at 180 Hz. They do not establish adaptive refresh operation, perfect delivery or a benefit from more queueing.

## Monitor state and comparison protocol • 214 onward

The monitor turned off at 15:26:18 AEST after 213 movement and before 214. Run 214 saved without warnings, but did **not** measure 180 Hz delivery. Its render means were 178.18 at the 180 cap, 198.82 open and 184.66 with direct VSync requested. The last value is consistent with the software minimum-spacing floor when there is no display back-pressure. Do not mix these samples into on-screen comparisons. The monitor was awake again at 15:30:55.

Use fresh processes, production Java arguments and the same 1080p gameplay route. First 180 cap then unlimited, VSync off. Limit comparisons to corresponding windows. The planned Metal-only direct VSync window was interrupted in 222 and is excluded. Clean frame clocks include all stalls. Each 40 s interval begins after readiness and a ten-second countdown. See run 180 for renderer differences. Independent copies of the same world have since diverged in player activity, mobs and cache occupancy. The route crosses previously visited terrain. Device utilisation and modelled GPU power include other processes.

215 used the separate OpenGL instance. Its guard journal passed the direct continuity, pressure, save and exit checks (57 samples). Both timing windows passed the strict frame report. This helper has no Metal lifecycle counters or thermal readings. Do not interpret its thermal placeholder as a reading. The first 264.286 ms interval at +17.857 s has no diagnostic attribution. The latest read-only personal log on December 31 identified Iris, Sodium and an OpenGL renderer. The isolated and personal OpenGL logs also have resource errors. No new origin for the historical multiplayer LWJGL abort was established. No multiplayer test was performed.

### Matched cached movement, display on • 215, 216, 219

1920 × 1080. Metal 75% internal. Same 8 + 64 view settings and VSync off. Mellow 3.5 with Iris and Sodium renders a different workload, notably without DH generic objects. The three RC1 adapters and renderer in 216 match the published hashes. 219 pairs trim213 with leaf188, maps205 and the unchanged Axiom adapter. The receipt in 219 contains two windows, not a third sync-on control.

| Run | Cap | FPS | 1% | 0.1% | p95 / p99 / p99.9 / max ms | Over 5.56 / 6.94 / 8.33 / 16.67 ms | CPU % | GPU % | GPU W | MiB |
|---|---|---:|---:|---:|---|---|---:|---:|---:|---:|
| 215 Mellow | 180 | 162.21 | 55.78 | 18.22 | 10.307 / 12.551 / 15.818 / 264.286 | 67.05 / 21.27 / 11.17 / 0.05 | 350.3 | 92.7 | 8.41 | 5455 |
| 216 RC1 | 180 | 173.79 | 95.32 | 69.28 | 8.382 / 9.551 / 11.570 / 18.516 | 53.04 / 16.11 / 5.38 / 0.01 | 160.2 | 96.5 | 14.44 | 4952 |
| 219 RC2 | 180 | 175.93 | 101.01 | 82.01 | 7.082 / 9.024 / 10.812 / 14.469 | 51.07 / 5.57 / 2.15 / 0 | 165.7 | 94.7 | 14.26 | 4889 |
| 215 Mellow | Open | 171.22 | 77.13 | 65.30 | 10.717 / 12.095 / 13.981 / 17.927 | 49.63 / 25.07 / 14.34 / 0.01 | 209.4 | 98.8 | 8.74 | 5523 |
| 216 RC1 | Open | 180.51 | 98.08 | 78.09 | 8.308 / 9.480 / 10.788 / 15.464 | 43.37 / 15.12 / 4.88 / 0 | 133.1 | 100.0 | 14.84 | 5061 |
| 219 RC2 | Open | 186.85 | 100.65 | 76.99 | 8.022 / 9.129 / 10.537 / 24.028 | 36.81 / 12.94 / 3.48 / 0.01 | 135.2 | 100.0 | 14.90 | 4966 |

With the cap, 219 improved 1% / 0.1% lows by 6.0% / 18.4% against 216. The final ten seconds rose from 157.67 to 164.40 FPS. Open render average was 3.5% above RC1 and 9.1% above Mellow on this route. However, the 24.028 ms outlier at +34.743 s reduced the open 0.1% low by 1.4% against RC1. Open return averaged 165.88 versus RC1's 160.09 and Mellow's 167.88. No claim of improved efficiency at equal FPS. Estimated GPU power was substantially higher than Mellow's and nearly unchanged from RC1. No swap or pressure warnings. The monitor was awake for all six windows. These are single pairs, not estimates of repeatability or of fresh generation performance.

### Drawable availability • 220 against 213

Rejected a maximum of two CAMetalLayer drawables under direct VSync. Same diagnostic and route, one older in-flight submission allowed in both configurations. 220 reached the 96-stack sampling cap, so the timings include observer work. All 5050 scheduled frames had positive presentation timestamps. There were zero drain waits.

| Drawables | p95 acquisition wait | Acquisitions >5.556 ms | Positive rate | Gaps >5.56 ms | Poll to display p50 / p95 / p99 ms |
|---|---:|---:|---:|---:|---:|
| Three • 213 | 4.878 ms | 6 / 7044 | 176.34 Hz | 144 / 7043 | 26.549 / 27.058 / 28.685 |
| Two • 220 | 10.158 ms | 2112 / 5050 | 126.43 Hz | 2104 / 5049 | 21.460 / 27.120 / 32.424 |

The median gain is outweighed by missed refreshes and worse tail latency. Keep three by default. The measured activity is consistent with fixed 180 Hz refresh. Adaptive refresh and physical input latency remain unverified.

### Direct VSync completion • 223

Same route as 219 with the original three drawables, direct VSync and 180 FPS requested. The display was on from 20:12:04 AEST through exit. Readiness included Grand Teleport, 195 DH draws and an empty near queue. The clean 40 s window processed all 800 ticks, 166 DH uploads and no missing centre chunks. The first three quarters each averaged about 180 FPS, the last 167. All dimensions saved. Guard peak 4954 MiB footprint, compressor 3474 MiB, no warnings or swap. Thermal state nominal.

| FPS | 1% / 0.1% lows | p95 / p99 / p99.9 / max ms | Above 5.56 / 6.94 / 8.33 / 16.67 ms | CPU | GPU | Estimated GPU W |
|---:|---|---|---|---:|---:|---:|
| 176.66 | 99.87 / 87.52 | 8.523 / 9.450 / 10.560 / 15.610 | 45.41% / 14.17% / 6.75% / 0% | 151.5% | 96.4% | 13.71 |

For this monitor try VSync on at the 180 cap for smoother display delivery. Clean CPU render intervals can straddle the refresh period even with evenly spaced display timestamps. In the separate instrumented 213 trace, GPU completion and positive presentation rates both measured 176.34 Hz. Only 2.04% of positive display intervals exceeded 5.56 ms. The corresponding 211 queued path had 584 unavailable drawable timestamps. Neither trace measured physical input latency.

Estimated energy per rendered frame in the clean motion tests was 77.6 mJ with direct VSync, 81.1 mJ with the 180 software cap and 79.7 mJ open. Mellow open was 51.0 mJ. Device-wide estimates divided by render throughput, not GPU counters for individual effects. These tests differ in time, renderer and internal resolution. The data do not establish energy savings at equal delivered FPS.

## Sunset occlusion and movement • 217, 218, 224

The 08:56 clip motivated a matched reversal through the shafts between parallel logs. Hold time at 12000, clouds frozen, exposure fixed. At 1080p move sideways by 0.13 blocks per frame for six successive frames after settling. Repeat twice in each direction. Match the recorded positions in reverse order. Project each front face and average the red channel in its central strip over rows 180–584. The table gives mean absolute directional differences in rounded 8-bit values across twelve pairs, with the maximum in parentheses.

| Renderer | Second face | Third face |
|---|---:|---:|
| 217 original history | 21.75 (29) | 18.08 (26) |
| 218 diagnostic, zero history weight | 1.00 (2) | 0.33 (1) |
| 224 parallax limit | 1.67 (4) | 1.83 (4) |

Surface reprojection aligns the endpoint, leaving light along the ray displaced in a translating view. The zero-history comparison isolated this lag without changing the shaft integration. Bound the mean age of the existing blend using the difference between midpoint and endpoint projections in live history texels. The limit corresponds to half a texel at constant velocity. Keep spatial filtering and history, including the existing weights for still cameras, pure rotation, sky and underwater. No extra texture samples. The diagnostic override never ships.

The mean discrepancy across the two faces fell from 19.92 to 1.75. Inspected the matched frames including the bright edge. This resolves the large directional bias in this fixture. It does not establish perfect stability for all weather and speeds. Keep ordinary moving gameplay checks separate from fixed-exposure diagnostics. All three saves completed without pressure warnings or swap. 224 peaked at 4,781 MiB footprint. The guarded build passed 872 bytecode checks and the GPU harness.

## New terrain • 225

Fresh region files were absent before travel. The isolated single-player save created them on this visit. At 1080p, 75% internal, 8+64 the first readiness gate took 61.446 s including Grand Teleport. The first ordinary visible section appeared between about 21 and 26 seconds after the command. DH grew from 136k vertices around 15 seconds to 1.82M at first readiness. A subsequent DH upload burst cancelled warmup before any motion. The helper waited for a quiet interval again. No invalid window was counted. Returning to the cached start took 13.799 s including the transition. These are different local scenes, not measurements of server latency.

The full 40 s, 800-tick flight retained all 4,654 additional DH upload events. No missing centre chunks. The route uses spectator motion, including a 145° turn, with the same speeds and timing as 219 but different scenery and elevation. VSync off at cap 180. Average 179.54 FPS, 1% and 0.1% lows 102.93 and 56.81. p95/99/99.9/max 6.066/7.356/14.282/20.455 ms. 44.92% over 5.56 ms, six frames over 16.67 ms. Worst at 12.418 s. Process CPU 404.5% of a core, GPU 85.4%, estimated GPU 12.36 W, peak sampled window RSS 4,028 MiB. Thermal state nominal. Whole-session guard peak footprint 5,514 MiB, no swap or warning. Both teleportations completed, save confirmed. Keep this result separate from cached routes and instrumented profiles.

## Opaque DH face ranges • 226–228

Before changing the renderer, 39 moving snapshots averaged 3.973M opaque vertices. About 1.477M belonged to contiguous groups entirely facing away from the eye. The predicted cost of omitting them was 215 instead of 97 opaque draw calls. The earlier attempt at 2,048-vertex spatial batches found much less to skip. Metal normally pays for vertex work before triangle culling.

On upload, accept only provably planar rectangles, using actual winding, upper/lower support planes, equal normal micro offsets and at most six consecutive direction groups. The optional metadata has no copy of the source vertices. On draw, retain groups within two blocks of an edge-on view. Skip whole hidden ranges of the shared index buffer, preserving order, merging adjacent visible runs and keeping Metal culling. Nonstandard topology, curved worlds, wireframe, non-perspective or mirrored projections, translucent buffers and irregular geometry keep their original draw. The upload and release locks and command retention are unchanged.

227 and 228 used the same local save, isolated production launcher, 1080p with 75% internal targets, 180 cap, 8+64, fixed exposure, frozen clouds and encoder counters. The timestamp window covers seconds 2–10 after the first settled shot at each angle. Isolate the depth clear directly before the private far fade. All times below are medians in microseconds.

| View | Samples before / after | Vertex | Fragment | Vertex start to fragment end | Frame CPU |
|---|---:|---:|---:|---:|---:|
| Forest | 1440 / 1440 | 927.75 → 702.35 | 629.15 → 628.05 | 1565.90 → 1331.50 | 990 → 1259 |
| Water | 1424 / 1440 | 709.05 → 554.35 | 741.00 → 742.30 | 1453.60 → 1303.85 | 1087.5 → 1056 |

Vertex spans fell 24.3% and 21.8%. CPU cost rose in the forest sample. GPU stages overlap, so measure gameplay separately. Input counts at readiness were 4,531,048 vs 4,524,956 and 3,384,992 vs 3,385,128. Both pairs retained the distant silhouette. Mean maximum RGB difference across pixels was 1.71 and 2.68 of 255. Within-run controls 1.76 and 2.54 include animated foliage, water and machinery. These game images are not byte-identical. A separate Metal readback verified the expected colour of all 512 pixels both with and without the software skip, alternating opposite windings and nonzero shared index offsets. Tests cover all axes, facing irrespective of tag sign, camera margin, sloped and nonplanar fallback and replacement of buffer data. Renderer SHA-256 c02e1e66a6278e23dacb38ba4961c6b350dfdebe3038cdbea1f71fb01d67e936 reproduced across face228 and jade229. Guards exited normally without warning or swap, peak footprints 5,181 and 5,792 MiB.

## Jade first tooltip • 226 and 229

The first call to Jade 11.13.3+fabric's font accessor took 3.679 ms at 5.406 s of movement. A second took 291 ns. The HUD adapter now calls the original memoized accessor from title screen initialization, scoped to this exact Jade version. No new font storage, glyph baking loop or change to model streaming. In 229 the wrapper was prepared at the title screen in 1.740 ms. The first in-world access at 5.402 s took 709 ns. The diagnostic run retained a 21.38 ms frame at 18.309 s with a 15.88 ms wait for the next drawable. The recorded GPU duration was under 5 ms for each adjacent command. This is a separate scheduling delay. The historic 162.170 ms frame remains unattributed. Neither instrumented run is an FPS comparison.

## RC2 preview • clean moving comparison 230

The renderer tested in 228 and the HUD adapter tested in 229 ran without tracing or API validation. These two 40 s windows follow the 215/216/219 protocol. The display remained on. Both routes completed with no missing centre chunks. Include the entire reflective return leg and every recorded interval.

| Cap | Average | 1% / 0.1% lows | p95 / p99 / p99.9 / worst ms | Over 5.56 ms | CPU / GPU % | Estimated GPU W | Peak window RSS MiB |
|---|---:|---|---|---:|---|---:|---:|
| 180 | 177.01 | 103.02 / 82.66 | 6.692 / 8.793 / 10.595 / 14.536 | 49.12% | 183.0 / 90.9 | 14.07 | 3795 |
| Open | 194.90 | 101.13 / 79.37 | 7.881 / 9.049 / 10.593 / 19.546 | 29.64% | 135.7 / 100 | 15.29 | 3728 |

Against 219 the uncapped average rose 4.3%. Against RC1 and Mellow it rose 8.0% and 13.8%. The capped 1% low rose 8.1% over RC1 and 84.7% over Mellow. Last ten seconds averaged 169 capped and 174 open. No capped frame above 16.67 ms, one open. Peak footprint 4,948 MiB, nominal thermal state, no guard warnings or swap. At the cap, estimated GPU energy per rendered frame was about 79.5 mJ vs 81.1 in 219 and 51.8 for Mellow. Open power rose from 14.90 to 15.29 W. A single pair cannot establish a small energy gain. Metal used 1440 × 810 internal at 1920 × 1080 output. Mellow used its own effects at 1080p without DH generic objects. See 215/216/219 for caveats. Render intervals are distinct from the drawable measurements in 213.

### Priorities after the preview

1. Reflective return. In 202 the reopened water fragment intervals grew from about 0.17 ms early to 1.06 ms over seconds 30–38. This remains the strongest recurring GPU opportunity. The previous intersection shortcut failed its speed test. Preserve reflected detail.
2. Tail latency. 229 caught a drawable wait even at ordinary GPU duration. Preserve three drawables and direct VSync. The measured narrow queue-start gap makes additional buffering a poor first choice for input response.
3. DH. The measured win is less vertex work. Loading new views still includes worker generation and meshing. The 187 upload times are much smaller than the worker total. Parallel preparation must stay within the memory envelope.
4. Measure a dense factory before committing to native Flywheel. Spatial MetalFX would change reconstruction and temporal MetalFX would need comparable motion and disocclusion handling. Neither is a like-for-like speed result. Keep both optional.

## Extracted acceptance • 231–233

See [the independent launch record](FABRIC_1_20_1_RC2_VERIFICATION.md). The first workshop gate correctly refused a stationary measurement under continuing DH updates. The extracted launch, reload, rejoin, key-driven route and ice hall passed in the subsequent runs. 233 held 179.71 FPS average in a scene with 192 moving gears but reached only 112.59 / 77.12 FPS lows. Clean flight, active workshop and diagnostic encoder results are separate. No multiplayer approval or validation.

## Fresh terrain and DH 3.4.0 worker • 234–235

Two independent copies of the same workshop save, identical fresh destination, 8 near chunks and 64 DH, 180 cap. Grand Teleport remained installed. These are diagnostic runs, with a bounded Java Flight Recorder and private loader counters. The baseline recording rotated early. Compare only the common 18–52 s window following the first sample after the teleport request. One pair cannot establish typical latency.

| Matched 34 s | 234 original worker | 235 timed wait |
|---|---:|---:|
| Chunk Update Queue, weighted JFR allocation samples in MiB | 22,802 | 11 |
| Worker execution samples | 959 | 18 |
| JVM pause events | 500 | 248 |
| Total JVM pause time, ms | 1,138.4 | 618.1 |
| Longest pause, ms | 33.78 | 13.00 |

The original worker repeatedly looked up the nearest queued item while waiting for DH's 250 ms debounce. Its position hash constructs boxed arguments. These are temporary allocations, not live memory. On exactly DH 3.4.0, the HUD compatibility adapter waits on DH's existing notifier for at most 5 ms or the remaining deadline, whichever is shorter. It rechecks for pre-updates and allows enqueues and shutdown to wake it. DH retains its prioritisation, debounce, work dispatch and thread count. No sleep on the render or server thread.

The transition took 10.50 s in both runs. Local generation put the integrated server 6.89 and 6.55 s behind. The near queues drained another 13.70 and 27.90 s after the pose. Initially 235 was slightly behind, with 801k vs 828k visible vertices at 35 s on the worker counter. By 60 s it had 1.99M vs 1.81M. An early quiet interval at 47.45 s in 235 had only 153 draws and was discarded for the comparison. At the matched camera with 194 draws, 161 near sections and no missing chunks the captures took **65.40 and 63.00 s** including transition, with 2.014M and 2.016M vertices. Both show the distant mountains and the same foreground alignment. No general loading-speed claim. In particular a quiet interval alone can be misleading.

By 65 s, about 2 GiB of vertex uploads took roughly 0.6 s cumulatively per run. Preparing the data took over 80 cumulative worker seconds including over 30 s in column construction. These overlap and do not sum to wall time. Repeated fingerprints on different owners do not establish safe buffer reuse. Prioritise generation and preparation over more upload concurrency. The new wait reduces waste during streaming without lowering detail. Both runs saved and exited normally with no guard warnings or swap. Peak footprints were 5,181 and 5,372 MiB. Retain the earlier renderer, Jade, maps and presentation checks. A new HUD binary needs its own extraction and lifecycle record.

## Extracted preview 2 • 236–237

[Review the independent installation record](FABRIC_1_20_1_RC2_PREVIEW_2.md) for the four hashes, workshop scores, DH worker change and complete flight comparison. Both clean launches used the 56c365e package. Capped flight averaged 176.96 with 99.55 and 72.70 lows. Open averaged 194.07 with 105.59 and 94.57 lows. No compelling change in cached throughput from the worker wait. Preserve the earlier two-hour evidence. Only isolated single-player acceptance is recommended.

### Reflection pass follow-up after packaging

The 202 trace places the largest recurring late-route increase in the pass reopened after the water copy. This includes other translucency. The exact reflection traversal issues a dependent depth read after finding the first crossing among eight samples. Tested retaining the selected value, issuing its neighbour earlier and both together outside the renderer. Each variant matched all output bits on the same 1,048,576-ray test with budgets 32, 5 and 1 including the behind-surface case. Metal API validation was on for the equality check.

In a separate validation-off compute test, 24 alternating pairs per variant at budget 32 after four warmup pairs gave median paired savings of −0.26%, +0.11% and −0.01%. That is insufficient evidence of benefit even in isolation. Kept all three edits out of production. Avoid further small changes to texture instruction order without a change in the cost profile.

### Final direct display trace • 238

The new [preview 2 verification record](FABRIC_1_20_1_RC2_PREVIEW_2.md) includes the extracted direct VSync run. 177.67 Hz positive presentation rate and 93 of 7,097 intervals longer than 5.56 ms versus 176.34 Hz and 144 of 7,043 in 213. No missing timestamps. Median in-flight wait over seconds 36–38 reached 2.67 ms while median CPU work was 0.98 ms. Only 4 ms total GC in this two-second interval. The final ten seconds account for 89 long intervals. Keep all three drawables. The next GPU experiment should address the entire translucent return pass with its lighting, water and other material costs isolated first. Native Flywheel would target a different workload. No basis to substitute a different reconstruction method for this comparison.
