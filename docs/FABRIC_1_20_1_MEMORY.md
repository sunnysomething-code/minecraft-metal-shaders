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
