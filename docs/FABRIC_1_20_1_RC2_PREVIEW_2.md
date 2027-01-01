# RC2 preview 2 • Fabric 1.20.1 on Apple Silicon

The January 1 package supersedes the first RC2 preview. Keep the original RC1 archive separate. The renderer, Axiom and map adapters still match preview 1. Only the HUD compatibility adapter changed, adding an interruptible wait for Distant Horizons 3.4.0. The four JARs have unchanged filenames.

## Verified identity

Two independent assemblies from packaging checkpoint `56c365e221fa055fea78b585fb26e6a83f73a67a` produced portable ZIPs with SHA-256 `16fc3681cee1cfe23a5db89dbc76dae8aba4a1bb4aba8457cd2d4ac1bbef6fc9`. The second extraction reconstructed the full renderer with local dependencies. Its SHA-256 matched the tested production remap. All 329 JNI exports and 46 access rules checked out. The same renderer had already passed 872 production bytecode checks.

```text
b57a5882e347135dcaa0025fa262c66a877bcb95e3d8347c74149084436d5c6b  adapters/mcopt-metal-axiom-0.1.0.jar
9c72627e442b751678aefb63187ae172d1d7c9bc8cc941ac970ec2f383ee69d7  adapters/mcopt-metal-hud-0.1.0.jar
e71868319875755f5fa1e27e6d46d94fa2c95310ba4b0395d4cf4d6d1db6959e  adapters/mcopt-metal-maps-0.1.0.jar
c02e1e66a6278e23dacb38ba4961c6b350dfdebe3038cdbea1f71fb01d67e936  renderer/metal-2.0.1-alpha+mc1.20.1.dev.jar
```

Use the single complete file directly in renderer/ and the three adapters in adapters/. The local installation folder includes these four JARs. The portable archive uses a renderer assembly recipe to avoid distributing external libraries. No private probe, world or personal pack is distributed.

## Active workshop and resource lifecycle

The isolated Fabric launcher in 236 staged the extracted files outside Loom. The helper was separate. All 130 production mod hashes agreed with the compatibility manifest. The route used real walk and sprint inputs on a snowy path with villagers, rotating machinery and the ice hall. Grand Teleport and Dynamic FPS remained installed. The run started after camera, terrain and exposure checks and 10 s of warmup. Ordinary background changes during movement count in full.

* 196.43 blocks over 800 grounded ticks, 399 walking and 401 sprinting, three rapid reversals, no missing centre chunks. All 192 gears were turning at each of four checks with 85–112 entities. All 2,857 background DH upload events counted.
* 7,194 frames in 40 s at cap 180 with VSync off. Average 179.85 FPS, lows 121.55 and 99.06 FPS. The 95th, 99th and 99.9th percentiles were 6.211, 7.397 and 9.225 ms. Worst 12.125 ms. 46.91% exceeded 5.56 ms. No interval exceeded 16.67 ms. CPU 288.4% on a single-core scale, GPU 87.6%, estimated GPU power 12.38 W.
* The preceding workshop run 233 averaged 179.71 with 112.59 and 77.12 lows. The ice hall and entity counts differed. These timings support gameplay acceptance and cannot isolate the worker change.
* Night reload reached readiness after 10.299 s. The pre- and post-reload views aligned, with no submissions or deferred releases pending at the corresponding capture checks. Reopening restored the sunset view and active machinery. Both world exits saved and the client exited normally. Guard peak process footprint 5,785 MiB. Normal kernel pressure, no warnings, no swap and nominal thermal status.

## Matched cached flight

Each clean run covers the same 40 s camera path, first at a software cap of 180, then open, with all motion intervals retained. VSync off. 1920 × 1080, 8 near chunks and 64 DH, separate copies of the same scene. Metal uses 1440 × 810 internally with reconstruction. Sodium, Iris and Mellow 3.5 run their own effect stack at 1080p and lack the DH generic-object pass. This compares gameplay configurations, not like-for-like shader execution. All times in milliseconds. Lows use the reciprocal mean of the slowest 1% and 0.1% of frames.

| Build | Cap | FPS | 1% / 0.1% lows | p95 / p99 / p99.9 / max | Over 5.56 ms | CPU % | GPU % | GPU W |
|---|---|---:|---|---|---:|---:|---:|---:|
| RC2 preview 2 • 237 | 180 | 176.96 | 99.55 / 72.70 | 6.627 / 9.024 / 11.379 / 18.660 | 47.21% | 187.9 | unreliable | 14.05 |
| RC2 preview 1 • 230 | 180 | 177.01 | 103.02 / 82.66 | 6.692 / 8.793 / 10.595 / 14.536 | 49.12% | 183.0 | 90.9 | 14.07 |
| RC1 • 216 | 180 | 173.79 | 95.32 / 69.28 | 8.382 / 9.551 / 11.570 / 18.516 | 53.04% | 160.2 | 96.3 | 14.36 |
| Mellow • 215 | 180 | 162.21 | 55.78 / 18.22 | 10.307 / 12.551 / 15.818 / 264.286 | 67.05% | 350.3 | 92.3 | 8.60 |
| RC2 preview 2 • 237 | Open | 194.07 | 105.59 / 94.57 | 7.813 / 8.959 / 10.129 / 11.105 | 30.37% | 126.3 | 100.0 | 15.35 |
| RC2 preview 1 • 230 | Open | 194.90 | 101.13 / 79.37 | 7.881 / 9.049 / 10.593 / 19.546 | 29.64% | 135.7 | 100.0 | 15.29 |
| RC1 • 216 | Open | 180.51 | 98.08 / 78.09 | 8.308 / 9.480 / 10.788 / 15.464 | 43.37% | 133.1 | 100.0 | 14.85 |
| Mellow • 215 | Open | 171.22 | 77.13 / 65.30 | 10.717 / 12.095 / 13.981 / 17.927 | 49.63% | 209.4 | 98.8 | 8.73 |

237 completed both 800-tick paths without missing centre chunks, saved and exited with 4,970 MiB peak process footprint, normal thermal status, zero guard warnings and no swap. The same four hashes matched both extracted launches. Render FPS does not establish presentation or input latency. Only the energy and utilisation sensors omit the outer second at each end to account for their sampling period. This consistent aggregation differs slightly from older reports. GPU W is a device-wide estimate. Eight of 38 activity samples in the 237 capped window reported zero despite continuing submissions and 15.1–15.6 W estimated GPU power during the gap. Raw mean 70%, median 91%. Treat utilisation counters cautiously across all capped runs. No power win established.

The uncapped average surpassed RC1 by 7.5% and Mellow by 13.3%. The capped average exceeded RC1 by 1.8%. The last ten seconds over reflective water and ice fell to 168.13 and 171.98 FPS in 237. Two capped intervals exceeded 16.67 ms, at 29.16 and 39.40 s. One trial per condition does not establish the cause of isolated dips. Relative to 230, averages were within 0.5%, capped lows fell and open lows rose. No claim of faster cached rendering from the queue change.

## Fresh terrain and visual review

In diagnostic run 234 the DH 3.4.0 worker repeatedly looked up ineligible work. In 235 it waited for its existing deadline. Weighted temporary allocation on that thread fell from 22,802 to 11 MiB in matching 34 s windows. Total GC pauses fell from 1,138 to 618 ms. These are allocations over time, not savings in resident memory. Comparable fresh views took 65.40 and 63.00 s including teleportation. Near chunk drain varied, and an earlier 47.45 s quiet interval lacked the complete horizon. Local generation and mesh preparation still dominate. No server transmission times were measured.

* The directional mismatch on the backlit faces fell from 19.92 to 1.75 on a 255-point scale in the paired temporal test. The parallax correction leaves the original still-camera filtering intact. Both extractions used this renderer.
* The sunset and night workshop captures preserved alignment of the rotating rows, warm local illumination and cool sky. The earlier 233 ice hall with this renderer showed transparent pillars against snow and blue ice. No detached geometry appeared in these views. Previous isolated lantern removal and replacement supports real Chipped lanterns as a source of the tower dots. The personal structure has no exact local reproduction.
* The upstream low-light response intentionally reduces colour. Night blue tint at 100% retains this response. Try 50% for a gentler effect. The overall saturation control remains independent.

## Acceptance decision

**Single-player personal testing recommended** in a separate instance with the four verified files and the Java 17 ARM64 profile. Try Balanced 75%, 8 near chunks, DH Medium 64 and VSync on with 180 FPS requested. The earlier direct presentation trace measured 176.34 Hz. Sustained 180 Hz and the requested lows remain open performance goals.

**Multiplayer unverified.** No live server connection was made. The historical LWJGL abort is still unattributed. Live map state, remote terrain delivery, the personal clock tower and server-specific behaviour require separate approval and acceptance. The original installation, settings, caches and worlds remain untouched.

## Recommended display settings verified on the extracted files

238 used the same four hashes with direct VSync and the 180 cap. This was a separate diagnostic with native timing enabled. The route covered 800 ticks with no missing centre chunks. No telemetry rows dropped. The full 40 s render sample contained 7,108 frames at 177.68 FPS. Between the first and last movement ticks 7,098 of 7,098 scheduled presentations had positive, strictly increasing Metal timestamps. No in-route GPU drains. The latest guard recorded 5,080 MiB peak footprint, no warnings, no swap and a normal save and exit.

| Direct VSync | Display Hz | Intervals over 5.56 ms | Worst interval | First 30 s | Last 10 s | Seconds 36–38 |
|---|---:|---:|---:|---:|---:|---:|
| Earlier 213 | 176.34 | 144 / 7,043 (2.04%) | 16.67 ms | 179.70 Hz | 166.22 Hz | 151.50 Hz |
| Preview 2 • 238 | 177.67 | 93 / 7,097 (1.31%) | 11.11 ms | 179.86 Hz | 171.05 Hz | 156.43 Hz |

GPU completions averaged 177.66 Hz in 238. Presentation p95 was 5.56 ms, p99 and p99.9 were 11.11 ms. Poll to presentation p50 / p95 measured 26.89 / 27.04 ms. These timestamps cannot establish physical input latency. Eighty-nine of 93 longer display intervals occurred over the final reflective approach. Median in-flight wait rose from zero in the first thirty seconds to 2.67 ms during seconds 36–38, while median frame CPU time stayed below 1 ms in both sections. Several changes separate 213 and 238. Treat the comparison as evidence of the current experience without assigning the improvement to one correction.
