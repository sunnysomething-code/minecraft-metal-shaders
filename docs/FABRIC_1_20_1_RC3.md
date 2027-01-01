# RC3 investigation · January 1

RC2 Preview 2 remains the [frozen fallback](FABRIC_1_20_1_RC2_PREVIEW_2.md) at 08b71d9. Work on backport/rc3-1.20.1 uses independent outputs, guarded private single-player clones and read-only personal evidence. No live connections or changes to the personal profiles. Keep test probes, nonces, recordings, logs, caches and third-party content private.

## Water crossing

The two capture gaps were about 422 ms. The personal log's cumulative render-thread terrain pipeline construction increased by 409 and 411 ms near those events. Its two-second logging interval cannot identify a single frame. The timing in the table below comes from new controlled renderer measurements.

* Run 239 covered four spectator entries. Its longest measured interval was 11.074 ms. A held torch did not activate dynamic lighting in spectator mode. The test nonce did not affect water with the default deferred albedo path. The old gravel fixture also lacked support. Exclude this run as a cold or lit comparison.
* 240 stopped in staging before launch. 241 captured supported channel controls. The movement readiness gate remained closed so there is no benchmark for that run.
* For 242 and 243 use distinct positive developer terrain nonces, now applied before the deferred albedo branch. This forces previously unseen shader code without clearing any driver caches. The discarded coordinate is always outside the framebuffer. Without the property the branch is absent. The isolated 1.20.1 pack uses the same three adapters, Java 17 memory policy, DH, Grand Teleport, Balanced at 75% of 1920 × 1080, eight chunks, direct VSync and 180 cap. Metal validation is off. The bounded native trace and frame log make these diagnostic results.
* Start the spectator after the camera, terrain and exposure settle. For 20 seconds vary feet Y as 105 minus 1.3 times (1 minus cos(2πt/5)) above and inside a pool with source blocks through Y=105. Face 170° down 10° at X=24.5 Z=−88.5. After ten seconds switch to night and add a dropped torch to exercise the lit variant. Mark camera transitions on client ticks. Compare the complete frame log to submission IDs, keeping every interval. Run tools/backport/checks/pack/water_report.py with the private numbered log and its game directory's framelog.csv. It also reads the adjacent numbered marks CSV.
* In 242 the first day and lit entries cost 361.594 and 373.290 ms wall time at submissions 5049 and 6782. The respective render sections took 361.386 and 373.103 ms. No measured GC, in-flight or drain wait, drawable waits 18 and 21 µs. The direct terrain pipeline timers identified 358.324 and 370.716 ms in layout 00040003. Other variants were already hot. Repeated entries into the same lighting state were fast.

OwnTerrain can draw all above-water translucency with the lean half-precision layout 000c0003. Underwater fog can immediately require the full fog varyings. Warming only observed layouts missed that combination for both 30707 and 30303. Register the full sibling with the existing bounded background list as soon as the lean half layout is seen. Preserve formats, all other flags, draw order, cache ownership and the existing release after compilation. This does not guarantee a warm cache before any world frames have run.

| Diagnostic | 242 before | 243 paired layouts |
|---|---:|---:|
| First entry pipeline, day / lit, ms | 358.324 / 370.716 | 0.376 / 0.282 |
| Peak frame wall time near entries, day / lit, ms | 361.594 / 373.290 | 5.758 / 5.758 |
| Largest wall time around any exit, ms | 6.380 | 5.974 |
| Frame callback maximum, ms | 377.538 | 14.629 |
| Frames / average FPS / slowest 1% FPS | 3465 / 173.25 / 32.82 | 3599 / 179.95 / 105.12 |
| Second background pass, pipeline count / seconds | 104 / 1.4 | 128 / 2.9 |
| Guard peak footprint / compressed system MiB | 5437 / 2293 | 5193 / 2157 |

The callback and renderer wall clocks have different boundaries. The comparison uses ±15 submissions around each tick marker. Both runs recorded all 400 ticks, zero missing centre chunks, no warnings, no swap, save and exit 0. Extra cold background work is the tradeoff. Do not attribute the memory variation to this change. Startup still compiles the first visible pipelines. Production targets passed 872 checks across 123 mixins and 329 generated native signatures, GPU checks and 156 translated stages for 89 programs. Use MCOPT_LAYOUT_TIMING only for focused tests. It logs up to 80 misses, never a per-draw trace.

## Pending evidence

Both stepped channels show a diagonal discontinuity with or without Rich Soil. Verify slopes and vertical sheets, capture adjacent frames at the waterline, and check the halo, thin supports, low-light visibility and highlights independently. Preserve the god-ray change. Measure real moving factory work under matched conditions before selecting an instancing path. General shader pack support stays separate. No RC3 package or multiplayer sign-off.

## Paused work · 244–247

244 reproduced chrome on raised sources over both substrates and a near-plane hole on exit. 245 diagnostic only showed strong Fresnel on an inclined face and vertical foam bands. 246 corrected surface coverage but retained a rectangle of underwater history on exit. Inspect 244/246-edge2-0 and 3–5-inspect, plus 246-6/7-inspect in private launch evidence. 247 adds one-frame medium history invalidation and finer falling foam. Build and GPU checks passed, gameplay unverified. Stop was received during startup before the integrated world. Client exited 0. The guard recorded incomplete save evidence, so exclude 247. No active processes. Do not package. The read-only cache sample shows 43 lanterns, each with one unconnected black pane above and air above that. Compare against actual near and DH views on both backends before drawing conclusions. See [Mellow feasibility](FABRIC_1_20_1_MELLOW_FEASIBILITY.md).

## Waterline and model comparison · 248–249

248 resumed flow247 (renderer SHA-256 `fab6962422b67b00bcec5984637e4389d61d598d26630d81cb0118b750249fe5`). Compare 244, 246 and 248 edge2-0 at eye heights 105.89179, 105.89338 and 105.89121. The near-plane hole and then the stale rectangular underwater image are absent in 248. Four consecutive frames on each side show no persistent bright horizontal break in this pool. Synchronous captures give no timing result. The original recording's exact location, wave phase and lighting remain untested. Do not treat one crossing as proof for every angle.

Both the Rich Soil and gravel spillways displayed the chrome wedge before slope correction. 248 shows an inclined blue surface and the floor under the moving water rather than the reflected wall stretched over the ramp. The vertical sheets still show bright streaks, especially in the oblique view. Keep these separate from the high Fresnel response on the ramps. 249 is the isolated Iris 1.7.6, Sodium 0.5.13 and Mellow 3.5 Fancy control with the same block placements. Its more transparent sheet confirms the shape of the water mesh. It is not a target for Metal's colour grading.

Both backends show the same three Chipped 3.0.7 controls after teleportation and settlement at 7 and 52 blocks (6-inspect and 7-inspect). Facing south, the left lantern reaches stone through four black panes, the centre has only the handle, and the right has a visible short post ending in air. The right matches the sampled cache's immediate neighbours. No missing near support reproduced. Do not fabricate connected faces or infer the entire live construction from a cache. At 171 blocks the Metal sky-only view had zero visible near sections. The readiness check correctly withheld that image. The pending shot timed out, the client saved all dimensions and exited 0. Peak footprint 5146 MiB, system compressor 2579 MiB, swap and warnings zero. Exclude this angle from the paired comparison.

249 completed all six comparisons including an extra downward view at distance, saved and exited 0. The guard journal shows 4962 MiB peak footprint, 2346 MiB maximum compressed and no pressure event or swap. Use the raw guard data because the GL control lacks Metal lifecycle samples. Local-only comparison gallery in build/RC3-Review/index.html. Display asleep during testing. No display cadence claims.
