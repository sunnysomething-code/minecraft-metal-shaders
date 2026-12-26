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

111 has the first corrected reload adapter (80583c2b), pack110.py and the pack109 probe. See BACKPORT_STATUS.md. Finish the diagnostic reopens, collect live heap paths and save. Before another production run move trace109.jar out of the isolated mods directory after verifying its digest. Check there is one renderer only. Verify the corrected adapter with the ordinary c704c2b6 renderer. Track stopped servers independently from the fixed shader and target growth. Continue with a controlled long run only after short regressions.

Next, test the isolated radius106.py 106 core with METAL_PROBE_HD=1. It stages a diagnostic copy of c704c2b6 with just the DH far fade changed to horizontal radial distance. The single stage compiled and linked. Match 102 at 24 210 -89 90 13 and 64 → 32 → 64, including near level. Quantify angular extent, compare near seam and dark stripe, inspect forest and water. No production shader change pending evidence. Restore the ordinary renderer in the isolated core after testing. Never ship probes or diagnostic variants.
