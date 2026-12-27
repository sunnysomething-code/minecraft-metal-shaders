# Fabric 1.20.1 continuation

**Personal testing is blocked.** Keep the current backport branch, isolated profiles and disposable worlds. No multiplayer. The original NoodleBox profile is read-only for mod, pack and relevant settings comparisons.

* Runs 91–94 fixed the Catnip blit abort, stencil masks and owo blur. Ponder UI and the supported GL dispatch checks passed. The separate multiplayer caller remains unknown. See the GL audit and BACKPORT_STATUS.md.
* Runs 96–98 isolated a stale light cache in Create Better FPS 1.1.2. The per-batch fix passed 27,288 comparisons including reload. Preserve zero light from adjacent opaque blocks. Both disposable fixtures are restored.
* Run 99 verified the extracted private assembly from 5226a3e outside Loom. Run 100 passed powered belt motion and persistence in the Create profile. Run 102 removed the far ocean dark stripe. The short-radius square extent remains visible. Run 103 passed combined belt and stationary workshop checks. Next test moving railway trains, larger mobile builds and a matched standard renderer scene. Do not hide Exposure's missing JEI implementation.
* Use `.gradle/backport-local/launch.nosync` for logs, commands and settled images. The isolated launchers in `.gradle/backport-local/noodlebox-test.nosync/production` include pack96.py for the full pack, pack100.py for Create alone (use beltcheck, the fixture already exists) and pack93.py for uninstrumented lighting with UI checks. Use the pack argument for the combined copy, create for the focused profile and fresh run numbers. Do not time runs with validation, export or tracing enabled.
* Follow docs/FABRIC_1_20_1_READINESS.md. Keep the run 118 duration pass scoped to those builds. Reassess memory trends, settings and performance on changed builds. Keep 89–90 as historical results. Use Astra High for remaining rendering and native work.

## Recovery on December 26

103 ended on request and 104 completed with a normal save. See BACKPORT_STATUS.md for shader reuse, the ModernFix owners and the corrected Nether pose. The 104 handover archive, saved hashes and 103 partial journal are local evidence.

Run 105 exhausted the Java heap on the twelfth reload. The route timed out, the JVM exited 143 after a shutdown request, and its sampler exited. Keep the 105 evidence including 105-saved-world, 105-roots.jfr, 105-growth.jfr, 105-shutdown-threads.txt, 105-histo12.txt and its incomplete command. Run 107 hit a probe-only MixinTargetAlreadyLoadedException before startup. Do not repeat the TrackedTargets injection.

## December 27

112 confirmed the stopped fake-player fix. 113 and 114 isolated remaining ZIP readers. 114 passed 12 stationary workshop reloads. Keep the JFR and private heap paths local. Inspect the ModernFix worker ThreadLocal list holding FallbackResourceManagers and the three third-party client-level paths. 114 saved and exited. See BACKPORT_STATUS.md.

115 failed on a missing fullscreen monitor and 116 at mixin application. 117 passed the updated profile regression. 118 completed its 7205.6 active seconds and saved normally. See BACKPORT_STATUS.md for metrics and live heap paths. Keep 6 GiB and use production/pack-dec27 for subsequent combined work. Preserve production/pack, revision-dec27/run118 and the associated manifests. Do not overlap clients. Use the readiness gate including Grand Teleport. The launch directory holds the numbered logs, samples, screenshots and heap evidence. Never distribute these.

119 and 120 passed the targeted lifecycle and coordinate reuse tests. See BACKPORT_STATUS.md for residual title owners, the second Nether return and the fully pinned limit. Run 121 verified the horizontal radius change and the isolated core has been restored. Do not reuse the diagnostic shader variant.

Run 122 uses pack122.py, cd8b4450 and HUD 5e61a215. Verify the production fade and the updated clipboard storage scan with a temporary disposable fixture. Then compare multiple Nether visits to 256 77 32 135 16 and returns to the identical factory pose including delayed samples and rejoin. Use explicit dimension commands, never a bare server tp from the Nether. Verify all dimensions saved. Keep the newest revision-dec27/COMPATIBILITY.md local.

122 saved all dimensions. Chest scan passed. Subsequent returns settled at 1886.55, 1886.67 and 1886.67 MiB, dropping to 1193.94 on rejoin. Use pack123.py 123 pack at 1920×1080 with Metal validation, all packs, Grand Teleport and 6 GiB. Measure DH wrapper lifetimes and requested bytes across pressure, Nether, factory, End and rejoin. Compare idle and active retirement, probe backpack scans and outstanding controls. Keep logs private.

123 identified retained DH vertex and index data and passed the placed backpack workflow. 124 uses pack124.py with the same pack123 diagnostic probe and the separately verified indices124-build.nosync renderer 3e18c828. Matched travel, index comparisons, retirement and rejoin passed. This is the new combined candidate. The normal build output still has the previous candidate. For subsequent tests use pack124.py with the indices124 build until the next verified build. Use an independent bounce and cave lighting comparison with repeated controls. Temporary lighting test at 640 210 -505 uses a stone floor and concrete wall, x628–652 y208–219 z-518 to -500. Clean up disposable blocks and restore exposure 0, light2 1, bounce and caveLight 100, time 2000 before normal stop.

124 passed the independent bounce and cave measurements and the temporary two-colour BetterNether mould test. Both fixtures removed and shader controls restored. Check the weather route beginning with 124-49 then final ownership and save. 125 is reserved for a validation-off production measurement on the same candidate, using METAL_PROBE_TIMING=1 with pack125.py 125 pack. GL tracing and DH logging removed. Combined pack, all selected packs, 1920 × 1080, 12 chunks, 24 105 -89 170 10, clear 2000. Record effective radius, scale, a fully settled 60-second window on Auto, then Native and return to Auto. Preserve all warmup exclusions. Use frame_report.py with activity CSV and interval files. Do not combine previous-profile and updated-profile timings or run builds during sampling.

124–125 saved and stopped. Keep the timing intervals, sampler, lighting controls and coast captures. Run 126 is the validation-on test of the separate volume126-build.nosync candidate 6f0d0509. Check the new DH depth inputs to the HDR volume against the run 124 sunset controls, radii, weather and factory. Do not distribute until checked. Compare x610–777 across the line y=667−0.179(x−600) on 1920×1080 captures. Verify actual resolution first.

## December 28 — memory stop rules take precedence

Never launch a raw pack script. Check tools/backport/memory_guard.py first, require normal pressure and no other Java process. Both previous low-swap reports match the isolated clients. No large dumps or parallel builds. 127 ended 137 after the last route, without a confirmed save. The current visuals are experimental. Preserve 126 and 127, especially 127-10 and the rain controls after the belt.

128 and 129 use the same context127 7378c4fa renderer, guarded helper, 6 GiB heap, all selected packs, and 1080p factory. First compare bounded physical footprint with Metal API validation on (128) and off (129). Collect lightweight vmmap summaries only in healthy states. No prolonged test until per-frame growth has an explanation. The helper monitors the guard heartbeat in addition to normal stop. Keep all logs private.

128 stopped safely by the warning guard on a pack refresh. The initial and reloaded resource lists were byte identical including all 11 file packs. Skip the redundant reload for the factory comparison. Use 129 without Metal validation, 130 with, otherwise identical, idle cutoff 145 s, hard limit 178 s. Collect two vmmap summaries ~50 s apart where healthy. Never treat RSS alone as a guard.
