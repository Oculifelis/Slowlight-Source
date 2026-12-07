package dev.slowlight.autotest.mixin;

import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.minecraftforge.fml.loading.ImmediateWindowHandler;

/**
 * The test window is created hidden and unfocused, so the run never shows up in front of whoever is at the PC.
 * Forge 47 creates the window inside ImmediateWindowHandler.setupMinecraftWindow (with earlyWindowControl off), so
 * the hints go in just before that call. Mixin 0.8.5 (1.20.1) refuses an @Inject at an INVOKE inside a constructor,
 * so this redirects the call instead: set the hints, then make the same call.
 */
@Mixin(Window.class)
public class WindowHiddenMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/loading/ImmediateWindowHandler;setupMinecraftWindow(Ljava/util/function/IntSupplier;Ljava/util/function/IntSupplier;Ljava/util/function/Supplier;Ljava/util/function/LongSupplier;)J", remap = false))
    private long slowlightAutotest$hidden(IntSupplier width, IntSupplier height, Supplier<String> title, LongSupplier monitor) {
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUS_ON_SHOW, GLFW.GLFW_FALSE);
        return ImmediateWindowHandler.setupMinecraftWindow(width, height, title, monitor);
    }
}
