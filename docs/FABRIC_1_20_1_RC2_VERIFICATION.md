# Metal Shaders RC2 preview • installation record

This record accompanies the December 31 archive from packaging commit `fede7d17ff5abe6c5c1e60552655498075ccdbc0`. It supersedes the provisional status of the launch check inside the immutable archive. Review the installation steps and JVM profile before testing.

## Package identity

The independently assembled portable archives had SHA-256 `980d0b6c23034a07c1879e2ff161c27cc0568cd402344c1e3f129d32112f8a4b`. The complete local renderer was reconstructed from the second extraction and matched the tested remap byte for byte. The production checks covered 872 bytecode assertions, 46 access rules and 329 ARM64 JNI exports. The local installation contains these four complete JARs.

```text
b57a5882e347135dcaa0025fa262c66a877bcb95e3d8347c74149084436d5c6b  adapters/mcopt-metal-axiom-0.1.0.jar
20eb836d7836997f876c3283addbdcbcd1e2cec52029ed93ca25356c5e23ea9a  adapters/mcopt-metal-hud-0.1.0.jar
e71868319875755f5fa1e27e6d46d94fa2c95310ba4b0395d4cf4d6d1db6959e  adapters/mcopt-metal-maps-0.1.0.jar
c02e1e66a6278e23dacb38ba4961c6b350dfdebe3038cdbea1f71fb01d67e936  renderer/metal-2.0.1-alpha+mc1.20.1.dev.jar
```

Keep the separate test profile on Fabric 1.20.1, Java 17 ARM64 and the versions in COMPATIBILITY.md. Replace all four earlier copies together, even when the filenames match. Use only the complete JAR directly under renderer/ and the three under adapters/. Leave renderer/core/ out of mods/. Neither the ZIP nor the four mods contain the private helper or the test worlds.

## Extracted launch and lifecycle

231 staged these four files outside Loom with a private test helper installed separately. It established workshop startup, but the pending benchmark did not run. The idle guard saved and closed the world. 232 reused it and observed sustained DH vertex-buffer replacements after the image, camera and visible geometry were stable. There were 1,495 replacements in 26 seconds. These did not qualify for a stationary window. No FPS sample from either run is used.

In 232, all 192 cogwheels had nonzero rotation before reload, after a nighttime resource reload and after leaving and reopening the world. The client reported 76, 99 and 98 entities respectively. Settled night captures retained coloured villagers, block lighting and blue sky after reload. The reopened sunset retained the snow walkway and aligned machinery. Both saves finished. Peak sampled footprint was 6,302 MiB, with no guard warning or swap. RC1's 7,205.6-second active stability evidence is separate. This is targeted regression coverage of the changed paths.

## Active workshop • 233

Normal movement keys, three rapid 180° reversals, 195.95 blocks of travel, 397 walking ticks and 400 sprinting ticks. Ground contact on 798 of 800 ticks. No missing centre chunk. The fixture contained 32 motors, 192 spinning gears and 40 spawned villagers. The client saw 97 entities at the start and 113 after the ice inspection. All 192 gears were still rotating. The weather, camera, visible geometry and exposure settled before the ten-second warmup. The timed window includes all 2,635 DH uploads. This is an active-workload result and does not qualify as a stationary measurement.

At 1080p, 75% internal, 8+64 chunks, VSync off and a requested 180 FPS, the 40-second sample contained 7,189 intervals. No API validation, internal GPU trace or flight recording. The display remained awake.

| Route | Average FPS | 1% / 0.1% lows | p95 / p99 / p99.9 ms | Worst ms | Over 5.56 ms | GPU activity | Estimated GPU power |
|---|---:|---|---|---:|---:|---:|---:|
| 233 workshop | 179.71 | 112.59 / 77.12 | 6.320 / 7.761 / 10.856 | 17.144 | 48.73% | 87.6% | 12.35 W |
| 230 cached flight | 177.01 | 103.02 / 82.66 | 6.692 / 8.793 / 10.595 | 14.536 | 49.12% | 90.9% | 14.07 W |
| 216 RC1 cached flight | 173.79 | 95.32 / 69.28 | 8.382 / 9.551 / 11.570 | 18.516 | 53.04% | 96.5% | 14.44 W |
| 215 Mellow cached flight | 162.21 | 55.78 / 18.22 | 10.307 / 12.551 / 15.818 | 264.286 | 67.05% | 92.7% | 8.41 W |

Only the three flight rows share the comparative route. Mellow used different effects and lacked DH generic objects. Uncapped flight averaged 194.90 FPS on RC2, 180.51 on RC1 and 171.22 on Mellow. These are render intervals. Do not infer display cadence or input latency. The earlier 213 direct VSync measurement was 176.34 Hz presented. The workshop process used 312.3% CPU on a one-core scale. One interval exceeded 16.67 ms. The guard recorded a 5,370 MiB peak footprint, zero warnings, no swap, nominal thermal state and a normal save and exit.

The post-measurement snow and ice hall retained the blue ice base, clear pillars, packed ice overhead and distinct snow floor. The sunset and night views showed the sky through clear blocks and shadow bands aligned with the beams. The controlled volumetric reversal test in RC2.md established a real reduction in light trails. It does not guarantee stability for every angle. The suspended Chipped lantern fixture and its thin panes account for similar dots, but the exact personal clock tower has no local reproduction. No arbitrary colour regrade was applied. Try the Night blue tint setting at 50% for more colour, or 100% for the original response.

## Decision

**Controlled single-player preview recommended in a separate instance.** All four extracted files matched the binaries used in the three launches. The 130 production mod hashes matched the reviewed manifest, excluding only the separately installed private test helper. The 231 idle cutoff and separate 232 lifecycle and 233 movement checks are recorded above. Keep both the archive and this external verification record. The RC1 archive remains unchanged.

**Multiplayer unverified.** No server connection was made. The historical LWJGL abort remains unattributed. Server-specific terrain delivery, the exact personal clock tower and live map state still require separate permission and acceptance. A high refresh rate remains a target. New terrain generation, background updates, reflective views and occasional drawable waits still cause dips. See the RC2 report for the evidence and controls.
