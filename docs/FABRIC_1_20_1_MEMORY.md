# M6 development memory controls

## December 27 incidents

The machine has 16 GiB of unified memory and 16 KiB pages. Two macOS JetsamEvent reports name Java as the largest process and list victims of low swap. Matching the process IDs to the isolated sampler identifies the following runs. Times are local AEST. This establishes a high-confidence source of system pressure. Exact dialog times and the owner of the growing allocations require separate evidence.

| Report | Run / PID | Charged pages | GiB | Last sampled heap / direct / Metal MiB | Last test command |
|---|---|---:|---:|---|---|
| 04:22:29 | 109 / 16259 | 6327106 | 96.54 | 5379 / 73 / 1319 | 22:32:40 previous day |
| 20:23:20 | 127 / 79367 | 6095032 | 93.00 | 4461 / 72 / 1180 | 17:06:30 |

These charges include swapped or compressed memory. They cannot be resident physical bytes on a 16 GiB machine. In both cases the previous sampler stopped after 8500 samples. It measured peak RSS of 7290 and 6678 MiB respectively. The last lifecycle records at 03:30:39 and 19:43:35 preceded the reports. They give approximately 2.15 and 2.08 million rendered frames, and neither log ends with a Java heap OOM. Both show Metal API validation enabled. In the second report a second JVM accounted for 1162 MiB. Its role is unconfirmed. No other process approached the isolated client's footprint. Heap, direct buffers, RSS, device allocations and footprint overlap. Never sum them. Run 105 had a distinct, logged Java heap failure.

## Procedure

Run from the repository root. Use the ignored production scripts and disposable worlds only. Keep the monitor attached until exit. Never run a route or launcher from the personal profile.

* Run `python3 -B tools/backport/memory_guard.py` before a heavy operation. An active guard holds the exclusive lock. Check the new sample after the previous client exits. Wait for normal kernel pressure, stable swap and adequate headroom. Never change system settings or close unrelated programs.
* Use `METAL_PROBE_HD=1 python3 -B tools/backport/memory_guard.py --run N --seconds 240 --idle 120` for a fresh numbered packN.py launcher. Use the private guard128 helper or its successor. The helper checks GuardPulse after verifying the isolated directory, before overlay and readiness gates. It disconnects and requests normal shutdown on missing or stale heartbeat. Keep the usual stop control and check all dimensions saved.
* Keep one heavy workload active. Use the offline wrapper with --no-daemon --max-workers=2 --no-parallel, keep the 2 GiB Gradle cap, limit Java helpers with -Xmx and -XX:ActiveProcessorCount=2 and process screenshots sequentially. Verify ownership before stopping a project daemon. No heap dumps, heavy profiling, compilation or GPU harness alongside gameplay. No timed results with Metal validation.
* The monitor checks every three seconds and appends to the ignored N.memory.jsonl. Darwin rusage gives process physical footprint and RSS. VM statistics give compressor use, wired/free pages, cumulative swap-outs and swap in use. The probe supplies heap, direct, GPU and GC counters at its own cadence. Retain timestamps. Device allocations are only one component of process memory.
* On this 16 GiB host, warn at 55% process footprint, 24% compressor use, 512 MiB swap growth, 2560 MiB total swap or kernel warning. Three consecutive warning samples request shutdown. A single critical or unknown pressure sample, 62.5% footprint (10 GiB), 32% compressor use, 1024 MiB swap growth or 4096 MiB total swap requests immediate normal shutdown. These are development limits. No low-memory stress test is necessary.
* Stop issuing work on warning. Preserve the log, wait for the guard to finish and inspect the final save record. The guard also stops on elapsed deadline, inactivity, monitor failure and interruption. It never kills a JVM. If the game is unresponsive check the isolated PID, save state and pressure before any recovery. A stopped or timed-out sample is incomplete.

## Bounded factory comparison

Runs 129 and 130 used the same 7378c4fa ARM64 production JAR, guard128 test helper, 6 GiB max heap, updated isolated Fabric pack and launch options. All 11 file packs were already active at startup. The camera was at the original factory looking at the belt with eight near chunks and Balanced DH. Both clients opened the same world, waited for the teleport, took one baseline image and held the scene, with no reload, manual GC, concurrent build or heap dump. VM summaries were taken on the first healthy sample after 61 and 115 seconds from launch. The measurements below describe the process during this interval. Frame estimates use the ten-second probe buckets.

| Run | Metal API validation | Footprint MiB | RSS MiB | Live default malloc blocks | Change in footprint |
|---|---|---|---|---|---:|
| 129 | Off | 6729 → 6730 | 5355 → 5291 | 2,277,977 → 2,288,848 | +1 MiB |
| 130 | On | 7447 → 7876 | 4850 → 4636 | 5,792,970 → 13,026,239 | +429 MiB |

Both windows contained about 10,100 frames. Committed heap was constant within each window. Device allocation settled at 1084 and 1092 MiB respectively. Kernel pressure stayed normal and swap held at 642 MiB. Both clients exited normally after saving. The validation-on slope is about 43.5 KiB per frame. Over two million frames that is enough to account for the order of magnitude of both reports. This extrapolation does not establish the exact historical allocation stack.

The private 131 probe wrapped GameRenderer.render with an NSAutoreleasePool, leaving validation enabled. At multiple settled frames the default malloc zone had 703 fewer blocks and 41,120 fewer bytes immediately after draining. The per-frame delta is noisy because other threads allocate simultaneously. Across the paired snapshots the block count grew by only 13,004 (2,313,776 to 2,326,780) and allocated bytes fell from 408.8 to 402.7 MiB. A separate untagged VM increase merits attention. Footprint rose 6990 → 7755 MiB, mostly by 82 seconds, while committed heap was 4880 MiB. The last 33 seconds added 20 MiB. The VM category does not uniquely identify a Java owner.

Use `python3 -B tools/backport/memory_guard.py --build LABEL` with an isolated LABEL.init.gradle under the ignored revision-dec27 directory for remapping, production target verification and native GPU checks. Use a new label for each build. This takes the same lock as the game and monitors the single-use offline Gradle invocation. The process column in build journals represents the largest individual Java footprint, with process details kept separately. Build drain132 peaked at 1215 MiB sampled for one JVM, kernel level 1 and 642 MiB swap.

Production 673e0a62 in run 132 used the standard guard helper, validation on and the same view. Default-zone live blocks were 2,313,356 / 2,326,796 / 2,331,308 at the three checks. Allocated bytes were 409.4 / 384.9 / 385.6 MiB. Footprint was 7273 / 7295 / 7301 MiB, RSS 4832 / 4671 / 4367 MiB. The last sample was at 181.78 seconds. Kernel level 1 throughout, swap 642 MiB. The validation-associated sustained slope was absent over this test. The 131 untagged jump did not repeat in the matched production window. Keep limits in force and test more lifecycle stages before system stability sign-off.

The frame reporter checks a matching memory journal when present. It requires a normal exit and a complete healthy series from the same PID for each measured window. Run it after shutdown. Physical pages in use are capacity minus free pages and include reclaimable cache. Historical benchmark windows without journals report that pressure evidence is missing.

Runs 133–135 used the production pool and validation. 134 saved at the sustained warning limit during startup, footprint 9200 MiB, 6144 MiB heap committed. 135 kept the same 80dcd344 binary, 6 GiB heap cap and all 11 file packs with a diagnostic max.bg.threads=6. No causal claim about workers. Over 372 s sampled peaks were 7369 MiB footprint, 6030 RSS, 4176 committed, 3652 heap used, 101 direct, 1173 Metal, 1735 system compressor and 13 monitor. Pressure level 1 and 642 MiB swap throughout. After the factory, coast, weather, construction and one rejoin the last sample had 3030 heap, 66 direct, 1097 Metal and 7150 footprint. ZIP streams went 5 → 7 → 5. Two server observations after rejoin are not evidence of two strongly reachable servers. Last capture had two in-flight submissions. Normal save and exit. The short route does not prove long-term retirement.
