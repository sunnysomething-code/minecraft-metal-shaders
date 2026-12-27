# Fabric 1.20.1 continuation

**Personal testing is blocked.** Keep the current backport branch, isolated profiles and disposable worlds. No multiplayer or access to the original NoodleBox installation.

* Runs 91–94 fixed the Catnip blit abort, stencil masks and owo blur. Ponder UI and the supported GL dispatch checks passed. The separate multiplayer caller remains unknown. See the GL audit and BACKPORT_STATUS.md.
* Runs 96–98 isolated a stale light cache in Create Better FPS 1.1.2. The per-batch fix passed 27,288 comparisons including reload. Preserve zero light from adjacent opaque blocks. Both disposable fixtures are restored.
* Run 99 verified the extracted private assembly from 5226a3e outside Loom. Run 100 passed powered belt motion and persistence in the Create profile. Run 102 removed the far ocean dark stripe. The short-radius square extent remains visible. Run 103 passed combined belt and stationary workshop checks. Next test moving railway trains, larger mobile builds and a matched standard renderer scene. Do not hide Exposure's missing JEI implementation.
* Use `.gradle/backport-local/launch.nosync` for logs, commands and settled images. The isolated launchers in `.gradle/backport-local/noodlebox-test.nosync/production` include pack96.py for the full pack, pack100.py for Create alone (use beltcheck, the fixture already exists) and pack93.py for uninstrumented lighting with UI checks. Use the pack argument for the combined copy, create for the focused profile and fresh run numbers. Do not time runs with validation, export or tracing enabled.
* Follow docs/FABRIC_1_20_1_READINESS.md. The two-hour active lifecycle run, memory trends, settings matrix and performance profiling remain open. Keep 89–90 as historical results. Use Astra High for remaining rendering and native work.

## Recovery on December 26

103 ended on request and 104 completed with a normal save. See BACKPORT_STATUS.md for shader reuse, the ModernFix owners and the corrected Nether pose. The 104 handover archive, saved hashes and 103 partial journal are local evidence.

Run 105 exhausted the Java heap on the twelfth reload. The route timed out, the JVM exited 143 after a shutdown request, and its sampler exited. Keep the 105 evidence including 105-saved-world, 105-roots.jfr, 105-growth.jfr, 105-shutdown-threads.txt, 105-histo12.txt and its incomplete command. Run 107 hit a probe-only MixinTargetAlreadyLoadedException before startup. Do not repeat the TrackedTargets injection.

## December 27

112 confirmed the stopped fake-player fix. 113 and 114 isolated remaining ZIP readers. 114 passed 12 stationary workshop reloads. Keep the JFR and private heap paths local. Inspect the ModernFix worker ThreadLocal list holding FallbackResourceManagers and the three third-party client-level paths. 114 saved and exited. See BACKPORT_STATUS.md.

115 is reserved for the extended stability route, renderer 40fb09a2 and HUD b8e2d604. Use pack115.py, all packs, shot, beltcheck then active_route.py 115 --interfaces --extended --minutes 120. Check 115.log, 115-active.log and 115-activity.csv before taking any action. Never overlap clients or duplicate the driver. Verify route_report.py --retirement and lifecycle_report.py with --live during the run. On interruption use 115.end-route then control stop after the driver exits. Confirm all dimensions saved and normal exit. Do not alter the tested binaries or settings during the run. Keep the 6 GiB heap.

After the active run, refresh the isolated core radius106.py diagnostic against the latest renderer and use a fresh ID with METAL_PROBE_HD=1. Stage one renderer only under its normal filename with just the DH far fade changed to horizontal radial distance. The single stage compiled and linked. Match 102 at 24 210 -89 90 13 and 64 → 32 → 64, including near level. Quantify angular extent, compare near seam and dark stripe, inspect forest and water. No production shader change pending evidence. Restore the ordinary renderer in the isolated core after testing. Never ship probes or diagnostic variants.

## Updated pack supersedes run 115

115 failed on a missing fullscreen monitor. 116 failed at mixin application. 117 passed the targeted updated pack check and saved normally. See the end of BACKPORT_STATUS.md. Read only the new production/pack-dec27 disposable copy for future combined tests. The local revision-dec27/COMPATIBILITY.md records all current versions and hashes. Keep production/pack intact. Run 118 uses pack116.py 118 pack and the extended 120-minute route including the clipboard fixture. Check 118.log, 118-active.log and 118-activity.csv before intervening. Never overlap clients. For a stop, create 118.end-route, wait for driver exit, then issue control stop and verify save and process exit. Verify the route and retirement report, compare GC and resources at matching reopens, inspect graphics and resume terrain and horizon work. The personal profile remains read-only.

During 118 the separate pos-build.nosync renderer db58dded passed CPU and M6 readback checks. Stage it only after the existing JVM exits and the 118 evidence has been recorded. Test a pressure sweep, visual regressions and the delayed release path in game. Keep 40fb09a2 as the comparison. Verify the SHA before starting the isolated pack-dec27 launcher. Preserve revision-dec27/COMPATIBILITY.md as the 117/118 baseline before generating another manifest.

118 passed cycle twelve. Use route_report.py --live --owners --retirement for the current evidence. At completion drop --live. The separate unlaunched core experiment radial119.py stages a db58dded derivative with only dh_far_fade.fs.metal changed under the normal filename. Keep the diagnostic out of the combined profile.
