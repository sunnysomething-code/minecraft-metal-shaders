# OpenGL call inventory

Run 96 scanned the isolated production directory with GlInventory.java using Java 17 and ASM. The probe was excluded. The 130 top-level JARs include 124 unchanged inventory entries, two updates, the renderer and three compatibility adapters. Scanning embedded JARs as well reached 618 archives and 77,888 class entries. Counts include repeated libraries, alternate loaders and unused methods. They describe instructions and method references before Mixin transforms. They are neither crash counts nor measurements of active rendering.

| Top-level source | LWJGL OpenGL sites | Disposition |
|---|---:|---|
| Create and dependencies | 398 | Four Catnip stencil calls have a Metal path. The remaining sites belong to Flywheel, whose GL backend is inactive. Test the standard path with dense moving contraptions. |
| Distant Horizons | 204 | Metal render definition in 3.4.0. Includes unused Forge and GL implementation classes. Check service and debug dispatch even when the native renderer owns the frame. |
| Axiom | 159 | ImGui uses Metal draw lists. Framebuffer and composite calls have adapters. Check annotation tools and extensions independently. |
| Xaero Minimap and World Map | 92 and 83 | Both require the maps adapter. Prioritize import, export and deleted resources when exercising additional workflows. |
| Metal renderer | 22 | Window setup and conditional vanilla branches in the texture and framebuffer mixins. |
| MaLiLib | 19 | ShaderProgram compile, link, validation and teardown routines. The run 103 literal type scan found only the class itself in 618 archives. No external caller established. Computed names and post-transform calls remain possible. |
| owo | 7 | Scissor and state adapter plus the run 93 BlurProgram copy. |
| Moonlight | 6 | Framebuffer pixel download and dynamic map mipmaps. |
| Skin Layers and Entity Culling | 4 each | Bundled TRender scissor and UI code. |
| Library Ferret | 3 | Scrolling interface state. |
| Supplementaries | 1 | Optional ImmediatelyFast map integration. ImmediatelyFast is excluded. |
| Armor Model API, AppleSkin and Custom Player Models | 1 each | Radiant blend state, HUD clipping and RGB transfer paths. Complete armor and CPM workflow tests still needed. |

The same scan records GLFW, generic JNI, RenderSystem and GlStateManager calls separately. The last category exposed the path behind the run 91 crash. The table cannot detect reflection or arbitrary native pointers. The three raw DH APPLE VAO dispatches are classified separately from shaderc and SPIRV-Cross. ProductionTargets exercises the packaged plugin on original game and DH bytecode. The guard raises a Java error when a covered GL call would execute on a Metal window. The optional JVMTI trace only reports first native resolution. A missing trace file cannot rule out an unsupported call.

The observed run 91 abort was in the Create configuration framebuffer copy. No evidence establishes the caller in the separate multiplayer abort.
