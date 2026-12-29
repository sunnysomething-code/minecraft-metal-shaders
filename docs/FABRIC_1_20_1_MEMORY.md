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

The guard tracks each integrated server start and each matching save, clears the previous saved flag on a new world and drains the final log tail in chunks. A shutdown without the expected number of saves is incomplete. The route driver checks for a recent guard pulse and a healthy journal before issuing commands and while waiting. Journals include file-backed and inactive pages to put low free-page counts in context. These categories can overlap. Never add them to the free count to estimate available memory.

137 rose from 6710 to 8722 MiB footprint during an active reload. Compressor occupancy rose from 2940 to 4149 MiB, reaching the three-sample cutoff. Pressure stayed normal and swap remained 530 MiB. The last available JVM pair showed commitment 3868 → 5568 MiB, used 3046 → 3610, direct 56 → 48 and device 1087 → 1084. Sample times differ. This is consistent with a large JVM contribution and does not isolate every byte. After save and exit, system compressor usage dropped to 2352 MiB. Run 118 had 6144 MiB committed in 719 samples with a peak sampled 5358 MiB used. Keep the 6 GiB ceiling and test commitment policy separately.

### Run 139 diagnostic endpoints

80dcd344, selected packs and Grand Teleport, 1080p Auto 8 / 64, validation off, -Xms1G -Xmx6G, diagnostic G1 minimum/maximum free ratios 15/30, local empty Ad Astra station directory. This is not a player preset. Diagnostic collections were requested at the isolated JVM only, after unassisted observations. They took 292–325 ms. No forced GPU drain.

| Stage | Used heap before → after diagnostic collection, MiB | Committed after, MiB | Weak server count before → after | Open ZIP streams |
|---|---:|---:|---:|---:|
| Active reload 1 | 3997 → 2176 | 3160 | 1 → 1 | 5 |
| Factory rejoin 1 | 2976 → 2423 | 3500 | 2 → 1 | 5 |
| Active reload 2 | 3159 → 2258 | 3264 | 1 → 1 | 5 |
| Factory rejoin 2 | 3585 → 2430 | 3516 | 2 → 1 | 5 |

The prior server ceased to be weakly observable after collection at both rejoined endpoints. This does not settle ownership at title or establish a trend over hours. Cached decompressors were 478 then 494 after reload, with a largest open count of four in one archive. The five open streams were attributed to AmbientSounds and Cristel Lib. Final rejoin after workshop exploration recorded one server and 685 DH owners without another diagnostic collection. The device peak of 1930 MiB during reload 2 had fallen to 1097 MiB with zero pending and deferred work by the first settled capture. The 64 MiB terrain reservation increase after travel was visible separately.

System compressor occupancy reached 4127 MiB at the last rejoin. Guard stopped at 330.48 s on the third consecutive warning. Four starts, four saves, exit 0. Peak footprint 8062 MiB, RSS 5545 MiB, monitor 13 MiB, kernel level 1 throughout, thermal state 0, swap 530 → 514 MiB without new swap-outs. Compressor use was 1848 MiB at the post-exit check. This was a useful diagnostic, not a clean stability pass.

For a finished test run use `python3 -B tools/backport/checks/pack/lifecycle_report.py --guarded PATH_TO_LOG`. It cross-checks the guard journal, world count, final save, pressure sample gaps and process identity. A guard stop is an incomplete run even when the Minecraft exit code is zero. Keep G1 logging enabled for diagnostic comparisons so explicit GC requests can be identified. A clean short report alone does not certify active duration or identify the owner of retained objects.

### Run 140 without diagnostic collections

Same 6 GiB cap and diagnostic ratios as 139, with -XX:GCTimeRatio=6. The launcher still used the local radio list. Two automatic resource reloads and two factory rejoins passed. The application invoked its own System.gc() at disconnect. No external collection, no timing claim. Guard 59 samples, maximum footprint 8168 MiB, RSS 5444, compressor 3906, swap 514, pressure level 1, zero warnings and three matched saves. The compressor was only 26 MiB below the development warning limit. Do not relax the threshold.

Peak committed heap in the first two reload intervals was 4052/4236 MiB vs 4492/4560 in 139. The first reload had 73 young pauses totalling 604 ms vs 52 totalling 530 ms. The second had 66 pauses totalling 648 ms vs 50 totalling 524 ms. Prior manual collections in 139 confound the second comparison. Startup through first belt check had 178 young pauses vs 93. No demonstrated process footprint reduction overall. Keep this experiment out of player instructions. Normal graphics and the 6 GiB heap cap are unchanged.

### Normal G1, validation disabled, 144–145

1–6 GiB, 80dcd344, same factory camera and eleven file packs. No manual collection. In 144 the two default malloc zone summaries spanned about 9965 submissions. Live blocks increased by 10527 and allocated MiB fell from 337.8 to 332.8. The earlier validation-enabled runaway did not recur within this window. Rejoin succeeded before a reload hit the guard. This used a local station list.

145 removed that override and extra GL and DH logging. Ad Astra started normally. Baseline seven connected belt segments at speed 0.03333, 3013/3013 submissions complete. One-second presentation samples and adjacent three-second system samples follow. MiB except elapsed seconds and cumulative GC milliseconds. Blocking frames can skip samples.

| Elapsed | Heap used / committed | Metal | Direct | GC ms | Footprint | Compressor |
|---|---|---|---|---|---|---|
| 54.56 before reload | 3117 / 4812 | 1093 | 54 | 766 | 7586 | 3202 |
| 60.62 preparing | 3130 / 5440 | 1093 | 48 | 946 | 8531 | 3443 |
| 69.79 applying | 4199 / 6144 | 1927 | 51 | 1273 | 9450 | 4633 |
| 72.82 recovering | 4803 / 6144 | 1104 | 61 | 1273 | 9341 | 4473 |
| 75.84 guard stop | 4993 / 6144 | 1104 | 62 | 1273 | 9333 | 4403 |

The commitment reached 6144 before the measured GPU peak. The Metal spike receded within one guard interval. The process remained 1747 MiB above baseline with 1332 MiB more heap committed. Commitment is not residency. GPU, compressor and footprint figures overlap. No swap growth or new swap-outs, normal kernel pressure. Shutdown sample 2117 used / 6144 committed is not a gameplay endpoint. One save, exit 0. Guarded report rejected both runs. No basis to discard active GPU resources or prescribe JVM overrides.

Next isolate the largest contributors to reload allocation from existing GC, JFR and upload evidence before another reload. Attribute the temporary GPU overlap separately from the heap expansion during resource preparation. No pressure retry. Complete two normal reload and rejoin cycles only after a material change.

147 isolated a cache of ZIP directory entries after offline checks showed less churn. With ordinary G1 and no validation the 60.67 s sample already showed 6144 MiB committed, 3988 used, 1084 Metal. At 63.71 s footprint was 9407 MiB and the latest Metal observation was still 1087. The later overlay sample reached 1918 and recovered to 1095. Guard stopped on three warnings. No improvement established. The sampled G1 expansion preceded the sampled GPU spike in both 145 and 147. The older 139 debug log explicitly records pause-ratio expansion at GC 277 (3074 → 2885 used, 3756 → 4540 committed). That experiment used diagnostic flags. Do not infer the exact reason for each stock decision without corresponding GC events. Next use a bounded, low-allocation GC event listener in an isolated diagnostic to record actual pool growth and post-GC occupancy. Avoid further default reload attempts without material new evidence.

### 149 — diagnostic G1 expansion and reload traffic

Arm64 Java 17, 140 ratios, no manual collection, 6 GiB cap, 80dcd344 / 5e61a215, no Metal validation. The 2.2 MiB JFR is private. After client exit and preflight use the cached Java 17 executable with -Xmx160m -XX:ActiveProcessorCount=2 and tools/backport/checks/pack/ReloadProfile.java followed by the path to 149.jfr and interval 1798441660000 1798441680000. This approximates command to readiness using second-resolution timestamps. The report discards each thread's first allocation weight.

111 post-GC samples. Used / committed MiB went from 2435 / 3200 before the window to 2767 / 3564 at GC 203. G1 reported 25.57% short and 15.34% long pause ratios against 14.29% at that expansion. GC 252 showed 3334 / 4000. GC 269–272 showed 2732–2734 / 4000. The last shutdown sample is excluded. Post-GC occupancy includes objects outside that collection's scope. This does not establish long-term retention or the exact ergonomics of stock 145.

1750 weights estimated 23797 MiB of cumulative allocation, including 4365 in FilePackResources.listResources and 3790 in Resource.openAsReader. Private stack breakdown in pack149/Paths.java identifies atlas DirectoryLister and repeated client model reads. ModelManager.method_45898 and PortingLibModelLoadingRegistry.getModelJson contributed 1755 and 1481 MiB respectively. Next compare their resource keys and providers, preserve overrides and reader lifetime, and quantify duplicate work before changing parsing. The 147 cache alone did not meet the memory goal.

### 151 — Failed stock reload with smaller model reader buffers

Same stock configuration as 145, renderer 80dcd344 and isolated adapter 0feff545. No manual collection or validation. At 51.74 s the factory used 3125 / 3516 MiB heap with footprint 6375, compressor 3171, Metal 1084 and direct 74. Through the first reload heap usage / commitment went 4647 / 5480 → 3443 / 5748 → 3433 / 6144. Footprint rose to 9432, system compressor to 4866, Metal to 1090, direct fell to 48. Swap 356 → 359. The guard requested shutdown at 63.91 s on three successive warnings. Dimensions saved and exit 0. Guarded report correctly rejected. The rising commitment accounts for most of the footprint change at these samples. Neither a new retained Metal owner nor stock safety follows from these data. Do not keep retrying stock. Standard adapter and helper restored byte-for-byte.

### 152 — diagnostic reader comparison only

With no client running, use ReloadProfile over 152.jfr interval 1798494382000 to 1798494402000 and the matching 149 interval above. The inclusive counter counts a sampled stack containing Resource.openAsReader once, even through new wrapper frames. Estimates for 149 → 152 were 3808 → 1895 MiB (55 → 23 reader samples) out of 23797 → 22736 MiB total. Sparse sampling and variable file enumeration weights (4365 → 5880 MiB) limit precision. Offline scans and both JFRs support less reader allocation. They do not establish lower peak residency. Before window 2441 / 3216 MiB, GC 247 at 3366 / 4052, GC 252 at 2729 / 4052. 113 post-GC samples. Final occupancy was close to 149.

Peak process footprint 7349 MiB, compressor 3964, swap unchanged 359. One warning at 69.80 s coincided with a 1928 MiB Metal sample. Compressor fell below threshold by 72.84 s and to 3579 by 78.90 s, prior to further images. Metal returned to 1106. No further reload. Saved normally but the guarded report rejected the warning. No approval of the diagnostic JVM configuration. Keep the narrower reader scope for reduced churn, not as a stock fix.

### 153 — packed upload comparison

On the same diagnostic route as 152 with b73ff01d / 0feff545, a private helper counted the Blaze payload and equivalent old row padding per submission. At startup 143949 writes used 179901416 bytes vs 423047936 padded. Active reload 143961 writes used 184943752 vs 428108032 bytes. Reduction 231.90 MiB for that submission before page slack. This is independent of the additional DH tile change. Sampled Metal reached 1689 vs 1928 MiB in 152, back to 1098. The helper observed 1790787584 device bytes immediately before the large commit. Neither sample bounds the absolute peak.

30 guard samples, zero warnings, peak footprint 7214 MiB, system compressor 3456 and swap unchanged at 359. Heap commitment 3052 → 4036. Captures 1 and 6 had zero pending commands and zero deferred releases. Tracked DH vertices grew 128 bytes. One normal save and exit 0. Diagnostic ratios and JFR, not stock. No change to guard policy.

### 154 — stock factory, insufficient margin for active reload

Temurin arm64 17.0.21.1, default G1 policy and 1–6 GiB, normal station configuration, no Metal validation, no manual GC, no JFR. New production pair b73ff01d and 0feff545. Only added GC event logging to the 151 launcher. Guard145 reported seven connected moving belt segments, 201 DH draws, one weakly observed server and five streams. Factory baseline had no pending submissions or deferred releases. Inspected the settled textures. No missing geometry observed. 25 guard samples, no warnings, process peak 7764 MiB, system compressor 3860, swap stable 359. Only 72 MiB to the compressor warning even after a natural young collection. Stopped before issuing reload. World saved, exit 0. The guarded report covers startup and the factory only. The two reload and rejoin pairs remain unverified.

Run tools/backport/checks/pack/g1_growth.py --details on the private log. At 13.295 s GC 41 requested expansion on pause ratios, 13.09% short against 2.90% threshold. Actual expansion 1996 MiB, after pause 651 / 3156 used / committed. GC 61 and 68 added 712 and 976 MiB under the 40% minimum free policy. At 35.856 s G1 recorded occupancy 3066036224 bytes and minimum desired capacity 5110060373 bytes. After ordinary mixed and young collections heap usage returned to about 2.6 GiB with 4876 MiB committed. These events confirm two causes of stock expansion. Full-log gross expansions by cause were 2224 MiB pause ratio and 1784 MiB free space. Do not equate cumulative changes with live occupancy, resident size or a leak. See also the mixed expansions and contraction attempts in 149, 152 and 153. No stock loop or JVM flag recommendation.

### 155 — Failed diagnostic isolating the free ratios

One change from 154. MinHeapFreeRatio 15 and MaxHeapFreeRatio 30, default G1 time policy. Same game, guard145, no explicit collection, radio override, JFR or validation. Initial 3356 MiB committed, compressor 2328 MiB, footprint 6148 at 48.54 s. Belt and normal teleport readiness passed. Reload reached readiness at 17365 ms. At 66.78 s heap 3922 / 4956, device 1695, footprint 8294 and compressor 4144. At 72.85 s heap 4158 / 4956, device 1107 and compressor 4068. Three consecutive warnings triggered save and clean exit. Kernel level 1, stable 359 MiB swap. The report rejected the route. No rejoin. A 1920 MiB shrink request at shutdown is excluded from gameplay comparisons.

The same default 7.69% time ratio target was logged. GC 108, 117, 121 and 126 expanded by 112, 280, 480 and 360 MiB between 54.477 and 56.145 s. Later GC 137 added 64 MiB for the minimum-free decision. GC 141 added 304 MiB on the pause ratio. Of the 1600 MiB commitment increase, 1536 MiB followed pause ratios. Do not deploy these settings. Do not change the system guard or repeat this route.

Offline lead for the next investigation. Use the private ReloadProfile outputs pack149, pack152 and pack153 from0.txt and from4.txt. First four seconds of each recorded reload estimated 11013 / 10667 / 11816 MiB transient traffic. FilePackResources.listResources accounted for 3803 / 5369 / 4572 MiB respectively. For 153 use 1798495023000 as start. The following sixteen seconds had 12784 / 12068 / 10638 MiB total. These recordings used diagnostic ratios. They locate a recurring early allocation burst, without identifying the allocating stacks at a particular GC in 155. The 147 directory cache did not establish a lower peak. Verify how much of the remaining burst is avoidable on recorded input before proposing further stock testing.

### Production candidate criteria set before run 157

Keep the existing 16 GiB host guard, validation off, normal packs, station configuration and 1–6 GiB heap. Target a fully guarded pair of factory reloads and rejoins plus a separate guarded dimension round trip at the same settings. Each requires no warning samples or new sustained swapping, normal pressure throughout, all saves matched and exit 0. No external GC. Compare settled post-GC occupancy, streams, weak server observations, direct buffers, DH ownership, Metal, in-flight work, footprint and commitment at equivalent stages. Investigate any progressive rise beyond identified caches or any uncleared retirement queue. Reject allocation failures, full collections in ordinary settled play and repeated GC pauses over 50 ms there. Separate transition pauses and application-requested disconnect collections. Before production adoption check steady 60 s Auto and Native averages and 1% lows against 125, investigating over 10% average or 15% low regression. These are project acceptance margins for this host, separate from unchanged safety thresholds. Preserve run 118 duration unless evidence suggests a new long-lived ownership problem.

### 157 — Failed second reload with GCTimeRatio 4 and free ratios 15/30

Renderer f80a7edb, HUD 0feff545, default station source. G1 logged a 20% pause ratio target. Baseline 3032 MiB committed, 1076 device. First reload ready in 17.618 s, 4112 committed, seven moving belt segments, five streams and zero pending or deferred work at capture 3. Rejoin triggered Minecraft's own disconnect collection (2986 → 2108 MiB, 285 ms). After Grand Teleport returned, 3448 committed and a 2680 MiB post-young sample. Two weak observations do not establish two retained servers. First reload added only 120 MiB through a pause decision. Every expansion on the second reload was minimum-free driven, 804 MiB total to 4252. GC 546 reported 3595 MiB after remark. System compressor 3961 MiB on one sample at 145.67 s. No further work dispatched. Two saves, clean exit 0 and guarded report rejected. Peak footprint 7685, RSS 5265 and swap unchanged at 351, kernel pressure normal. Shutdown collection excluded. Guard128 restored.

### 158 — confirmed single replacement, insufficient system margin

The existing 8192×4096 compute atlas required the initial storage conversion. Both real reloads kept the newly allocated writable handle unchanged. The two 143961-write submissions contained 184943752 bytes each. Device allocations immediately before commit were 1589460992 and 1601601536 bytes (153 recorded 1790787584 at the bearing, a different scene). Do not attribute every byte of the difference to the atlas. Diagnostic renderer bbe52ec0, HUD 0feff545. GCTimeRatio 4 with free ratios 10/20 reduced peak commitment to 3904 MiB. The first rejoin returned to 3240 committed, 2586 MiB after a young collection, one observed server, five open streams, no pending or deferred work at the baseline. Both reloads had at most 24.195 ms per logged GC pause. Game-requested full collection at disconnect took 322 ms. Compare with tools/backport/checks/pack/g1_phases.py on GC-enabled logs.

The peak footprint was lower than 157 (7289 vs 7685 MiB), but compressor occupancy reached 4247 MiB with two warning samples at the second reload. Stopped and saved both sessions, exit 0, no swap increase. Guarded report failed. Baseline compressor 2090 vs 1384 in 157. The system measurement is essential even with the smaller process.

### 159–160 — string sharing helped occupancy but did not pass two reloads

Same 158 configuration plus UseStringDeduplication, with Java 17 string and GC event logging and guard145. No forced collection, no validation. 159 assessed weather, three dimension changes and a rejoin. 70 guard samples without warning, footprint peak 6936 MiB, compressor 2916, swap 351 stable, two saves and normal exit. The first Nether capture had 1302 DH owners and 762277952 vertex bytes. After returning to the factory and reopening, 685 and 253019520, one observed server, five streams, no pending or deferred work, direct 72 MiB and Metal 1096. 206.8 MiB of cumulative string data deduplicated over the client lifetime. No claim of equivalent live savings.

160 matched the 158 factory lifecycle. First reload ready at 18.427 s. Game-requested collection on disconnect reduced heap to 1966 vs 2108 MiB in 157, taking 317 ms. First rejoin baseline one server, five streams, 685 DH owners, no deferred or outstanding work. Maximum young/remark pause in the two reload phases 20.120 ms. No settled full collections observed. Committed heap 2812 → 3600 → 3068 → 3792 MiB. Cumulative deduplication 412.4 MiB over 11.26 million strings. The second reload still failed with system compressor 4210 MiB, process peak 7388, no swap increase or kernel warning. Saved twice and exit 0. Two development warnings. Do not ship on this evidence. The 124 live histogram had 55 million objects, 4.4 million strings and 3.3 million HashMap nodes. Many model objects persist at similar counts across successful prior cycles. Object counts alone are not a retention path.

### 161 — compact headers on the cached Java 25 LTS, diagnostic only

Controlled against 160 with identical bytecode, packs, guard145, G1 targets, string sharing and scene. The VM and headers changed together. Compressor at start 2175 vs 2216 MiB. Ready times 17.407 and 17.474 s after reload requests. Both returns passed Grand Teleport readiness, five belt checks, three saves and exit 0. All 56 samples normal, peak footprint 7097 MiB, compressor 3521, unchanged swap and swap-outs. Maximum committed 3432 vs 3792 MiB. Largest reload pause 32.958 ms. Largest ready pause 13.833 ms. The only full collections were application-requested on disconnect (296, 291 and 298 ms), leaving 1889, 1906 and 2084 MiB. A second server remained weakly observable at the last rejoin. No proof of a new root or a steady plateau. Both returns saw five streams, 685 DH owners, 48 MiB direct and 1102 MiB device, zero pending and deferred. Do not extrapolate to a soak.

Do not ship this combination. The official LWJGL 3.3.1 ThreadLocalUtil warned about unsupported JNI. Its javap output falls back to 230 function entries plus reserved slots for unknown versions. Comparing the installed headers shows Java 25 adds IsVirtualThread and GetStringUTFLengthAsLong beyond Java 17. No evidence this caused an actual fault or the historic multiplayer abort. Keep the reference libraries and Java 17 target. The result shows value in reducing peak occupancy and says nothing about a production-safe library upgrade.

### 162 — common pool parallelism four, incomplete

Only change vs 160 on Java 17. ModernFix ReloadExecutor uses the common pool parallelism as the initial worker count. Observed reload threads 0–3 instead of 0–10. Factory baseline 2772 MiB committed. First reload 18.241 s, maximum GC pause 19.416 ms, committed 3652 vs 3600 MiB in 160. Reopen after a 314 ms game-requested GC left 3088 committed at readiness and one observed server, five open streams, 233 vs 471 cached decompressors. Peak footprint 6917, compressor 3177, no warnings or swap growth, two saves and clean exit. At rejoin just 861 MiB compressor margin remained, less than the 1053 MiB rise observed from baseline to peak. Stopped before a second reload. Do not recommend a global thread limit on these results.

### 163 — lower reclaimable waste threshold, rejected

160 plus G1HeapWastePercent=1 and region logging. First reload 17.355 s. Maximum committed 3596 vs 3600 MiB, mixed pauses six vs ten and longest pause 49.402 vs 20.120 ms during that reload. Counts times 4 MiB region size give space in old / humongous / survivor regions of 2328 / 124 / 12 at 46.842 s and 2908 / 220 / 4 at 62.316 s. These capacities include unused space. The dominant growth was old regions. After reopening, 2356 / 124 / 12 and 2940 MiB committed, five streams and one observed server. Peak footprint 7256 and compressor 3307. No warnings, two saves and exit 0. Stopped after one pair with less compressor margin than the first reload increase. Little peak benefit and higher maximum pause.

### 164 — 5/15 free band, not selected

Compared to 160 on Java 17. First reload committed peak 3408 vs 3600 MiB. 157 young/remark/cleanup pauses instead of 133, total 954 vs 827 ms, maximum 22.574 vs 20.120 ms. Several region allocation requests triggered expansion attempts, without an evacuation failure or full pause on reload. The disconnect took 317 ms and left 1967 MiB used. GC 401 and 410 expanded by 368 and 360 MiB on pause ratios. Rejoin committed 3072 vs 3068 MiB, one server and five streams. Peak footprint 7000 and compressor 3378 MiB. Stopped without warnings before second reload, two saves. Tighter ratios alone did not give enough margin.

### 165 — ordered atlas submission, first pair verified

The texture writer packs rows, but an encoded copy retains its source buffer until completion. A single replacement submission in 158 contained 184943752 bytes across 143961 writes. Closing a staging page on the CPU does not release this GPU reference. During TextureAtlas.upload only, split at page boundaries before new pages in that scope exceed 16 MiB per batch. Keep one submitted batch in flight while encoding the next. This is a batching target, not a hard limit on a large individual write, an earlier partially used page or unrelated work on the same command buffer. The final partial batch uses normal submission. No new queue, texture recycling, changes to animation kernels or disposal ahead of completion.

Guarded offline build batch165 passed 865 intermediary checks across 122 mixin targets, 329 Java/native signatures, shader stage cache checks and API-validated GPU readback. The same early mip and 48 successive 1 MiB writes peaked at 49 MiB unbatched vs 25 MiB batched in device allocation delta. Both levels matched all bytes. The test exercises nested scopes, recovery after an exception, completion before the last readback and normal submission outside the loading scope.

Run 165 used Java 17, 1–6 GiB, GCTimeRatio 4, minimum/maximum free 10/20, string deduplication, no validation, factory 8/64 Auto 1080p, eleven packs and guard158 instrumentation. No external GC. Between the first reload command and readiness, sum the probe records with over 300 writes. 158 and 165 matched in write count, packed bytes and hypothetical padded bytes (428108032). There were nine such records vs one. Highest device allocation at those submission boundaries fell from 1589460992 to 1454424064 bytes (128.78 MiB). The writable block atlas stayed on its new handle. The last record still included 53570352 bytes across multiple upload sources. This is a measured device improvement, not a 128.78 MiB promise for process footprint. 158 did not have string deduplication.

Ready in 18.084 s. Peak footprint 6947, RSS 5098, compressor 3281, swap 351 unchanged. No warnings across 38 guard samples. Committed peak on reload 3588 and after reopening 3060 MiB. Maximum reload pause 24.683 ms. Application-requested disconnect collection left 1979 MiB in 317 ms. First and rejoined baselines had zero pending or deferred work. Reopened with one observed server, five streams and 685 DH owners. Three belt checks, two saves, exit 0. The first compressor rise (2202 → 3281) exceeded the remaining margin after reopening (3074 MiB in use), so stopped before the second reload. Production memory acceptance is still open.

### Matched factory endpoints through 165

Use tools/backport/checks/pack/reopen_memory.py with private numbered logs. It requires a guard sample within two seconds and zero pending and deferred at baseline. Check the entire journal separately via lifecycle_report.py --guarded. Baselines in a failed run can precede a warning. Reopen means a reload followed by closing and reopening the world. Samples use MiB and are observations at readiness, not forced live sets.

| Run | Process footprint, initial → reopen → next | Heap committed | Device | System compressor |
| --- | --- | --- | --- | --- |
| 140 | 6116 → 6931 → 6960 | 3276 → 3776 → 3692 | 1094 → 1105 → 1105 | 2039 → 2684 → 2955 |
| 160 | 5507 → 6193 | 2812 → 3068 | 1090 → 1102 | 2177 → 3246 |
| 161 | 5255 → 5993 → 6080 | 2512 → 2824 → 2876 | 1082 → 1102 → 1102 | 2127 → 2803 → 3180 |
| 165 | 5515 → 6197 | 2772 → 3060 | 1074 → 1094 | 2202 → 3061 |

Across 158 and 160–165 the first pair added 444–866 MiB of footprint. In 165 RSS rose by 69 MiB, direct fell by 9 and heap used rose by 219. Do not assign a leak by subtracting overlapping charges. On the two earlier complete routes shown above, the second footprint step was only 29 and 87 MiB. Different builds and VMs prevent pooling these as a single trend. This prioritises comparing first-use native reservations, dirty pages and cached state across the first reopen, with a second matched endpoint when safe. The updated Java 17 build still needs that evidence.

### 166 — private memory maps at the first factory pair

Batch165 and guard145 with GC region logging. Fresh normal pressure, 1418 MiB system compressor before launch. No forced GC or Metal validation. At the factory, after the 18.218 s reload and after reopening, adjacent guard samples had 5457 / 6681 / 6253 MiB footprint, 2736 / 3576 / 3144 committed, 1073 / 1084 / 1090 device. vmmap summaries show 373.3 / 380.3 / 387.5 MiB allocated across malloc zones. Graphics dirty plus swapped stayed near 361–365 MiB. Untagged dirty plus swapped moved from about 3.5 to 4.7 to 4.3 GiB. This broad category includes the JVM and other mappings, so attributing the entire increase to malloc, Java or Metal is unjustified.

Two servers weakly observable after returning became one by capture 8 following a normal G1 marking cycle. Five streams throughout. Active belt at all four checks. Two saves and exit 0. Peak sampled footprint 6787, compressor 3379, zero warnings, swap 335 unchanged. Stopped before second pair with insufficient headroom. This is not a memory acceptance pass.

### Standalone LWJGL allocator control

The supplied ARM64 3.3.1 jemalloc library exposes 48 arenas, dirty decay 10000 ms and no detailed stats. Eight threads touched 256 native 64 KiB blocks each and freed all of them before waiting. At 1.0 and 3.6 s from process start, RSS 212896 KiB default vs 49072 KiB with only JE_MALLOC_CONF=dirty_decay_ms:0. Both exited 0. This is a short standalone estimate of temporarily retained pages. Different allocators can have different release behaviour under load. An earlier combined diagnostic with a background thread, four arenas and 500 ms decay produced an unsupported option warning and SIGSEGV inside libjemalloc at teardown. The failed standalone process and its harness were stopped. Do not enable that combination. Private crash report in pack167. No game was running. No conclusion about the historical multiplayer crash.

### 167 — LWJGL synchronous release, partial improvement only

Isolated child JE_MALLOC_CONF=dirty_decay_ms:0, no other change from 166. Same three endpoints gave 5571 / 6475 / 5935 MiB footprint, 2816 / 3588 / 3064 committed and 1081 / 1100 / 1099 Metal. The rejoined footprint was 318 MiB below 166 with 80 MiB lower commitment. Guard peaks 6553 footprint, 3260 compressor, swap unchanged at 335. Reload ready 17.710 s, maximum reload pause 26.705 ms, game-requested disconnect left 1970 MiB in 307 ms. Three belt checks, one server, five streams on return. No warnings and two saves. After additional play compressor reached 3208, less margin than first reload growth. Voluntary stop. No production recommendation. Initial host occupancy differs, so the control does not establish an improvement of fixed size.

### Bounded loader selection prototype, offline only

Porting Lib checks porting_lib:loader and loader on the root JSON object. A private prototype streamed past unrelated values, falling back to fresh full Gson decoding for custom loaders, documents over 8191 characters and ambiguous syntax. No mutable objects reused. A scan of 63186 model entries from the isolated mod archives with thirteen additional malformed, large and special inputs matched loader selection and custom documents. Allocated Java bytes dropped from 389 to 250 MiB across all inputs. This isolated saving is small relative to the 149/152/153 cumulative traffic and says little about overlapping live models. No shipping change.

### 168 — repeated factory gate passed on Java 17

Matched 166 with one new per-process property, -Dmodernfix.config.mixin.perf.dynamic_resources=true. ModernFix 5.25.2 logged the override. No JE_MALLOC_CONF or experimental JVM options. Unchanged renderer 8afacd0b, adapter 0feff545, all packs, 1080p Auto 8/64. Heap 1–6 GiB, G1 time ratio 4, free 10/20, string deduplication. Configuration file byte-identical after exit. This opts into on-demand loading and changes when mod models are baked. It requires an affected model compatibility check. The legacy Fabric ModelLoadingRegistryImpl LoaderInstance mixin reported no target. Hybrid Aquatic's two missing message_in_a_bottle variants are also missing on the control. Do not suppress errors.

Normal startup, two complete reload/rejoin pairs, two more consecutive reloads without disconnect and a third rejoin. Grand Teleport reached the intended factory camera on every entry. All eight readiness and moving belt checks passed, four saves and exit 0, no warnings in 78 samples. Pressure normal throughout, swap 335 MiB unchanged. Peak footprint 6093 MiB and compressor 3193. Elapsed about 233 s. Reload readiness 9.551 / 9.929 / 9.869 / 9.661 s. Initial reload committed peak 2820 vs 3576 in 166 and 43 pauses totalling 230 ms. Maximum over all reload pauses 22.389 ms. No allocation or evacuation failure. The only full pauses were requested by the game on disconnect. Post-disconnect 1267 / 1334 / 1364 MiB before opening again, vs 1981 in 166 for first disconnect. No forced collections.

| Factory baseline | Footprint | Committed | Heap used | Direct | Metal | System compressor |
| --- | --- | --- | --- | --- | --- | --- |
| Initial | 5353 | 2604 | 2026 | 61 | 1082 | 2259 |
| First reopen | 5903 | 2812 | 2248 | 54 | 1102 | 2947 |
| Second reopen | 5778 | 2500 | 2047 | 50 | 1102 | 2806 |
| Third reopen | 6033 | 2592 | 2082 | 53 | 1102 | 2776 |

All MiB. Each baseline had one observed server, five ZIP streams, 685 DH owners, zero pending and zero deferred. No progressive increase in equivalent settled heap or device observations. The post-disconnect growth warrants comparison on the representative route. This is an on-demand model loading result. It does not certify all mod workflows or determine steady-state performance.

### 169 — Java 17 dimension and exploration pass

Same configuration as 168. The separate bearing exists only in MetalRail-146. Excluded the two factory-save captures at its coordinates. The guarded Nether, End, Overworld ice coastline and return to factory all reached the requested pose and settled DH draws. 685 DH owners at the initial baseline, 1328 in Nether, 740 in End, 808 by the coast, 747 back at the belt and 685 after rejoin. At the final baseline all 39215 submissions complete, no deferred releases, one observed server and five streams. Device usage about 1082 → 1096 MiB between baselines. Seven ready events with animation, three belt checks, two saves, exit 0. Peak footprint 6353 MiB and compressor 3094, 67 samples with zero warnings and swap steady at 335 MiB. No new missing model error in the route. The prior Hybrid Aquatic model error remains.

### 170–171 — confirmed rail-world retention, corrected

The ordinary factory world did not reproduce this defect. In MetalRail-146 the server probe went 1 → 2 → 3 after two rejoins, even across game-requested full collections. 148 had also shown two on its first rejoin before on-demand models. Captured a private non-collecting heap snapshot after gameplay, with healthy pressure and before the isolated client saved and exited. Analysis ran alone after exit. Among 38600491 indexed instances and arrays, both stopped servers had strong paths via YUNG SafeStructureLocationTrigger and Lootr GenericTrigger. Both own listener maps keyed by PlayerAdvancements, pointing to Railways ConductorFakePlayerFabric and its server. The traversal excluded Reference.referent throughout. Excluding edges through advancement trackers left only the current server reachable. The snapshot contains unreachable objects too. No ownership conclusion comes from the raw instance count.

Railways 1.7.3 constructs its subclass directly. Fabric's existing cache cleanup cannot see it. The version-gated Fabric 0.6.6 lifecycle hook now adds weakly indexed subclass advancement trackers and unregisters them on SERVER_STOPPED for the matching server only. No active listeners, fake-player actions or world saves are bypassed. The original cached-player and level-key cleanup stays intact.

Remap da22b88c passed 867 bytecode checks across 122 targets and 329 Java/native signatures. 171 repeated the bearing reload and three reopens. Four baseline counts 1 / 1 / 1 / 1 for server, 5 streams and 677 DH owners every time, no pending commands or deferred releases. Metal 1051 / 1062 / 1063 / 1063 MiB. The conductor persisted at (25.5,191,-73.5). The 17-block assembly rotated before and after reload and after all three rejoins. Two saved cars, track, glass, bogeys, smokestack and lit moving materials visible. Skipped one extra close-up with alternating DH draw count. No readiness thresholds changed. 86 guard samples, zero warnings, peak footprint 5960 MiB, compressor 2596, stable swap, four saves and exit 0. Initial to third reopened footprints 4959 / 5175 / 5331 / 5566 MiB. Post-disconnect occupancy 1259 / 1481 / 1577 / 1604 MiB, including shutdown. Verify the trend with consecutive identical operations because the first route mixed reload, travel and reopening.

### 172 — repeated rail-world control passed

Five consecutive rejoins with the same save, pose and waiting policy. No intervening travel or reload. All six settled baselines had one weak server observation, five streams, 677 DH owners, 1051 MiB Metal, zero pending and zero deferred. Six conductor queries returned the same position. Adjacent process footprint in MiB 5124 / 4913 / 5040 / 5111 / 5094 / 5053. Direct buffers settled at 46–48 MiB. Application-requested disconnect collections before each reopening left 1342 / 1493 / 1530 / 1555 / 1560 MiB. The step attenuated and settled footprint did not grow progressively. Peak process 5503 MiB, compressor 2307, swap 335 unchanged, 66 normal samples, six saves and exit 0. No manual collections. Together 168–172 satisfy the targeted memory and lifecycle checks. Validate pacing before recommending the configuration. Preserve 118 as the duration test on its original binaries.

### 173 — guarded pacing passed, targeted production memory gate verified

For the December 27 isolated pack on this 16 GiB Mac use ARM64 Java 17 with default G1, ModernFix 5.25.2 and the following per-instance arguments.

```
-Xms1G -Xmx6G -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:GCTimeRatio=4 -XX:+UseStringDeduplication -Dmodernfix.config.mixin.perf.dynamic_resources=true
```

On-demand model loading was the effective change against 166. Keep the normal launcher first-thread support. Omit diagnostic ZIP opens, allocator overrides and validation. No heap increase or manual collection. Recheck models when changing pack versions.

On 171 binaries, after reload, the two 60 s controls passed against 125 (see benchmarks). Guard peak footprint 5651 MiB, RSS 4254, compressor 2784. Swap steady 335, pressure level 1, zero warnings in 98 samples. 236 collections and 831 ms aggregate collection time over 260.1 s of sampled endpoints including transitions. Individual pause tails are available from 168 only for this comparison. Restored Auto, saved all dimensions, exit 0. No Java or sampler process left.

Accept the scoped configuration on 168–173 evidence including 172's identical reopens. Continue guarding all subsequent tests. 118 remains the separate duration evidence on earlier binaries. Targeted validation exercised the changed model lifetime, conductor shutdown and upload paths. No progressive footprint trend requiring a new two-hour test was observed. The extracted archive still needs its own guarded smoke test.

### 174–175 — extracted build verification

174 omitted a flag used only by the private diagnostic agent. It reached the first settled factory view, then probe.LiveResources.read failed when opening the ZIP provider field for the first capture. Saved one world, exit 255, no pressure warnings. Kept the original journal, crash report and command. No packaged class used this reflective field. The diagnostic opening is absent from the installation profile.

175 used the same four files after restoring the private helper's access. Two entries, a resource reload, three belt checks, two saves and exit 0. Guard peak footprint 5874 MiB, RSS 4412, system compressor 2655, pressure level 1 for all 32 samples, swap 335 unchanged. Sampled endpoint ranges in MiB were 1547–2059 heap, 1976–2532 committed, 13–57 direct and 563–1087 device. Across 62.7 s between the sampled endpoints including loading and disconnect, 105 collections used 1048 ms in aggregate. Do not treat transition windows as a steady-state frame or GC benchmark. The first and second baselines recorded 2548/2548 and 9323/9323 completed submissions, zero pending or deferred, one observed server and five open ZIP streams. No manual collection. Postflight showed normal system pressure and no Java workload. This closes the extraction requirement while retaining the earlier memory and duration records.
