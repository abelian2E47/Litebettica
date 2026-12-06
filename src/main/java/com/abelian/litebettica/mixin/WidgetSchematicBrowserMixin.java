package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.abelian.litebettica.client.Browser;
import com.abelian.litebettica.client.InfoWindow;
import com.abelian.litebettica.client.VersionPanel;

import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Layout of the schematic browser: the list takes the whole width (the info panel moved to a
 * strip under it), folds inward for the version child window, and the child window is drawn next
 * to it.
 */
@Mixin(value = WidgetSchematicBrowser.class, remap = false)
public class WidgetSchematicBrowserMixin {
	/**
	 * Litematica reserves a right hand column for its info panel. That column is a strip under the
	 * list now, so the list gets the width back - and gives {@link VersionPanel#GAP} to the version
	 * child window while it is open.
	 */
	@Inject(method = "getBrowserWidthForTotalWidth", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private void litebettica$fullWidthList(int width, CallbackInfoReturnable<Integer> cir) {
		int value = cir.getReturnValue() + Math.max(0, Browser.intField(this, 170, "infoWidth"));
		if (VersionPanel.current(this) != null) {
			value -= VersionPanel.GAP;
		}
		cir.setReturnValue(Math.max(120, value));
	}

	@Inject(method = "drawAdditionalContents", at = @At("TAIL"), require = 0, remap = false)
	private void litebettica$drawVersions(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
		VersionPanel.render(graphics, this);
	}

	/** The strip under the list replaces Litematica's right hand info panel. */
	@Inject(method = "drawSelectedSchematicInfo", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$infoStrip(GuiGraphics graphics, DirectoryEntry entry, CallbackInfo ci) {
		InfoWindow.draw(graphics, this, entry);
		ci.cancel();
	}
}
