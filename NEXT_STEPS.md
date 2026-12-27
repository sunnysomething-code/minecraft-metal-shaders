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

The version-specific HUD cleanup targets both NaturalSpawner scratch references and the particle selection workspace. The new renderer keeps exact coordinates pinned until mesh retirement. Check 119.log and 119-histofinal.txt for the targeted combined regression. Next use pack120.py and the pressure control at settled workshop and Nether poses, after reload and rejoin. Verify rounded and mismatch counters, visible geometry, belt operation and ownership. The launcher uses pos-build.nosync, not the ordinary build output.

Next use radial119.py with the core argument, HD enabled, a fresh run ID and the saved revision-dec27/core-before files. Only dh_far_fade.fs.metal differs from db58dded. Compare 102 at 24 210 -89 90 13 and 64 → 32 → 64 plus near level. Measure angular spread and both water boundaries. Restore the isolated core renderer and probe after exit. Keep the experiment out of the combined profile.
