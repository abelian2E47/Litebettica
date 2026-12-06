package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.abelian.litebettica.client.InfoWindow;

import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.GuiSchematicLoad;

/** The list gives up the height of the tool row and of the info strip under it. */
@Mixin(value = GuiSchematicBrowserBase.class, remap = false)
public class GuiSchematicBrowserBaseMixin {
	@Inject(method = "getBrowserHeight", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private void litebettica$reserveRows(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this instanceof GuiSchematicLoad) {
			cir.setReturnValue(InfoWindow.listHeight(cir.getReturnValue() + 70));
		}
	}
}
