# Metal Shaders RC1 verification

**Decision on 29 December 2026** — Ready for controlled single-player acceptance in a separate profile on the tested M6 Mac mini. All essential local checks passed. This record closes the extraction check in the checklist frozen inside the ZIP. Multiplayer has no approval or sign-off.

## Identifying this build

Packaging commit `e1a117188f42d8ed0d7dc751ed554cb02ad4fea7`. Minecraft 1.20.1, Fabric Loader 0.19.5, Fabric API 0.92.13+1.20.1, Distant Horizons 3.4.0, ModernFix 5.25.2+mc1.20.1, ARM64 Temurin 17.0.21.1+2. Use the arguments in PROFILE.md and the mod actions in COMPATIBILITY.md.

| File | SHA-256 |
|---|---|
| Metal-Shaders-1.20.1-M6-RC1.zip | `b3ed07128b9eae91afadcc8284043723fed6556b7da1671e868c5d4bf8727cc8` |
| metal-2.0.1-alpha+mc1.20.1.dev.jar, locally assembled | `da22b88cbee5114e897556f018ea368c8299af0e16e377f8a7b343ada5458f3b` |
| mcopt-metal-axiom-0.1.0.jar | `b57a5882e347135dcaa0025fa262c66a877bcb95e3d8347c74149084436d5c6b` |
| mcopt-metal-hud-0.1.0.jar | `0feff54563854fe709c18ba2007c9220b704736ca8de2fe50a041e30a89dd5c5` |
| mcopt-metal-maps-0.1.0.jar | `fd34cbf35ceecd293c7b012cfe05e219a42b1c2eff60fb574cc717d50f5149d7` |

Two ZIP assemblies from the fixed inputs were identical. Extraction using macOS unzip and Python zipfile produced identical runtime files. Offline assembly worked with both the Gradle cache and flat library layout. It rejected a modified core and missing libraries and preserved a different existing output. Reproducibility covers assembly from these inputs. No claim about fresh compilation on another toolchain.

The portable ZIP omits external binary payloads. Use the assembled renderer directly under renderer/ in the local copy. The three adapters go into the same separate mods directory. Keep the assembled copy local. Recheck the hashes before use. No private automation helper, third-party mod, save, resource pack or diagnostic log is included.

## Runtime evidence

* The 132 source mod JARs and 11 pack ZIPs matched the December 27 inventory. The isolated setup matched all 130 production hashes, including the renderer and three adapters. The separate test helper was excluded. ARM64 library, 329 JNI exports, 46 access rules and production metadata passed. The same renderer previously passed 867 production checks.
* Run 174 failed in the private ZIP counter when its required module access was omitted. The first world saved. Run 175 restored only that test permission. The four release binaries stayed byte-identical. No test flag or probe is needed for normal play.
* Run 175 copied all four files from the independent extraction into the isolated Fabric instance. The Apple M6 device, on-demand model property, native shaders and DH were active at 1920×1080. Metal validation was off. All three views settled at the intended camera with zero missing sections, an empty chunk queue and 201 DH draws. Readiness took 11.731 s on first entry, 9.448 s on reload and 11.750 s after re-entry from the start of its camera transition. Both entries included Grand Teleport.
* All three checks found seven moving belt segments sharing one controller. Settled captures showed aligned shafts, cogwheels, block materials and snowy distant terrain. Both world baselines had one observed server, five ZIP streams and zero pending or deferred GPU work.
* Guarded exit 0. Two of two worlds saved. All 32 samples were normal. Peak footprint 5874 MiB, RSS 4412 MiB and system compressor 2655 MiB. Swap 335 MiB throughout. No Metal command failure. The only new error text against run 168 was a version-check timeout. No client remained running.
* This was an extraction smoke test. Repeated reloads and reopens are covered by 168–173. The 7205.6-second duration result belongs to the earlier build. See the run 173 comparison in BENCHMARKS.md for pacing.

## Limits and acceptance scope

Keep the six exclusions and two updates in the manifest. Use a disposable world, fresh map cache and a separate profile. Check the familiar factory, snow, interiors and coastal routes. Stop and save if macOS indicates pressure. Preserve the original profile for rollback. The guard and automated shutdown are development tools only.

Finite DH coverage can be visible at altitude. Local reflection gradients still exceed some sunset diagnostics. Physical EDR above reference white, migrated map caches and certain editor extensions remain unverified. Exposure's JEI recipe error and existing third-party model warnings remain separate. Optional Flywheel acceleration and MetalFX are outside this decision. The historical multiplayer LWJGL abort has no established cause. Server acceptance requires a separate decision.
