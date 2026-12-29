# RC2 investigation • 30 December

RC1 remains the released baseline. No RC2 binary approved. Only the isolated instances ran. Personal installation, logs, recordings and cached terrain were read-only. No server connection. All scene locations and raw diagnostics remain private.

## Personal evidence and run 176

* In the 08:49:49 recording, the overhead pattern at 3–6 s resembles the one visible with the overlay around 35 s. Sampled cached columns included 43 Chipped big soul lanterns with black stained glass panes directly above. An isolated lantern and pane reproduced a small blue, dark-framed suspended object in daylight and darkness without a contraption. This explains a plausible source of the pattern. Neither the cache nor a video proves the identity of every dot or whether additional hanging details should be visible. Do not cull these blocks.
* At 35 s DH identifies a client-only world without server DH support. Render Loader and LOD Builder show 12 and 31 pending. At about 55 s they show zero pending, with finished counts up by 316 and 75. The interval includes client work. It cannot establish server latency, upload time or when the initial request began.
* The 08:56:52 clip shows shafts changing across aligned tree trunks during lateral movement around 4–5 s. Backlit parallel logs at sunset gave bright broad bands in the isolated world. Three fixed poses, six consecutive frames each, had a 99th percentile red-channel change of 2/255 in the central 1380 × 565 region. A moving-camera defect remains possible.
* The 08:58:01 clip retains warm local lighting and coloured surfaces at night. The installed renderer and adapters matched RC1. Observed output was SDR at 1080p, Balanced at 75% internal. A saved preset alone does not identify the active configuration. The upstream look includes a luminance-dependent rod response with default strength 0.55. On an isolated green wool patch the mean RGB was 21/64/8 by day and 17/30/23 at night. A temporary zero rod response gave 13/34/8. Restoring the default returned 17/30/23 at both 75% and native. Purple under moonlight was 11/9/30 and under a torch 84/32/77. No grading changes justified by this test alone.
* Post-join model warnings included Hybrid Aquatic bottle variants and a Supplementaries sign loader fallback. The bottle error also occurs on the separate OpenGL stack. No post-join Metal command failure was identified. Successful personal connections do not resolve the historical LWJGL abort.

## Isolated workload

Java 17 and the RC1 memory profile. Same disposable forest overlook, 1920 × 1080, 8 chunks, DH 3.4.0 medium at 64, clear fixed time, VSync off. No API validation. No frame timing during teleportation or loading. External device counters include other processes.

177 used separate diagnostic GPU timers. At the settled view, cloud shadow, march, resolve and dome together cost about 0.6 ms, light shafts about 0.35 ms, near shadow and tint about 0.42 ms combined. These partial timings exclude other render work and overlap is possible. After the initial 8.49 s camera transition, geometry quiet took another 2.90 s. Switching to the 96 preset at 120 FPS went from 195 draws and 4.47 M vertices to 398 and 8.89 M. The probe recorded 2,144 uploads and 6.95 s until geometry quiet. Returning to 64 uncapped recorded 1,215 uploads and 5.70 s. These are separate transitions with different workloads.

178 loaded Mellow 3.5 with Iris 1.7.6, Sodium 0.5.13 and Indium 1.0.36. DH reported generic rendering unsupported on Mac and dereferenced a null shader in GlGenericObjectRenderer.preRender. No steady DH sample. The guard saved and exited at idle.
