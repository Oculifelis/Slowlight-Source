package dev.slowlight.autotest.mixin;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The test window stays hidden and unfocused, so the run never shows up in front of whoever is at the PC.
 * 26.3 creates its SDL window hidden (NeoForge keeps it so until the early loading screen hands over) and the only
 * thing that shows it is EarlyWindowHandoff.completeWindowHandoff, called once from the Minecraft constructor. With
 * the early loading screen off (earlyWindowControl=false) that call does nothing but SDL_ShowWindow, so the test
 * skips it.
 */
@Mixin(Minecraft.class)
public class WindowHiddenMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/loading/earlydisplay/EarlyWindowHandoff;completeWindowHandoff(Lcom/mojang/blaze3d/platform/Window;)V"))
    private void slowlightAutotest$stayHidden(Window window) {
    }
}
