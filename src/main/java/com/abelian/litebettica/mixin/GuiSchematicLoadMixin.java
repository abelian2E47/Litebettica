package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.abelian.litebettica.client.Chrome;
import com.abelian.litebettica.client.ManagerButtons;

import fi.dy.masa.litematica.gui.GuiSchematicLoad;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;

/**
 * Puts the manager tool row between Litematica's title and its file list: the list moves down by
 * one button row, and the toolbar is re-added whenever Litematica rebuilds its own buttons.
 */
@Mixin(value = GuiSchematicLoad.class, remap = false)
public class GuiSchematicLoadMixin {
	/** Litematica puts the list at y=24; the tool row needs the space above it. */
	@ModifyArg(method = "<init>", at = @At(value = "INVOKE",
			target = "Lfi/dy/masa/litematica/gui/GuiSchematicBrowserBase;<init>(II)V"), index = 1, require = 0, remap = false)
	private static int litebettica$shiftList(int y) {
		return y + Chrome.TOP_SHIFT;
	}

	@Inject(method = "initGui", at = @At("TAIL"), remap = false)
	private void litebettica$addToolbar(CallbackInfo ci) {
		ManagerButtons.addTo((GuiSchematicLoad) (Object) this);
	}

	/**
	 * Litematica drops every button and rebuilds its own on each selection change, so the tool row
	 * has to come back with them. {@link ManagerButtons#sync} also re-attaches the row if this
	 * hook ever stops matching.
	 */
	@Inject(method = "onSelectionChange", at = @At("TAIL"), require = 0, remap = false)
	private void litebettica$selectionChanged(DirectoryEntry entry, CallbackInfo ci) {
		ManagerButtons.addTo((GuiSchematicLoad) (Object) this);
	}
}
