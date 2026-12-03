package com.mrorangemist.xaeroaddon.client.mixin;

import com.mrorangemist.xaeroaddon.client.ChunkbaseOverlay;
import com.mrorangemist.xaeroaddon.client.XaeroBiomeSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;

@Mixin(value = GuiMap.class, remap = false)
public abstract class MixinGuiMap {

	@Shadow
	private double cameraX;

	@Shadow
	private double cameraZ;

	@Shadow
	private double scale;

	@Shadow
	private MapProcessor mapProcessor;

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void xaeroaddon$extractOverlay(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		try {
			ResourceKey<Level> viewedDim;
			try {
				viewedDim = mapProcessor.getMapWorld().getCurrentDimension().getDimId();
			} catch (Exception e) {
				viewedDim = Minecraft.getInstance().level != null
						? Minecraft.getInstance().level.dimension()
						: null;
			}
			if (viewedDim != null) {
				XaeroBiomeSource.setProcessor(mapProcessor);
				ChunkbaseOverlay.render(extractor, cameraX, cameraZ, scale, mouseX, mouseY, viewedDim);
			}
		} catch (Exception e) {
			ChunkbaseOverlay.logRenderError(e);
		}
	}
}
