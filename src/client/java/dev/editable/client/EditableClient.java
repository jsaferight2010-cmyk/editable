package dev.editable.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLScancode;
import dev.editable.ClientBridge;
import dev.editable.net.EditPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class EditableClient implements ClientModInitializer {
	/** Default: the ` key (left of 1). Rebind in Options > Controls > Key Binds > Miscellaneous. */
	public static KeyMapping EDIT_KEY;

	@Override
	public void onInitializeClient() {
		EDIT_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.editable.edit",
				InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_GRAVE, KeyMapping.Category.MISC));

		ClientBridge.opener = id -> Minecraft.getInstance().execute(() -> open(id));

		ClientPlayNetworking.registerGlobalReceiver(EditPayloads.Data.TYPE, (payload, context) ->
				Minecraft.getInstance().execute(() -> EditorScreen.receive(payload.json())));
	}

	/** Open the editor for whatever the player is doing right now. */
	public static void openForContext() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Entity target = mc.crosshairPickEntity;
		if (target == null && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY && mc.hitResult instanceof EntityHitResult eh) {
			target = eh.getEntity();
		}
		open(target != null ? target.getId() : -1);
	}

	static void open(int entityId) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		String tab;
		String last = ClientState.get().lastTab;
		boolean holding = !mc.player.getMainHandItem().isEmpty() && !(mc.player.getMainHandItem().getItem() instanceof dev.editable.EditWandItem);
		if (entityId >= 0) tab = "target";
		else if (last != null && !last.equals("target") && !(last.equals("item") && !holding)) tab = last; // back where you were
		else if (holding) tab = "item";
		else tab = "you";
		EditorScreen screen = new EditorScreen(entityId, tab);
		mc.gui.setScreen(screen);
		ClientPlayNetworking.send(new EditPayloads.Request(entityId, tab));
	}
}
