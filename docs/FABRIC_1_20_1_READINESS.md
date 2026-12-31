# Fabric 1.20.1 release checklist

**RC2 remains a development preview.** The checklist below applies to RC1. The RC2-specific decisions are in the [investigation report](FABRIC_1_20_1_RC2.md).

| RC2 item | Status | Acceptance condition |
|---|---|---|
| DH texture axes, target load and far opaque pass | Verified | GPU readback and paired traces passed. Runs 193 and 194 matched the stepped forest route. After reload 194 returned to the same DH geometry and device allocation with no outstanding work. |
| Tower objects | Partially Verified | The 196 fixture passed removal, replacement and two clock hand angles. The personal tower has no exact local world copy. No detached geometry in this test. |
| Moving shafts | Verified | Matched reversal with fixed clouds and exposure isolated history lag. 224 reduced the worst opposite-direction difference from 29 to 4 on the measured faces. Preserve the full lighting pass. |
| Night colours | Verified | Three tint levels, saturation and reset match the intended upstream response. No global regrade. |
| Map calibration | Verified | 206 passed the cached travel route, map view and return without any in-route GPU drains. Actual readbacks stay synchronous. Measure uncached travel separately for frame pacing. |
| DH time to visible terrain | Partially Verified | Local preparation dominates measured upload time. Quantify the remaining worker delay separately from any server wait. No server testing authorized. |
| Tool Trims first-use stall | Verified | 212 confirmed a 20.264 ms crossbow lookup. 213 reused the two models during travel and returned fresh identities after reload. This addresses one cause of stalls. |
| Capped gameplay and streaming | Partially Verified | 225 finished new terrain travel. 230 completed both capped and open cached routes. Capped 1% and 0.1% lows were 103.02 and 82.66. Consistent 180 Hz remains a performance goal. |
| Preview binaries | Partially Verified | 228 and 229 produced identical renderer hashes. 230 used the full set outside Loom. Verify the independent extracted launch in the external verification record before testing. |

**RC1 controlled single-player testing recommended.** All essential RC1 local gates passed. See the [RC1 verification record](FABRIC_1_20_1_RC1.md) for the precise scope and hashes. Earlier records inside the immutable ZIP predate its launch test.

| Requirement | Status | Evidence or next condition |
|---|---|---|
| Java 17 production build and remap | Verified | Renderer da22b88c passed 867 production checks. Earlier builds b73ff01d, f80a7edb and bbe52ec0 passed 864 production checks across 122 targets, including 266 raw GL and 3 indirect DH dispatch checks. |
| Native library and archive integrity | Verified | ARM64, 329 matching JNI exports and 46 access rules. The installed native payload matches the checked library. |
| Shader compilation | Verified | All 45 reference and DH variants compiled and linked in the earlier sweep. The changed final pass was recompiled and linked. |
| Visual parity and settings | Partially verified | See the parity matrix. Moving translucency and emissive layers have representative controls. 156 verified 167 base option conversions and persistence. 159 verified the wet film slider in game and matched reset to the initial view. Some individual overrides and display EDR remain unverified. |
| High-altitude ocean extent | Partially verified | Run 121 corrected square coverage at 32 and 64 chunks and retained the near and far water fixes. The short-radius boundary remains visible. 135 reduced the separate near-distance shaft line and wet artifact at sunset. One shafts-off reflection control exceeded the brightness threshold. Retain motion and short-radius checks. |
| Compact terrain precision | Partially verified | M6 decode readback and 120 live reuse passed with no rounding under turnover. Simultaneously pinning all 25,088 dictionary entries still limits further exact insertions. |
| Native DH 3.4.0 integration | Partially verified | Both LOD layers and dimension changes passed selected scenes. Runs 123–124 verified geometry ownership across dimension changes and rejoin. Shared indices reduced the matched first Nether endpoint by 273.62 MiB. Check long-distance generation and town-scale geometry. |
| Create, Copycats and Railways | Partially verified | Rotating fixture, reload, masked configuration and tutorial scenes passed. Runs 100 and 103 verified powered belt transport in Create and the combined profile across reload and rejoin. Run 103 verified 12 motor and cogwheel assemblies with relighting and dimension travel. 146 verified two linked moving carriages, persistence and station UI. 148 verified a fresh curve and large bearing through rejoin. 149 and 153 verified the bearing through reload. |
| Combined client | Partially verified | December 27 profile passed startup, exact pack selection, fullscreen, NoodleChecklist clipboard and Starry inventory checks in 117. Runs 122–123 verified the NoodleChecklist 0.3.2 chest and placed Sophisticated Backpacks scans with sufficient and insufficient quantities. Loading a mod does not establish full functionality. CPM exercised project editing and an independent reopen in 142. Test migrated Xaero caches, pack-specific entity models and editor extensions. |
| CPM editor project round trip | Verified | 143 checked paired input, undo, redo, asynchronous save, independent archive contents and fresh-editor reload. 141–142 exercised the preview panels. OS picker and export outside this check. |
| Exposure recipe integration | Failed | Exposure 1.9.24 calls a missing Fabric method during JEI registration. Both the Fabric implementation and Create developing helper contain only constructors. Check a compatible upstream correction before changing gameplay. |
| Native abort investigation | Partially verified | Run 91's Catnip failure is fixed. Run 94 intercepted unsupported dispatch before and after rejoin. The caller in the separate multiplayer report remains unknown. |
| Memory and resource retirement | Verified | See runs 168–173 in the [memory profile](FABRIC_1_20_1_PROFILE.md). Scoped to the tested configuration. Historical low-swap incidents and mandatory safeguards remain documented. |
| System memory safety | Verified | See runs 168–173 in the [memory profile](FABRIC_1_20_1_PROFILE.md). Scoped to the tested configuration. Historical low-swap incidents and mandatory safeguards remain documented. |
| Two hours of active gameplay | Verified | Run 118 completed 25 cycles in 7205.6 active seconds with 40fb09a2 and HUD 7d9a1e74 on the updated pack. Saved and exited cleanly. Duration only. System pressure was not recorded. Targeted guarded evidence is recorded separately for 168–173. |
| Performance | Verified | Run 173 passed both 60 s pacing controls against 125. Additional cross-renderer comparisons remain optional. |
| Private ZIP assembly | Verified | RC1 reproduced twice from fixed inputs. The restored JAR hash equals the 171 renderer tested in 173 and 175. Clean-room recompilation is outside this result. |
| Multiplayer interoperability | Blocked | Requires separate permission. Local rejoin and tutorial checks do not test server content. |

## Release decisions after the December 28 regressions

* **Essential stability and packaging.** Run 118 established duration on the earlier build. Runs 168–173 covered changed lifetimes, system pressure and pacing. Run 175 passed on the independently extracted candidate.
* **Rendering.** Runs 148–153 covered moving glass and water, temporal cuts, custom entity layers and production atlas uploads. The coastal raw warning persists. Preserve the failed observations and the localized-gradient review. No missing upstream lighting algorithm has been established.
* **Important compatibility.** Larger moving Create assemblies and two-car Railways trains passed the defined workflows. CPM project persistence, equipped previews and selected entity materials passed. Fresh Xaero caches were exercised. Migrated caches remain a separate compatibility check.
* **Minor or conditional.** Track short-radius visibility from high above water separately from a discontinuity at normal gameplay altitude. A finite draw radius is expected. Physical EDR headroom above 1.0 requires suitable hardware.
* **Optional performance.** Native Flywheel instancing, extra presets for benchmarking and MetalFX are not release gates. Update matched performance measurements if a shipping configuration changes frame pacing.
* **Third-party issues.** Exposure recipe registration and the Ad Astra online station directory have independent failure paths. Keep diagnostics out of the player configuration.
* **Multiplayer acceptance.** The historical LWJGL abort is unassigned. Check server-specific content and live transitions only with separate approval. Single-player evidence cannot resolve that incident.

## Local sign-off checks through 175

Close each row on the stated evidence. Preserve completed checks across unrelated changes.

| Gate | Current evidence and remaining acceptance test |
|---|---|
| Normal memory • Verified | Runs 168–173 passed the targeted Java 17 profile in the memory report. Four factory reloads, dimensions, bearing reload, five matched rail rejoins and both pacing controls passed. Keep safeguards active. |
| Trains • Verified | 146 passed assembly, actual movement, curve after rejoin, lit transparent bodies, bogeys, persistence and station interaction. 148 rendered both ends on a newly placed connection before rejoin. A six-frame camera pan followed actual train movement on the curve. Cab driving and schedules are outside this rendering check. |
| Large Create motion • Verified | 148 verified the 17-block assembly, lights, glass, chests and diamond Copycats after rejoin. 149 passed reload at matched angles with continued motion. No persistent stall observed. 171 confirmed moving materials with on-demand models. |
| Entity layers • Verified | CPM project round trip and 146 day/night equipment, holiday textures, conductor, jumping slime and spider eyes passed selected views. No custom entity emissive maps or CEM definitions in the eleven file packs. 150 verified custom EMF geometry and ETF emission. 152 confirmed removal in daylight and darkness after reload, with no unsupported dispatch. Scope is the selected packs and representative controls. |
| Temporal and DH • Verified for the stated gameplay scenes | PBR, GI and near seams have positive controls. 148 exercised motion across layered glass, the coast, ice and finite 32/64 coverage. Short-distance cutoff follows the radius. 150 verified TAA cut and recovery on scale changes, teleports and dimension changes. Settled views and consecutive pans show no conspicuous straight seam, sustained trails, missing in-radius coverage or stale history in these scenes. Raw reflection test still fails on 135-4, 136-3 and the Auto pan. Classified as a minor limitation on the evidence in the parity report. Retain as regression coverage. |
| Final build • Verified | Two byte-identical assemblies at e1a1171. Two independent extraction methods, identical production hashes, and a successful guarded run 175 with all four extracted files, reload, rejoin, two saves and exit 0. |

Only multiplayer interoperability and reproduction of the reported server abort need eventual separately approved server access. Keep them open outside local sign-off. Native Flywheel, MetalFX, alternate DH versions and additional performance tuning are optional. The finite LOD distance itself is expected. Exposure JEI registration and the Ad Astra directory dependency are separate upstream issues.
