package com.ifels.cfx.wands.mixin;

import com.ifels.cfx.wands.WandsKeyBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Building Wands' raw key read point on MC 26.4 (Fabric and NeoForge, Building Wands 3.3.5).
 *
 * <p>26.3 moved Minecraft's input from GLFW to SDL; Building Wands 3.3.5 on 26.4 still routes every
 * wand key through {@code Compat.isKeyDown(long, int)}, but that method now indexes SDL's
 * keyboard state ({@code SDLKeyboard.SDL_GetKeyboardState()}) with the scancode taken from
 * {@code KeyMapping}.
 *
 * <p>{@code WandsModClient.client_tick} polls every wand key with
 * {@code Compat.isKeyDown(window, keyCode)}, which reads the native SDL buffer directly — it
 * reads neither {@code KeyMapping.isDown()} nor {@code InputConstants.isKeyDown()}, and the
 * native buffer cannot be mixin'd either. So the bridge sits on Building Wands' own read point:
 * only when the raw read says up does it ask {@link WandsKeyBridge} whether ControlFlex is
 * driving the key, and a physical press returns unchanged.</p>
 *
 * <p>{@code @Pseudo} plus {@code require = 0} keep the patch fail-soft: if a future Building
 * Wands removes or renames this method, the bridge loads and simply does nothing instead of
 * crashing the game.</p>
 */
@Pseudo
@Mixin(targets = "net.nicguzzo.wands.compat.Compat", remap = false)
public abstract class WandsKeyPollMixin {

    @Inject(method = "isKeyDown", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void cfx$controllerKeyDown(long window, int key, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            return;
        }
        if (!WandsKeyBridge.isControllerKeyDown(window, key)) {
            return;
        }
        WandsKeyBridge.reportFirstDelivery(key);
        cir.setReturnValue(true);
    }
}
