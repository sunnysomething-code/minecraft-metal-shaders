# Fabric 1.20.1 release checklist

**Personal testing is blocked.** The private assembly is for isolated validation. Verified means that the specific check described here passed. It does not certify untested modes. Run numbers refer to local M6 test records.

| Requirement | Status | Evidence or next condition |
|---|---|---|
| Java 17 production build and remap | Verified | The 40fb09a2 renderer passed 862 production checks across 122 targets, including 266 raw GL and 3 indirect DH dispatch checks. |
| Native library and archive integrity | Verified | ARM64, 327 matching JNI exports and 46 access rules. The installed native payload matches the checked library. |
| Shader compilation | Verified | All 45 reference and DH variants compiled and linked in the earlier sweep. The changed final pass was recompiled and linked. |
| Visual parity and settings | Partially verified | See the parity matrix. Test individual controls, moving translucent geometry, specular materials and EDR. |
| High-altitude ocean extent | Failed | The nearer haze step is much smaller and 102 cleared the dark rim in both matched views. A visible distant edge remains, especially with 32 DH chunks. |
| Native DH 3.4.0 integration | Partially verified | Both LOD layers and dimension changes passed selected scenes. Exercise long-distance generation, town-scale geometry and unload cycles. |
| Create, Copycats and Railways | Partially verified | Rotating fixture, reload, masked configuration and tutorial scenes passed. Runs 100 and 103 verified powered belt transport in Create and the combined profile across reload and rejoin. Run 103 verified 12 motor and cogwheel assemblies with relighting and dimension travel. Test moving railway trains and larger mobile contraptions. |
| Combined client | Partially verified | December 27 profile passed startup, exact pack selection, fullscreen, NoodleChecklist clipboard and Starry inventory checks in 117. Storage scan pending. Loading a mod does not establish full functionality. Test CPM editing, migrated Xaero caches, armor, resource-specific models and editor extensions. |
| Exposure recipe integration | Failed | Exposure 1.9.24 calls a missing Fabric method during JEI registration. Both the Fabric implementation and Create developing helper contain only constructors. Check a compatible upstream correction before changing gameplay. |
| Native abort investigation | Partially verified | Run 91's Catnip failure is fixed. Run 94 intercepted unsupported dispatch before and after rejoin. The caller in the separate multiplayer report remains unknown. |
| Memory and resource retirement | Partially verified | Run 105 filled a 6 GiB Java heap. JFR traced unclosed ZIP streams to Porting Lib Models 2.3.13+1.20.1. 111 held framebuffers and programs stable over five reloads. 112 released all three stopped servers on collection. 114 held six ZIP streams across 12 reloads with 0.39 MiB more live Java storage. 117 held 477 fallback managers over three reloads after Fabric list cleanup. Check extended trends and remaining client level owners. |
| Two hours of active stability testing | Failed | Run 105 passed eleven cycles before the twelfth reload stalled. 115 failed a probe assertion when no monitor was suitable. 117 passed fullscreen entry and exit. Verify 118 against the updated pack. Exclude idle time. Include generation, transitions, changing settings, reloading, resizing, fullscreen, machinery, rejoin and shutdown. |
| Performance | Partially verified | See benchmark report. Runs 89–90 predate the stencil changes. Profile frame spikes and shader costs before optimizing. |
| Private ZIP assembly | Verified | Run 99 launched all four extracted production binaries from 5226a3e after two identical assemblies, extraction, checksum verification and byte comparison against the tested JARs. This checks assembly from fixed inputs. Reproducible compilation from a fresh checkout remains unverified. |
| Multiplayer interoperability | Blocked | Requires separate permission. Local rejoin and tutorial checks do not test server content. |
