package com.abelian.litebettica.client;

import java.nio.file.Path;

import com.abelian.litebettica.Litebettica;
import com.abelian.litebettica.client.api.Litematica;
import com.abelian.litebettica.client.fs.FileOps;

import fi.dy.masa.litematica.gui.GuiSchematicLoad;
import fi.dy.masa.litematica.gui.GuiSchematicSave;
import fi.dy.masa.malilib.gui.GuiBase;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Client entry point: hotkeys and the selection -> schematic helpers. */
public class LitebetticaClient implements ClientModInitializer {
	public static final int KEY_OPEN = GLFW.GLFW_KEY_B;

	private static boolean prevOpen;
	private static boolean prevSave;

	@Override
	public void onInitializeClient() {
		LitebetticaConfig.load();
		ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
		Litebettica.LOGGER.info("Litebettica ready (Litematica found: {})", Litematica.available());
	}

	/** Polled once per client tick; no key binding is registered so nothing clashes. */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		boolean open = down(mc, KEY_OPEN);
		if (open && !prevOpen && mc.screen == null) {
			GuiBase.openGui(new GuiSchematicLoad());
		}
		prevOpen = open;

		boolean save = Screen.hasControlDown() && down(mc, GLFW.GLFW_KEY_S);
		if (save && !prevSave && mc.screen == null) {
			if (Screen.hasShiftDown()) {
				GuiBase.openGui(new GuiSchematicSave());
			} else {
				quickSave(mc);
			}
		}
		prevSave = save;
	}

	private static boolean down(Minecraft mc, int key) {
		return com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow().getWindow(), key);
	}

	public static void quickSave(Minecraft mc) {
		Path root = Litematica.schematicsDir().toPath();
		Path temp = root.resolve(LitebetticaConfig.get().tempFolder);
		String name = FileOps.stamp();
		boolean ok = Litematica.saveSelection(temp, name);
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal("[Litebettica] " + (ok
					? "已保存到 " + LitebetticaConfig.get().tempFolder + "/" + name + ".litematic"
					: "保存失败：请先用 Litematica 框选一个区域")), true);
		}
	}

	public static void notify(Minecraft mc, String message) {
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal("[Litebettica] " + message), true);
		}
	}
}
