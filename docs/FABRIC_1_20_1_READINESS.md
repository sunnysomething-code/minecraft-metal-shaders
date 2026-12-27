# Fabric 1.20.1 release checklist

**Personal testing is blocked.** The private assembly is for isolated validation. Verified means that the specific check described here passed. It does not certify untested modes. Run numbers refer to local M6 test records.

| Requirement | Status | Evidence or next condition |
|---|---|---|
| Java 17 production build and remap | Verified | Renderers 40fb09a2, db58dded, cd8b4450 and 3e18c828 passed 862 production checks across 122 targets, including 266 raw GL and 3 indirect DH dispatch checks. |
| Native library and archive integrity | Verified | ARM64, 327 matching JNI exports and 46 access rules. The installed native payload matches the checked library. |
| Shader compilation | Verified | All 45 reference and DH variants compiled and linked in the earlier sweep. The changed final pass was recompiled and linked. |
| Visual parity and settings | Partially verified | See the parity matrix. Test individual controls, moving translucent geometry, specular materials and EDR. |
| High-altitude ocean extent | Partially verified | Run 121 corrected square coverage at 32 and 64 chunks and retained the near and far water fixes. Inspect other radii and weather. The short-radius boundary is still visible. |
| Compact terrain precision | Partially verified | M6 decode readback and 120 live reuse passed with no rounding under turnover. Simultaneously pinning all 25,088 dictionary entries still limits further exact insertions. |
| Native DH 3.4.0 integration | Partially verified | Both LOD layers and dimension changes passed selected scenes. Runs 123–124 verified geometry ownership across dimension changes and rejoin. Shared indices reduced the matched first Nether endpoint by 273.62 MiB. Check long-distance generation and town-scale geometry. |
| Create, Copycats and Railways | Partially verified | Rotating fixture, reload, masked configuration and tutorial scenes passed. Runs 100 and 103 verified powered belt transport in Create and the combined profile across reload and rejoin. Run 103 verified 12 motor and cogwheel assemblies with relighting and dimension travel. Test moving railway trains and larger mobile contraptions. |
| Combined client | Partially verified | December 27 profile passed startup, exact pack selection, fullscreen, NoodleChecklist clipboard and Starry inventory checks in 117. Runs 122–123 verified the NoodleChecklist 0.3.2 chest and placed Sophisticated Backpacks scans with sufficient and insufficient quantities. Loading a mod does not establish full functionality. Test CPM editing, migrated Xaero caches, armor, resource-specific models and editor extensions. |
| Exposure recipe integration | Failed | Exposure 1.9.24 calls a missing Fabric method during JEI registration. Both the Fabric implementation and Create developing helper contain only constructors. Check a compatible upstream correction before changing gameplay. |
| Native abort investigation | Partially verified | Run 91's Catnip failure is fixed. Run 94 intercepted unsupported dispatch before and after rejoin. The caller in the separate multiplayer report remains unknown. |
| Memory and resource retirement | Partially verified | Run 118 held five ZIP streams and completed 25 reloads on 6 GiB. The 64 MiB arena step matches reserved capacity. Run 119 after cleanup had one active server and two client levels after three reopens. One stopped server and both client levels remained at title. Track replacement and longer-term growth. |
| Two hours of active stability testing | Verified | Run 118 completed 25 cycles in 7205.6 active seconds with 40fb09a2 and HUD 7d9a1e74 on the updated pack. Saved and exited cleanly. This applies only to these builds. Regress later changes separately. |
| Performance | Partially verified | See benchmark report. Runs 89–90 predate the stencil changes. Profile frame spikes and shader costs before optimizing. |
| Private ZIP assembly | Verified | Run 99 launched all four extracted production binaries from 5226a3e after two identical assemblies, extraction, checksum verification and byte comparison against the tested JARs. This checks assembly from fixed inputs. Reproducible compilation from a fresh checkout remains unverified. |
| Multiplayer interoperability | Blocked | Requires separate permission. Local rejoin and tutorial checks do not test server content. |
