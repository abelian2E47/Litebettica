package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.abelian.litebettica.client.Chrome;
import com.abelian.litebettica.client.ManagerButtons;

import fi.dy.masa.litematica.gui.GuiSchematicLoad;

/**
 * Puts the manager tool row between Litematica's title and its file list: the list moves down by
 * one button row.
 *
 * <p>Litematica 0.19.x (Minecraft 1.21) has no selection listener on the schematic screen: the
 * button list is built once in {@code initGui} and then left alone. {@link ManagerButtons#sync}
 * therefore re-attaches the tool row whenever the screen's button list no longer holds it, which
 * covers both a rebuild by Litematica (the newer versions) and a plain clear.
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
}
