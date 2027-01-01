# Mellow 3.5 on Metal · feasibility only

Keep this out of the RC3 runtime and package. A dedicated port with a pinned input is feasible to prototype. General Iris compatibility is a separate renderer project. Neither has a measured speedup.

## Scope and provenance

The local [Mellow 3.5](https://modrinth.com/shader/mellow/version/3.5) benchmark archive has SHA-256 b46c5460cae9afe4d5b68bf6ac398661c01278d1c50b99070931f1477ecf8899. Its top-level LICENSE says MIT, copyright 2026 TheCMK. It also contains LICENSE-APACHE and third-party notices including in the tonemap and DH code. Preserve file-specific notices and identify texture and binary lookup-table provenance before distributing derivatives. The simplest research input is the user's own archive, without redistributing its contents. The tested Iris 1.7.6+mc1.20.1 JAR declares LGPL-3.0-only. Keep any fork and its sources separately reviewable. No shader pack or Iris code is copied here.

[Luxium](https://github.com/hecbatista/luxium) targets Metallum. [GraftShaders](https://github.com/korendotcs/GraftShaders) targets Graft. These are examples of integration into a particular renderer. Neither repository establishes Mellow 3.5 compatibility with this Fabric version, DH build or native command path. No third-party renderer was installed.

## What an implementation needs

The archive's overworld directory contains terrain, hand, block, entity, weather, sky and water programs, shadows, two deferred stages, composite through composite13, final, compute, DH and additional mod entry points. These are possible programs, not a count of passes active per frame. The other two dimensions have their own entry points. The pack uses stage-specific texture rebinding, 3D noise and SMAA tables. Optional custom images include paired RGBA8 volumes. A 256³ pair alone is 128 MiB, 384³ is 432 MiB and 512³ is 1 GiB before any extra resources. Resolve the selected features first on the 16 GiB machine.

* A **dedicated port** can pin the archive, dimensions and active defines, map compact terrain, fluid, entity, light, material and shadow attributes to known layouts, and implement the pack's render graph explicitly. Keep its lighting and final transfer function separate from the original Metal Shaders HDR and post chain to avoid double processing.
* **General compatibility** would also require the Iris preprocessor, properties and option semantics, legacy built-ins, program fallbacks, custom uniforms and expressions, per-stage texture aliases, buffer flips, image and storage hazards, multi-target blend state and reload invalidation. Existing shaderc and [SPIRV-Cross](https://github.com/KhronosGroup/SPIRV-Cross) translation can assist GLSL to SPIR-V to MSL. It does not supply these engine contracts. Every pack expands the testing surface.
* [Iris DH contracts](https://shaders.properties/current/reference/mod-support/distant_horizons/) require distinct projection and depth information. Reconcile reversed depth, UV origin, LOD fade, opaque versus translucent snapshots, and pass ordering with independent shoreline and overlap captures. This archive supplies dh_terrain and dh_water and lacks dh_generic. Keep the current Mellow comparison's generic-object difference explicit.

## Decision sequence

1. On a separate branch generate an off-line pass and resource inventory from the user's local archive with the actual benchmark defines. Record missing capabilities, active sampler and attachment formats, memory lifetimes and legal notices. Reject unknown inputs explicitly.
2. Compare a fixed scene against the existing Iris control at each boundary, starting with opaque depth, material IDs and normal orientation. Add shadows, translucent water, temporal history, DH and final grading independently. Require single-application tone mapping and matched motion and disocclusion.
3. Estimate peak residency from overlapping lifetimes before a guarded launch. Then measure GPU time per pass, bandwidth, stutters, memory, reloads and power. Test both capped and uncapped with matching AA, internal resolution and DH coverage. The original OpenGL numbers cannot predict the Metal result. Only then decide whether a general loader merits further investment.

## Narrowed first target from run 249

The local Iris control logged Mellow v3.5, FANCY, zero user changes. Cross-check the ZIP's shaders.properties with lib/settings.glsl, lang/en_US.lang, global/configurations.glsl and program/deferred1.fsh. The following is a static reading of that preset. An Iris draw trace would still be needed to certify runtime pass order and sampler bindings.

* Fancy enables water normals and bloom. The reflection setting is 3, labelled “Flipped Image”. TAA mode 0 is off. SMAA, god rays, SSAO, low-quality depth and image sharpening are off. These results must not be sold as equivalent to the full Metal temporal, volumetric and reflection workload. Preserve the control's missing generic DH object pass as a comparison caveat.
* The default coloured lights setting is zero. Exclude the paired voxel images, begin, composite and composite1 in a **Fancy-only** feasibility prototype. Bloom selects composite2 through composite7. Keep composite8, deferred1 and final. SMAA, chromatic aberration and depth of field gates drop composite9 through composite13. The low-quality depth gate disables deferred. None of these exclusions is appropriate for a general loader.
* The declared packed HDR targets are colortex0, 1, 8, 9 and gaux1. Budget four bytes per pixel per copy. colortex2 is RGBA8 and gaux2 is RG16 at one quarter width and height. colortex9 is fixed at 256². Treat shadowcolor0's compact R3_G3_B2 independently and check precision and conversions against Iris. Do not sum declarations as if every name were a unique live attachment. Noise, cloud, LUT and water resources reuse stage-dependent bindings.
* The archive has explicit dh_terrain and dh_water fragment entry points. A first offline test should compare those and the near opaque pass's depth and material outputs at the same camera as 249. Reuse existing Metal binding and shader translation checks only after resolving Iris preprocessing and replacing implicit GL state. No third-party code or assets enter the renderer or the preview.
