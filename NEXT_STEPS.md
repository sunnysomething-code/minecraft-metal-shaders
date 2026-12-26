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

112 passed three reopens with only the current integrated server surviving full GC. See 111-pathsb/c/f.txt in the local evidence for the before paths. Do not use 111-pathsd.txt (stale binary). 109 and 111 had diagnostic renderer traces. Only the normal renderer remains staged. Next test the 3.7.2 Trinkets reader fix in the combined profile with fresh ID 113. Check the Hybrid Aquatic buoy streams, client-level owners and pack reloads. Monitor live and cached ZIP resources, program count, attachments and Metal allocation. Keep the heap at 6 GiB.

Next, test the isolated radius106.py 106 core with METAL_PROBE_HD=1. It stages a diagnostic copy of c704c2b6 with just the DH far fade changed to horizontal radial distance. The single stage compiled and linked. Match 102 at 24 210 -89 90 13 and 64 → 32 → 64, including near level. Quantify angular extent, compare near seam and dark stripe, inspect forest and water. No production shader change pending evidence. Restore the ordinary renderer in the isolated core after testing. Never ship probes or diagnostic variants.
