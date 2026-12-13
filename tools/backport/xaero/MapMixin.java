// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.maps.mixin;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(remap = false, targets = {
	"xaero.common.exception.OpenGLException",
	"xaero.common.graphics.ImprovedFramebuffer",
	"xaero.common.graphics.PixelBuffers",
	"xaero.common.icon.XaeroIconAtlas$Builder",
	"xaero.common.minimap.region.MinimapChunk",
	"xaero.common.minimap.render.MinimapFBORenderer",
	"xaero.common.minimap.render.MinimapRenderer",
	"xaero.common.minimap.render.MinimapRendererHelper",
	"xaero.common.minimap.write.MinimapWriter",
	"xaero.common.mods.SupportXaeroWorldmap",
	"xaero.hud.minimap.radar.icon.RadarIconManager",
	"xaero.hud.minimap.radar.icon.creator.RadarIconCreator",
	"xaero.hud.minimap.radar.icon.creator.render.form.model.part.RadarIconModelPartPrerenderer",
	"xaero.hud.minimap.radar.icon.creator.render.form.sprite.RadarIconSpriteFormPrerenderer",
	"xaero.hud.minimap.radar.icon.creator.render.trace.EntityRenderTracer",
	"xaero.hud.render.HudRenderer",
	"xaero.lib.client.gui.widget.online.loader.ImageWidgetLoader",
	"xaero.map.MapLimiter",
	"xaero.map.MapProcessor",
	"xaero.map.element.MapElementRenderHandler",
	"xaero.map.exception.OpenGLException",
	"xaero.map.file.export.PNGExporter",
	"xaero.map.graphics.GLObjectDeleter",
	"xaero.map.graphics.ImprovedFramebuffer",
	"xaero.map.graphics.PixelBuffers",
	"xaero.map.graphics.TextureUpload$BranchDownload",
	"xaero.map.graphics.TextureUpload$BranchUpdate",
	"xaero.map.graphics.TextureUpload$Compressed",
	"xaero.map.graphics.TextureUpload$Normal",
	"xaero.map.graphics.TextureUpload$SubsequentNormal",
	"xaero.map.graphics.TextureUploadBenchmark",
	"xaero.map.graphics.TextureUploader",
	"xaero.map.gui.GuiMap",
	"xaero.map.icon.XaeroIconAtlas$Builder",
	"xaero.map.misc.Misc",
	"xaero.map.region.texture.LeafRegionTexture",
	"xaero.map.region.texture.RegionTexture"
})
abstract class MapMixin {}
