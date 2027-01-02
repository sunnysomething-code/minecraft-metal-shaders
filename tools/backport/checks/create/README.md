# Rigid Create instance parity check

Separate experiment. This is a vertex-only offscreen readback, with no production entry point or gameplay speed claim. Build from this directory on a Metal-capable Mac.

```sh
xcrun clang++ -std=c++17 -Wall -Wextra -Werror -O2 -fobjc-arc -framework Foundation -framework Metal replay.mm -o /tmp/rc3-instance-check
/tmp/rc3-instance-check rigid.metal /path/to/private-snapshot.bin
```

Use one bounded snapshot per frame, never export player or world content. The private controller records the fully composed model and normal matrices immediately before Create Better FPS iterates its template. It copies the builder interval immediately afterwards. Only exact vanilla builders without CPU diffuse, sprite shift or world-light evaluation are eligible. For reference captures use a single render thread, independent frames and a 12 MiB upper bound. Reject a capture if cursor advance differs from the vertex count times stride.

## Snapshot contract

Little-endian records repeat up to EOF. Each begins with four uint32 values giving the frame-local template identity, vertex count (whole quads), captured stride (32 block or 36 entity) and first-use flag (1 or 0). Each instance contains a column-major float4x4, a float3x3 padded to three float4 columns, then four uint32 values for packed RGBA, overlay override (all bits set to inherit), mixed light floor (zero to inherit) and padding. The first occurrence of each template carries nine words per vertex in position xyz, colour, uv, overlay, light and packed signed normal order. Every record ends with the original game vertex bytes. The output comparator ignores the normal padding byte and absent block overlay, allows 0.00002 block position error and one signed normal quantisation step, and requires exact UV, colour, light and present overlay values.

## Run 260

On January 2 the guarded workshop had 112 moving belt segments and eight live bearings. Absolute bearing phase changed from 1894.43 to 1990.29. Two straight views each yielded 262 eligible instances (33,456 vertices), five templates and 1,070,592 bytes of expanded block geometry. Reusable input was 12,384 bytes plus 33,536 bytes per frame. The third angled view had 48 instances (5,936 vertices), 189,952 bytes expanded and 6,144 bytes of instance input. All three GPU readbacks matched the game. Maximum position error 0.000003815 block, zero changed normal bytes, exact remaining populated attributes. The first attachment-free test needed an explicit raster sample count. The corrected sample passed Metal validation.

The 96.87% smaller recurring input applies only to the eligible vertices. 200 animated-UV and 12 level-light submissions were excluded per straight frame. The game already batches many submissions into one draw. Grouping by identity is allowed only in this readback. Live work must preserve ordering, lighting, shader attributes, secondary consumers and geometry for next-frame shadow casting. Retire buffers on completion and discard cached templates on resource reload. No synchronous readback, test probe or snapshot belongs in a release.

## Packed CPU comparison · 261

The opt-in switch `-Dmcopt.create.rigid=true` on this branch expands rigid templates directly into the existing vanilla block stream. It preserves submission order and the shadow blit's original input. This is a separate CPU measurement. The GPU prototype still writes only to the offline readback. Neither is enabled in the production renderer.

Run `mcopt.metal.compat.RigidChecks` against the same snapshots on the named Java 17 development classpath with the renderer classes. For 260 all 72,848 block vertices matched, including every position word and all three normal bytes. Contiguous canaries were intact. The bytecode dispatch check exercised the matched, scalar and altered consumer paths on Create Better FPS 1.1.2 and confirmed the shared reset.

261 used the rigid261b remapped pair. Verification covered 878 target checks across 124 mixins, 156 translated stages and 89 programs. 44 render-thread samples included RigidBatch.write, confirming the path ran. The 112 active belt segments and eight running bearings persisted through a resource reload with a changed phase. Visual inspection showed the belts, moving parts, contrasting sides and intact geometry before and after. This does not prove all dynamic lighting or moving shadows match, and the run included profiling. The client saved and exited normally.
