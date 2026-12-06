package com.abelian.litebettica.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import fi.dy.masa.malilib.gui.widgets.WidgetListBase;

/** Turns on MaLiLib's built-in multi selection and exposes the entry list. */
@Mixin(value = WidgetListBase.class, remap = false)
public interface WidgetListBaseAccessor {
	@Accessor(value = "allowMultiSelection", remap = false)
	void litebettica$allowMultiSelection(boolean value);

	@Accessor(value = "listContents", remap = false)
	List<Object> litebettica$listContents();

	/** The row widgets that are currently created, i.e. the visible entries with their rects. */
	@Accessor(value = "listWidgets", remap = false)
	List<Object> litebettica$listWidgets();
}
