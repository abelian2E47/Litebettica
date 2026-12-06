package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.abelian.litebettica.client.Chrome;
import com.abelian.litebettica.client.ManagerInput;

import fi.dy.masa.litematica.gui.GuiSchematicLoad;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Adds the clickable path next to Litematica's own title, and draws the rubber band and the
 * context menu at the very end of the screen render so both stay on top of the list, the info
 * strip and the screen buttons.
 *
 * <p>MaLiLib 0.27 draws titles with its own {@link GuiContext} wrapper (a GuiGraphics subclass)
 * while the screen render still gets the plain draw context.
 */
@Mixin(value = GuiBase.class, remap = false)
public class GuiBaseMixin {
	@Inject(method = "drawTitle", at = @At("TAIL"), require = 0, remap = false)
	private void litebettica$breadcrumb(GuiContext graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
		if ((Object) this instanceof GuiSchematicLoad) {
			Chrome.breadcrumb(graphics, this, mouseX, mouseY);
		}
	}

	@Inject(method = "render", at = @At("TAIL"), require = 0, remap = false)
	private void litebettica$drawOverlays(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
		ManagerInput.overlay(this, graphics, mouseX, mouseY);
	}
}
