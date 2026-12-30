# Fabric 1.20.1 rendering evidence

**Single-player release candidate.** This record separates behavior observed in settled images or device tests from code that has only been ported. Runs are local single-player tests on an Apple M6. Capture numbers identify private test records. No world data is bundled.

## Reference and scope

The reference is GaelQuinta/minecraft-metal-shaders v2.0.1-alpha, commit `471a0eb0a39d0a0667df297e8c32388ac4ae83bd`. The option declarations and value conversion match that tree except for the Wet darkening percentage base corrected in build 156. The settings screen and render hooks have changed for 1.20.1. A source comparison of mcopt shader resources found changes to compact terrain decoding, DH integration, post-process haze and horizon blending. Compilation checks alone cannot establish image equivalence.

Run 68 enumerated 168 options on 12 pages. A control appearing on screen counts as UI coverage only. Runs 15–20 exercised changes and persistence across restarts. The harness waits for the end of Grand Teleport, the expected camera pose, visible section drainage, stable LOD draws and a temporal settling window before comparing frames. A camera move invalidates a comparison.

| Area | Evidence | Remaining verification |
|---|---|---|
| Presets and looks | Quality, Ultra, Performance and Balanced selected. Storybook, Natural and Epic changed the same view in 68-12 to 14. | Build 156 checked base catalogue persistence across four fresh JVMs. The optional DH choice was not registered in this standalone check. |
| Directional and local light | Corrected world-space normals and duplicate Create shading. Runs 78–81 cover gears, shafts, motor, bearing, moving log, Copycats, snow golem, held torch and sword. | Runs 97–98 verified genuine dark corners at an adjacent log and 27,288 packed-light samples after fixing stale Create Better FPS light. 146–152 covered large moving contraptions, lighting and animated entities. |
| Occlusion and indirect light | Baked vertex occlusion and the original bounce and ambient terms remain. Run 124 used fixed exposure and matched diorite patches. Bounce raised red by 11.19 levels vs 0.08 early-model control drift. The cave minimum raised blue by 70.41 in a sealed room. | Run 135 on/off/on/off/on at a fixed concrete recess gave left corner 82–84 vs 133–135, right 26–27 vs 51–52, center 75–77. Both occlusion responses verified. No separate path-traced GI claim. |
| Shadows | Moving and static shadows visible on the platform and through windows. | Run 103 verified coloured glass shadows and PCSS at Auto and Native, including reload. Compare shadow resolution, distance, cloud and entity controls separately. |
| Water, reflections and translucency | Coastal views from two elevations, underwater kelp and light shafts, ice variants, glass and rain. Near water and LOD water both draw. | Run 86 isolated reflection strength and SSR. Check swell, caustics and sorting in motion. |
| Atmosphere and weather | Clouds, dawn, sunset, stars, rain and snow observed in runs 68 and 79. End sky and daylight return in 81. Earlier Nether cameras were inside terrain. Run 103-70 verifies a Nether lava cavern from open air. | Check time-lapse continuity, lightning and individual cloud controls. |
| HDR and post-processing | Both scene formats exercised. Run 82 varied bloom and EV in a settled scene. Mean central luma was 119 at −1 EV and 166 at +1 EV. | Run 127 reported 1.0 display headroom. Verify actual EDR output on a capable display separately from SDR readback and compare exposure modes. |
| Materials | The supplied packs contained no matching maps. A temporary LabPBR fixture in 82 loaded one normal and one specular map. The PBR, emission and normal controls changed the corresponding test patterns. | 141 isolated specular strength at Auto and Native. Minimum response 56.07 levels, maximum drift 0.40. Master-off control below 0.16. Entity emissive textures remain separate. |
| Temporal reconstruction | Native and reduced world targets, adaptive scaling and full-size UI exercised. Run 81 progressed from 854×480 to 1920×1080 with a 1536×864 world. | Quantify disocclusion, ghosting and motion blur. The reference compares scales to MetalFX in help text. No MTLFX implementation was found in its Metal module. |
| DH 3.4.0 | Native indexed opaque and translucent draws, fade callbacks, fog and water observed. Runs 68 and 79 compare 32 Performance and 64 Balanced. Run 81 crosses dimensions. | Run 86 reduced the median near ocean step by over 85% at both radii. Run 102 removed a dark line where water extends past the seabed at both radii. Run 121 measured the radial fade at 64 and 32 chunks. Angular spread fell to 0.006–0.007 and 0.024–0.031 of the radius respectively. A finite edge remains visible from altitude, especially at 32 chunks. Check sustained generation, distant shadows, additional radii and seam motion. Newer DH releases have no established advantage in these tests and are unverified. |
| Performance controls | The companion benchmark report records different internal sizes and effective DH distances, with validation off during timing. | Runs 89–90 compare the haze fix with a same-session control. Run 173 verified both scales on the candidate. Longer thermal behavior remains unmeasured on this build. |

## Implementation status against the reference

| Classification | Scope |
|---|---|
| Implemented and verified in the stated checks | Menu enumeration, selected preset persistence, normal-space correction, separate SSR and reflection strength changes, and the exposure response measured above. |
| Implemented and partially verified | All broader visual categories above. Most still lack matched comparisons for every control. |
| Minor visual limitations | High-altitude finite coverage and localized sunset reflection gradients. See the later motion and radius checks below. |
| Missing | No additional missing upstream effect has been established by this audit. Untested settings remain open. |
| Hardware-dependent | Display EDR and sustained performance under thermal pressure. |
| Version-specific | The 1.20.1 settings screen, compact vertex decoder, LOD hooks and compatibility adapters differ from the reference. Do not infer a MetalFX requirement from tooltip text alone. |

## Remaining visual evidence

| Area | Gap type | Decision |
|---|---|---|
| Light and shadow | Verification | The 135 corner controls, 124 indirect-light controls and 103 coloured-shadow tests isolate real responses. Run 139 verified the ice workshop lights and moving gear groups after the new DH lighting changes. Prioritize visible failures over new lighting algorithms. |
| Ocean and atmosphere | Corrected defect with a remaining measurement issue | 126 treated distant surfaces as sky in the volumetric pass. 135–136 show the corrected surface path. Two of the raw checks include strong localized reflection gradients. The measured response spanning three quarters of the boundary stayed below five levels in both captures. Retain the raw warnings. 148 covered the moving surface and short radius. See the sunset motion review below. |
| PBR, water and temporal effects | Verification | 141 verified specular strength at fixed exposure and cloud lighting. 148 and 150 covered moving glass, water, scale changes and cuts. The current pack has no matching terrain PBR maps. A synthetic map only tests the implementation. |
| Display HDR | Hardware | Scene-linear rendering and the SDR companion image are testable here. Physical output above reference white is unverified at the observed display headroom. |
| Native acceleration | Platform and version | Preserve the measured shared-index and shader-stage improvements. Hardware-specific options remain conditional. No independent MetalFX requirement was found. |

## Compatibility and release holds

* The 132-entry installation inventory distinguishes unchanged files, adapters, version updates, replacements and holds. Loading a mod does not certify every rendering branch.
* Run 93 covered the Steam and Rails configuration screen, six actual Railways and Ponder icons, the owo 0.11.2+1.20 blur shader and three Ponder tutorials (mechanical bearing, belts and train assembly). Runs 100 and 103 measured belt transport in focused and combined profiles across reload and rejoin in a world. 146 and 148 verified moving two-car trains including a bend and reopening.
* Create uses Flywheel's standard rendering path. Its instanced OpenGL backend has no native implementation here. Test the same moving machine at several instance counts before considering a new backend.
* Entity verification scope after 145. The 11 selected file packs supply minimal armour, holiday horse armour, llama, boat and chest textures, and backpack textures. ZIP inventory found no EMF or OptiFine CEM models and no entity emissive PNGs. The glowing ore overlays contain CTM assets. ETF recognized the _e suffix. Use the equipped entities and mod layers for actual pack checks. A separate synthetic model or emissive control would cover the loader only.
* The isolated profile exercised Axiom's composite, selection and editing paths, fresh Xaero map caches and Chipped glass with Athena. Run 89 captures 4 and 5 show terrain, coastlines, markers and controls on the settled fullscreen Xaero map. Check third-party editor extensions, migrated map caches, pack-specific connected textures, JEI integration and entity models independently.
* The previous native abort reached LWJGL's fatal handler. The triggering operation remains unidentified. A separate local abort in Catnip’s framebuffer copy was reproduced and corrected. Run 92 verified the Ponder 1.0.91 configuration mask and the return to normal rendering after a reload. MaLiLib shader program calls still require review.
* The HUD adapter preserves Armor Model API radiantBurn target-zero blending and routes Moonlight map mips to Metal. Run 83 checked the transformed upload and every texel in mip levels 1–3 on two successive updates. These checks cover the texture path and blend state. A newly filled in-game map retained terrain, marker and hand alignment through a resource reload. A complete animated armor set needs visual verification.
* Run 87 tested Moonlight framebuffer PNG export and the Custom Player Models RGB transfer, including after reopening the save. Runs 141–143 also checked the editor composite, undo and redo, project save and fresh reopen, texture and animation panels, running, flying, helmet, parrot and elytra previews. The OS picker was bypassed. Other third-party texture formats remain unverified.
* The combined pack still reports a ModernFix buffer finalizer warning, missing optional recipes, some Hybrid Aquatic models and an Exposure JEI integration error. Six minutes of sampled lifecycle activity cannot establish long-term memory stability.
* No multiplayer verification. No recommendation to replace an existing profile. Keep the earlier installation intact.

146 confirmed the 1536×864 → 1920×1080 and native 1920×1080 TAA paths on the same railway. The glass, lit bodies and moving smoke stayed visible at both settings. The night sequence included a moving translucent slime and illuminated train crossing behind the platform. Stained and framed glass overlapped in daylight. These 0.8 s intervals cannot resolve frame-to-frame history rejection. No change to the earlier coastal reflection warnings.

### 148 — motion and finite coverage

Readiness preceded each six-frame sequence. The moving 17-block bearing and the two-car train stayed aligned during camera pans. Adjacent crops showed framed glass, chest and wheel detail, slight variation along thin moving edges and no sustained duplicate silhouette. Equipment remained visible through framed and stained glass. These short probes do not measure steady frame pacing.

Coast at 430 146 -531, yaw 110 pitch 24, time 12000. Auto and Native 31–32 and Auto motion 4317 showed the localized sunlight gradient without a continuous bright stripe. Rain 33 retained the wet surface and reduced visibility. No threshold was changed. At 24 210 -89, yaw 125 pitch 13, 64 → 32 → 64 chunks in 34–36 moved the visible rounded cutoff closer and removed distant islands, then restored them. A noticeable high-altitude short-distance limit remains. This is consistent with finite coverage. No new evidence of missing geometry inside the radius. Keep the original warning measurements and avoid adding fog to conceal this limit.

149 verified matching lit moving materials and shadow orientation across the reload at the same 129.6° bearing angle. See BACKPORT_STATUS.md. Diagnostic GC ratios exclude timing comparisons.

### 150 — history and entity layers

Guard150 observed the fourth component of the TAA blend vector at its write site without changing it. Native and Auto target changes cut history at resolve 11316 and 14575. The coast teleport and both dimension transitions also cut at 14875, 17069 and 22444. Each of those five cuts was followed by a resolve with history enabled again. Grand Teleport remained installed. Settled 9–11 showed the ice coast, Nether and Overworld with no prior scene carried through. This complements 148's consecutive motion checks.

The selected packs contain no dedicated custom pig geometry or entity emission overlay. A temporary head fin and cyan stripes loaded through EMF and ETF at both scales. At night the stripes remained luminous while unmasked skin became dark. This is a loader control, separate from the actual supplied pack content in 146.

### Sunset motion review on December 29

SunsetCoastChecks --pan takes the signed yaw step and six captures in order. At 70° vertical FOV and 24° pitch reproject the original strip about the camera's vertical axis. Use unfiltered pixel samples. Retain the six-level raw failure and the common three-of-four band diagnostic. A third diagnostic subtracts the mean of the two adjacent contrasts of the same width. A linear brightness ramp cancels, a localized step remains. This does not change the assertions.

* The historic 124-60/61/69 on/off/on raw values were 14.69/1.01/19.16. Localized values were 14.23/0.80/17.55. Clear 126-3 and 5 still failed with localized 12.33 and 12.76. The fixed 127-3/4/5/7/8/9 sequence passed unmodified raw limits.
* 135-4 and 136-3 still failed raw at 8.66 and 8.69. Localized contrasts were 3.33 and 4.89. Run 148 Auto settled at 7.49 raw, Native at 0.83. Across six Auto frames (4317, +0.42°) raw failed throughout at 7.54–7.67. Coherent 4.72–5.20, localized 3.17–3.41. Native (4428, −0.42°) raw 1.09–1.26, localized 1.31–1.65. The two pans sampled different instants of moving reflections. These are not proof of a scale effect.
* Review of 124-60 versus 135-4 and 148 showed the original straight diagonal cutting the channel only on the old control. The strong sloped reflection in the Auto pan is visible, without a comparable straight edge or sustained trail. Keep this as a raw diagnostic failure and minor visual limitation. No evidence justifies suppressing the reflection. No change to fog, TAA, geometry radius or shaders.

### Build 156 — wet darkening and base catalogue

The pinned source supplies 0.002 as the base to pctOf, which already divides slider percentages by 100. ShadeWeather.pack uses 0.2 without an override. The shader consumes WATER_ABS.x as film darkening. Resetting to 100% formerly wrote a value one hundredth of the default until restart. Use 0.2 for the base, retaining direct property values and the original 0–250% range. Existing files are not migrated. An explicit legacy 0.002 remains 0.002 and now displays as 1%.

Run tools/backport/checks/pack/options/check_options.py with the JDK 17 bin directory and the remapped JAR as arguments. It runs in a disposable directory with no game or loader. 167 options on the 12-page base catalogue, 25778 positions per preset. Checked reset, value round trips, a nondefault override per control across Performance → Balanced → Quality → Ultra → Performance, and removal on reset. Each transition uses Profile.apply in another JVM. The old build failed at Wet darkening position 1. New build passed 103112 positions and verified ShadeWeather.pack at all 251 positions per tier, after reset and with a literal 0.002. The conditional DH control is covered separately by in-game enumeration. This does not measure pixel response for every setting. Retain a focused fixed-camera wet surface reset comparison for the next safe gameplay session.

### 159 — verified wet darkening in game

Factory pose 20.5 102.62 -76.5 yaw −146 pitch 20, fixed exposure. Enabled rain in the disposable save, accelerated wetting with the existing weatherTime control for 14 seconds, then restored 100% before capturing. Original setting, off, maximum, default, off and default in 159-3 through 8. WetFilmChecks measures trimmed mean channel intensity at three disjoint floor patches. Minimum response steps 2.84, 2.25, 3.00 with repeat spreads 0.50, 0.34, 0.36. Substituting the initial 100% frame for 250% failed as expected. Reset to 100% matched the original wet appearance. Automatic exposure, normal drying and clear weather restored. The Nether lava cavern, End towers and Overworld return settled after Grand Teleport. Images 9 and 10 showed the expected skies, geometry and lighting. The 159 weather control closes the build 156 visual check.

### 165 — atlas loading regression check

After the batched reload and Grand Teleport reopen, settled views 165-4 and 165-7 showed the expected factory materials, Create motor, cogs, trees, clouds and distant snow compared with 160-1. All three belt checks passed. GPU tests verified the first mip survived later submissions and the final base level matched every byte. The existing compute animation, alternating storage and fallback blit checks passed. This change concerns resource loading only.

### 173 — scale control with on-demand models

Inspected settled post-reload 173-3 Auto and 173-4 Native at the same pose. Tree canopies, slopes, water, cloud field and distant skyline remained aligned. No obvious missing geometry in these views. This check does not extend the earlier high-altitude ocean or EDR conclusions.

### 175 — release extraction

Inspected the settled 1080p factory captures 175-2, 175-3 and 175-6. Before reload, after reload and after reopening, the shafts and rotating cogs aligned with the mounted assembly, textured test blocks and ground. Distant snow and the cloud field remained present. Matching camera and 201 DH draws in all three views. No new material or alignment defect found here. Preserve the raw sunset warnings and physical EDR limitation above.

### RC2 preview evidence

The 186 colour fixture verified the upstream Purkinje response at three strengths and restored nine patch means. Keep the original defaults. A normal lateral sweep showed smooth light shafts at both render scales. One faster sweep crossed an abrupt change at a shadow edge. This remains an open reproduction question. The 189/190 native comparison retained 195 DH draws and matched distant terrain orientation with a more selective opaque fade path. See the RC2 report for the scope of these tests.
