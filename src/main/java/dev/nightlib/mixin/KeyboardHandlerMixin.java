// src/main/java/dev/nightlib/mixin/KeyboardHandlerMixin.java
package dev.nightlib.mixin;

import dev.nightlib.client.NightLibClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void nightlib$onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (NightLibClient.onKeyInput(action, event)) {
            ci.cancel();
        }
    }
}
