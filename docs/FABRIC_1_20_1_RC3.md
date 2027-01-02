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

## Mixed Create workshop

250 adds sixteen powered seven-segment belts across the existing 192 moving cogs, sixteen stocked chests and eight motor-driven log, copper and slime bearing assemblies to the December workshop. The client counted 112 moving belt segments, eight running bearings and 192 spinning gears. Opposite signs cancelled in the initial aggregate angle. Subsequent checks sum absolute angles and verify change. Both saves of the station and moving tests are private.

Of 845 render-thread JFR execution and native samples during the 40 s movement window, 330 included Create or Catnip paths, 285 included SodiumByteBuffer.defaultRenderInto and 191 reached RegularImmutableMap.Values.get inside Create. The stack goes through BufferBuilder.nextElement during individual attributes. These are sample counts, not milliseconds or GPU timings. 251 had a different problem in warmup. A villager displaced the player and the readiness gate invalidated timing. Its stacks demonstrate CreateVertex.emit ran. Do not compare throughput from this attempt.

The adapter recognizes the seven chained writes in Create Better FPS 1.1.2. Only an exact vanilla BufferBuilder uses the packed vertex method. Other consumers keep the original per-attribute calls. Transformation, sprite animation, tint, mixed lighting, normal handling, ordering, batch reset and lifetime are unchanged. This uses existing entity and terrain formats and Metal uploads. Native Flywheel remains off. The sample concentration supports improving vertex writes before taking ownership of per-instance materials, transform and shadow data. Generating a separate Flywheel backend remains a separate experiment.

### Clean movement results

252 and 253 used separate clones of the saved 250 scene with the same hashes, probe, 1080p Balanced 1440 × 810 internal, eight chunks, DH and VSync off. The only writer switch was `-Dmcopt.create.scalar=true` for 252. Both had active DH uploads. Bring strays back into the side lanes before joining, keep AI active, wait for the camera and world, warm for 10 seconds, walk and sprint 40 seconds, return and settle again, then repeat capped. Each window included 800 grounded ticks, three turns, about 196 blocks and no missing centre chunks. No Metal validation or JFR. With the monitor asleep these are render intervals only.

| Writer / limit | Average FPS | Slowest 1% / 0.1% FPS | p50 / p95 / p99 / p99.9 / max ms | Over 5.556 ms | Process CPU |
|---|---:|---:|---|---:|---:|
| 252 original, open | 222.32 | 112.18 / 87.80 | 4.358 / 7.256 / 8.097 / 10.105 / 14.507 | 13.87% | 263.6% |
| 253 complete, open | 222.31 | 100.67 / 66.68 | 4.376 / 7.264 / 8.393 / 12.561 / 16.535 | 14.22% | 286.6% |
| 252 original, 180 | 179.88 | 119.75 / 86.86 | 5.538 / 6.166 / 7.334 / 9.407 / 18.458 | 45.35% | 231.2% |
| 253 complete, 180 | 179.96 | 128.23 / 96.21 | 5.538 / 6.033 / 6.693 / 9.086 / 14.106 | 46.18% | 213.0% |

Peak process footprints 5022 / 5158 MiB, peak system compressor 2196 / 2230 MiB, no swap, warnings or protective stops. Both saved and exited 0. The clean pair shows a benefit in capped tail times but no overall throughput benefit and worse uncapped lows. Natural entity variation remains. No GPU power comparison. Do not promote based on one pair. Keep the tested implementation and dispatch tests on backport/rc3-create-vertex at 8e09c4e. RC3 retains the established writer. The narrower experiment passed block and entity byte equivalence for all 256 channel values, custom-consumer checks, altered bytecode fallback, remap, native and runtime tests.

## Run 254 · stopped after clean exit

foam254 built and passed GPU, remap and production target checks. The standalone fall-noise readback matched 4096 positions across three integral offsets. The candidate shortens the main vertical noise cell while preserving descent speed, with periodic lattice corners. In captures 3–8 the inclined surface stays blue, but vertical moving white streaks remain. Treat this as provisional. Compare against 248 before choosing whether to retain it.

The corrected 171-block view in 254-9 matches 249-8 in framing. Both show three tiny lanterns, a faint longer post to the stone, and little visible connection on the single-pane example. No Metal-specific missing support established in these controls. The isolated roof and foliage in 10–13 did not clearly reproduce the personal bright outline. Review 14–15 for night colour next. Full-resolution local evidence in build/RC3-Review/index.html. Peak footprint 5634 MiB, compressed 2928 MiB, no swap or warnings. All dimensions saved and guard exit 0. No RC3 release.

## January 2 · night control

In 254-14 and 254-15 the default Purkinje control and zero both leave an unlit, elevated dark-oak silhouette. In the terrain crop x=400..1539, y=728..957, mean display-code luma rose from 50.09 to 52.01 while mean max-minus-min RGB rose from 30.83 to 38.71. These are 8-bit screenshot statistics, not scene radiance or a view of a lit town. Clouds move. The control affects colour but is not a substitute for exposure. Keep the upstream default pending evidence of a lighting error.

### 255–256 · falling sheet and near-surface split

255 held reflection tracing on and changed only the falling-foam term in a private shader. The white columns vanished in 255-4 and returned in the isolated signal in 255-5. They were strongest where the tall face shares one horizontal sample across a long sheet. In 256 a broader moving noise field bends the three detail bands across streamlines. The period is reduced before the fractional bend. Without that reduction the readback found differences at large translations. All 4,096 coordinates now match their translated copies on Metal (range 0.1696–0.8949). No change to Fresnel, SSR quality, flow speed or foam controls.

256-3 through 8 show the breakup in the tilted Rich Soil view and the open channel. The server confirmed levels 6 and 7. The slope retains its reflected colour. This addresses the white strips, leaving the near-eye discontinuity as a separate issue. At 105.87, 256-13 has sharp wedges and a flat field. Disabling SSR in 256-14 removes the wedges but leaves the field. At 105.82 the reflected walls cover most of it again. 256-16 is back in air. The new visibility mapping also exposed a clamp on the far end of the interval at 128 blocks. A high setting must respect this cap at both ends.

Both guarded clients saved all dimensions and exited 0. Peaks were 5,394 and 5,079 MiB footprint, 2,713 and 2,717 MiB system compression, no swap or pressure warnings. These captures are visual checks, not timings. No changes to the water-entry prewarm or Preview 2.

### 257 · make underwater visibility effective

The previous port scaled only the environment range carried by the shader frame. The near terrain and game geometry consumed the unchanged render range. 255-8/9 showed no useful change. Scaling water constants earlier in 256 changed the near view but capped only the positive endpoint. The corrected path applies one scale to the final vanilla water interval, respecting biome, player vision and view limit. Leave other fog starts and the 100% default alone. Share that interval with DH, without a second multiplier.

257-3 through 7 measured identical game and shader pairs. At 100%, 25%, 200%, 400%, then 100%, the ranges were (-8,96), (-2,24), (-10.667,128), (-10.667,128), (-8,96). At eight chunks both high values reach the view limit. The same wall visibly recedes into fog at 25% and clears at 200%. This corrects a control, without changing the default grade.

The separate experiment advancing near-eye rays to the clip plane recovered some wall reflections but left bands in 257-8 through 11, 14 and 15. Keep it experimental pending the refined hit test. 257 saved and exited 0, 4,825 MiB peak footprint, 2,683 MiB system compression, no swap or warnings.

### 258–259 · correct reflected depth at immersion

Near-plane coverage alone is insufficient. The surface can rasterize closer than the SSR segment's 0.05-block start cutoff. At grazing incidence a very short projected segment can also cover much of the world-space distance in its last sample. 257 advanced the start along the ray and 258 also changed range falloff to use the refined crossing. Both left flat stair steps. Neither change ships.

259 keeps the normal march, limits the normal bias to a tenth of the vertical eye gap up to the original 0.02, and fills missing coverage only inside 0.15 blocks of a submerged interface. Intersect the reflected ray with visible scene depth, refine and require depth agreement. Respect the SSR setting, finite reflection range, opaque depth, refraction and Snell window. Off-screen and sky samples cannot supply a hit. The air shader and prewarm are unchanged.

At eye 105.87, pitch 4°, 259-3 through 6 recover rippled walls instead of the cyan plateau. Standard deviation of 8-bit luma in the central 465 × 175 patch at (725,145) was 0.56, 0.57, 0.55 in 256, 257, 258, then 6.47, 4.68, 6.29 and 4.03 across four 259 frames. This measures returned detail only. 259-7 and 10 preserve the near-wall reflection at 105.82 and 105.88. Air returned at 105.92 twice. There are still small edge steps, and looking up 12° in 259-9 shows an extensive teal off-screen reflection fallback. Avoid claiming all angles are corrected. 259-12/13 cover the two flow angles.

258 and 259 saved all dimensions and exited 0. Peak footprint 4,722 / 4,867 MiB and system compression 2,552 / 2,970 MiB, no swap or guard warnings. Production checks covered 874 bytecode checks across 123 targets, 329 signatures and 156 stages for 89 programs. Timings require a separate clean run.

## Isolated factory experiment · 260–261

At 43cbf3a the vertex-only Metal replay reproduced 72,848 captured vertices across three workshop frames with at most 0.000003815 blocks position error, exact packed normals, UVs, colour and light. The two straight views each had 262 eligible submissions using five meshes. Reusable inputs were 12,384 bytes. Steady instance records would be 33,536 bytes in place of 1,070,592 bytes of expanded block data for that subset. This is an input-size measurement only. The game still draws the original buffers. The angled view had 48 eligible submissions. 200 animated-UV and 12 level-light submissions per straight frame were outside that replay.

Experimental branch 7ce8211 adds opt-in CPU expansion directly into the vanilla block builder. It preserves order and the vertex stream needed for the next frame's shadow blit. Original calls remain for shifted sprites and per-vertex world light. All captured block records matched exactly offline. The renderer and HUD passed 878 production checks across 124 mixins. 261 recorded 44 render-thread samples in RigidBatch.write. 112 moving belt segments and eight running bearings remained active across resource reload. 261-3/4 and the close-up 261-5 show the geometry in different poses. 260 and 261 saved and exited 0 with peak footprints 5,154 / 5,405 MiB and no swap or guard warnings. Keep GPU replay, CPU implementation and native Flywheel support as distinct milestones.

### 262–263 · walking, sprinting and turning in the same workshop

Two clones of 250, rigid261b production-remapped pair, Java 17 production memory policy, HD 1920 × 1080 at 75%, eight near chunks and DH active, VSync off. No profiler or Metal validation. 262 uses the original per-attribute calls. 263 uses the packed rigid path and the complete writer for remaining eligible draws. Each window follows ten seconds of warmup and contains all 40 seconds of movement, approximately 196 blocks and three turns. Nearest rank percentiles from raw intervals. Lows are reciprocals of the mean of the slowest fraction rounded up. CPU includes all client process threads.

| Run and limit | FPS | 1% | 0.1% | Median / p95 / p99 / p99.9 / worst ms | Over 1/180 s | CPU |
|---|---:|---:|---:|---|---:|---:|
| 262 original, 260 | 205.71 | 94.27 | 65.74 | 4.669 / 7.900 / 9.193 / 12.602 / 18.002 | 23.40% | 301.0% |
| 263 experimental, 260 | 208.49 | 102.71 | 84.55 | 4.706 / 7.551 / 8.873 / 11.371 / 12.443 | 22.88% | 272.4% |
| 262 original, 180 | 179.77 | 118.99 | 91.87 | 5.543 / 6.228 / 7.465 / 9.287 / 14.035 | 48.12% | 244.4% |
| 263 experimental, 180 | 179.98 | 124.67 | 97.64 | 5.551 / 6.083 / 7.032 / 9.153 / 12.806 | 48.90% | 235.1% |

Thermal state nominal. Peak footprint 5,146 / 5,020 MiB, compressor 1,418 / 1,347 MiB. Both started and ended with 324 MiB system swap, saved and exited 0. The high-limit pair improved mean by 1.35% and 1% lows by 8.95%. Capped 1% lows improved 4.77%, but median time and over-budget fraction rose slightly. The 263 capped path had 799 grounded ticks vs 800. The trials include spontaneous entity movement and DH uploads. One pair does not establish a perceptible gain in the user's factory or a change in GPU power or display cadence. Keep this off the release branch. A larger gain needs to address other workloads including UV-shifted belts and shadow data flow.

### 264–266 · recover the reflected floor after looking up

The original panorama intentionally skipped immersion. At eye height 105.87 and −12° pitch, a downward mirror ray can leave the screen entirely. The ordinary depth copy cannot resolve that part of the wall or floor. After looking down in 264, the existing two directional textures could restore the floor when turning back up. A finished-image source also retained bright specks. Reject 264's source. 265 failed on an implicit float3 to half4 constructor in the dynamically assembled shader. The first failed launch was stopped before measurement and saved normally. Static stage verification alone does not test that path.

266 uses the previous opaque colour and depth copies before the next capture, with the same finite ray range, exposure and parallax tests. Keep no borrowed texture pointer across submissions. The existing two panorama targets alternate. Prewarm the new pipeline with the air pass. Invalidate on level and medium changes, skip the first submerged image, require a fresh copy and suspend updates at depth. Side reflections and SSR settings still gate the feature. No CPU readback or additional persistent render target.

In 266-4 through 7 the floor and walls remained reflected after turning from 154°/35° to 154°/−12°. The persistent cyan spots of 264-5 and 264-14 disappeared. 266-10 returned to the same view after turns to either side. 266-12/16 returned to air and 266-13/15 re-entered at eye height 105.88. A thin horizontal strip remains on the wall at grazing incidence in 266-15. An unseen off-screen surface is still unavailable until the player has seen it. Scope that limitation separately from lost known geometry. The clean shader-only test copy changed just the water resource in the remapped 265 JAR. Rebuild for release. Runs 264–266 saved all dimensions and exited 0, peak footprints 4,863 / 4,831 / 4,813 MiB, no guard warning or additional swap. These are coverage tests. Measure entry pacing separately after final changes.
