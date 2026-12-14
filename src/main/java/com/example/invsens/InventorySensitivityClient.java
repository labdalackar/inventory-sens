package com.example.invsens;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.lwjgl.glfw.GLFWCursorPosCallbackI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * While the inventory is open, the cursor is the real OS cursor, so the normal
 * "Mouse Sensitivity" slider has no effect there. This mod scales the cursor's
 * movement by wrapping GLFW's cursor callback: each movement delta is multiplied
 * by the configured factor and the OS cursor is warped to the scaled position.
 *
 * No mixins, so it does not depend on obfuscated method names.
 */
public class InventorySensitivityClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("inventory-sensitivity");

    private GLFWCursorPosCallbackI previous;
    private boolean wasActive = false;
    private boolean havePrev = false;
    private double prevX, prevY;      // last logical cursor position
    private double expectX, expectY;  // position we last warped to
    private boolean expecting = false;

    @Override
    public void onInitializeClient() {
        Config.load();

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> install(client.getWindow().getHandle()));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("invsens")
                .executes(ctx -> {
                    ctx.getSource().sendFeedback(Text.literal(
                        "Inventory sensitivity: x" + Config.get().multiplier
                            + " (all containers: " + Config.get().allContainers + ")"));
                    return 1;
                })
                .then(ClientCommandManager.literal("containers")
                    .then(ClientCommandManager.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> {
                            Config.get().allContainers = BoolArgumentType.getBool(ctx, "enabled");
                            Config.save();
                            ctx.getSource().sendFeedback(Text.literal(
                                "Apply to all containers: " + Config.get().allContainers));
                            return 1;
                        })))
                .then(ClientCommandManager.argument("multiplier", DoubleArgumentType.doubleArg(0.05, 5.0))
                    .executes(ctx -> {
                        Config.get().multiplier = Config.clamp(DoubleArgumentType.getDouble(ctx, "multiplier"));
                        Config.save();
                        ctx.getSource().sendFeedback(Text.literal(
                            "Inventory sensitivity set to x" + Config.get().multiplier));
                        return 1;
                    }))));
    }

    private void install(long window) {
        // Passing null returns the callback Minecraft (and Lunar) installed; we chain to it.
        previous = GLFW.glfwSetCursorPosCallback(window, null);
        GLFW.glfwSetCursorPosCallback(window, GLFWCursorPosCallback.create(this::onCursorPos));
        LOGGER.info("Inventory Sensitivity hooked cursor callback");
    }

    private boolean shouldScale() {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s == null) return false;
        if (s instanceof InventoryScreen || s instanceof CreativeInventoryScreen) return true;
        return Config.get().allContainers && s instanceof HandledScreen<?>;
    }

    private void forward(long window, double x, double y) {
        if (previous != null) previous.invoke(window, x, y);
    }

    private void onCursorPos(long window, double x, double y) {
        double mult = Config.get().multiplier;
        boolean active = shouldScale() && mult != 1.0;

        if (!active) {
            wasActive = false;
            havePrev = false;
            expecting = false;
            forward(window, x, y);
            return;
        }

        // Just opened: let the first event (Minecraft recentering the cursor) through untouched.
        if (!wasActive || !havePrev) {
            wasActive = true;
            havePrev = true;
            expecting = false;
            prevX = x;
            prevY = y;
            forward(window, x, y);
            return;
        }

        // Echo of our own GLFW.glfwSetCursorPos warp: already forwarded, ignore.
        if (expecting && Math.abs(x - expectX) < 0.5 && Math.abs(y - expectY) < 0.5) {
            expecting = false;
            return;
        }
        expecting = false;

        double nx = prevX + (x - prevX) * mult;
        double ny = prevY + (y - prevY) * mult;

        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetWindowSize(window, w, h);
        nx = Math.max(0, Math.min(w[0] - 1, nx));
        ny = Math.max(0, Math.min(h[0] - 1, ny));

        prevX = nx;
        prevY = ny;
        expectX = nx;
        expectY = ny;
        expecting = true;

        GLFW.glfwSetCursorPos(window, nx, ny);
        forward(window, nx, ny);
    }
}
