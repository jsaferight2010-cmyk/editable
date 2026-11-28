package dev.editable.client.mixin;

import dev.editable.client.EditableClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The edit key wins over every other key binding on the same key: we see the key press before
 * Minecraft hands it to any key binding (vanilla or modded) and swallow it.
 */
@Mixin(value = KeyboardHandler.class, priority = 100)
public abstract class KeyboardHandlerMixin {
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void editable$editKeyFirst(long window, int action, KeyEvent event, CallbackInfo ci) {
		if (EditableClient.EDIT_KEY == null || !EditableClient.EDIT_KEY.matches(event)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) return; // in menus/chat the key types normally
		if (action == 1) EditableClient.openForContext(); // 1 = pressed
		ci.cancel(); // press, repeat and release: nobody else gets this key
	}
}
