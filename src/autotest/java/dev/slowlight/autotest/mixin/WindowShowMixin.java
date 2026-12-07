package dev.slowlight.autotest.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 26.2 shows the window itself once the client hooks are set up (GLFW.glfwShowWindow in the Minecraft constructor),
 * whatever hints it was created with; the test skips that call so the window stays hidden.
 */
@Mixin(Minecraft.class)
public class WindowShowMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwShowWindow(J)V", remap = false))
    private void slowlightAutotest$stayHidden(long window) {
    }
}
