// src/main/java/dev/nightlib/mixin/MouseHandlerMixin.java
package dev.nightlib.mixin;

import dev.nightlib.client.NightLibClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void nightlib$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        if (NightLibClient.onMouseInput(buttonInfo.button(), action, buttonInfo.modifiers())) {
            ci.cancel();
        }
    }
}
