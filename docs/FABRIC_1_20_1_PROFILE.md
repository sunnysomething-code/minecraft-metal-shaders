# NoodleBox 4 memory profile for Apple M6

Use this profile only in the isolated instance described in INSTALL.md. The test machine has 16 GiB unified memory. The tested runtime was ARM64 Temurin 17.0.21.1+2 with G1. The combined pack includes ModernFix 5.25.2+mc1.20.1. Use the launcher's normal first-thread support on macOS.

## Per-instance arguments

```text
-Xms1G -Xmx6G -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:GCTimeRatio=4 -XX:+UseStringDeduplication -Dmodernfix.config.mixin.perf.dynamic_resources=true
```

If the launcher sets the heap separately, choose 1024 MiB initial and 6144 MiB maximum there and omit both heap switches. Remove duplicate memory arguments and conflicting collector overrides in this copy. Keep Metal API validation, GL tracing and allocator experiments off. Keep the original pack's graphics settings. Check the log for `Configured mixin.perf.dynamic_resources to 'true' via JVM property` and the Metal device name. A warning about the old Fabric ModelLoadingRegistryImpl LoaderInstance hook also appeared in the successful runs. Investigate any newly missing models.

## Why this configuration

Stock G1 expanded committed memory during reloads. Free-space ratios alone and the tested ZIP caching changes did not solve the whole-process pressure problem. Java 25 had unresolved LWJGL and world-lifetime concerns. We kept Java 17 and the 6 GiB limit. On-demand model loading reduced overlapping work during resource reload. The per-instance property was the only new configuration change from run 166 to 168.

| Check | Result |
|---|---|
| First reload in 166 and 168 | Peak committed heap 3576 → 2820 MiB. Time to readiness 18.218 → 9.551 s. |
| Factory in 168 | Four reloads including a consecutive pair, three reopens, eight belt checks. Maximum observed reload GC pause 22.389 ms. Peak footprint 6093 MiB. |
| Travel in 169 | Nether, End, ice coast and factory return, then rejoin. Peak footprint 6353 MiB. |
| Railways in 170–172 | Stopped servers stayed reachable via conductor advancement listeners. Targeted cleanup restored one observed server at six matched baselines. Five reopens ended at 5053 MiB footprint versus 5124 initially. |
| Pacing in 173 | 1080p Auto and Native passed both regression limits after reload. Peak footprint 5651 MiB. See BENCHMARKS.md. |

The targeted acceptance runs used no forced collections, protective stops or additional swap. The game still requests collections on disconnect. Process footprint, RSS, Metal, compressed memory and Java heap overlap. Do not add these figures. The separate 7205.6-second test used earlier binaries and had no system pressure trace.

## Safe first session

Use one client and a disposable single-player save. Start with normal macOS memory pressure and no heavy parallel build or profiling task. The private test guard is separate from the distributed mod. Watch Memory Pressure and Swap Used in Activity Monitor. If pressure rises persistently or macOS warns, save and quit promptly. Avoid another reload or automatic relaunch. Keep the log private and record the last operation and pressure trend. Do not raise the heap to compensate. Different mods, packs and settings require separate checks.
