package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.render.RenderTickCounter;
import org.lwjgl.glfw.GLFW;

public class ExampleModClient implements ClientModInitializer {

    private final long[] leftClicks = new long[50];
    private final long[] rightClicks = new long[50];
    private int leftIndex = 0;
    private int rightIndex = 0;

    private boolean wasLeftDown = false;
    private boolean wasRightDown = false;
    private boolean boostApplied = false;

    private int lastFps = -1;
    private int lastLmb = -1;
    private int lastRmb = -1;
    private String cachedFpsText = "§fFPS: §a0";
    private String cachedCpsText = "§fCPS: §a0 §7| §a0";

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // One-time ultra-smooth FPS boost settings
            if (!boostApplied && client.options != null) {
                applyLowEndBoost(client);
                boostApplied = true;
            }

            // Always-on Auto Sprint for PvP
            if (client.player != null && client.player.input != null) {
                if (client.player.input.movementForward > 0 && !client.player.isSneaking() && !client.player.isUsingItem()) {
                    client.player.setSprinting(true);
                }
            }

            // Lightweight CPS tracker
            if (client.getWindow() == null) return;
            long windowHandle = client.getWindow().getHandle();

            boolean isLeftDown = GLFW.glfwGetMouseButton(windowHandle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean isRightDown = GLFW.glfwGetMouseButton(windowHandle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            long now = System.currentTimeMillis();

            if (isLeftDown && !wasLeftDown) {
                leftClicks[leftIndex] = now;
                leftIndex = (leftIndex + 1) % leftClicks.length;
            }
            if (isRightDown && !wasRightDown) {
                rightClicks[rightIndex] = now;
                rightIndex = (rightIndex + 1) % rightClicks.length;
            }

            wasLeftDown = isLeftDown;
            wasRightDown = isRightDown;
        });

        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void applyLowEndBoost(MinecraftClient client) {
        client.options.getGraphicsMode().setValue(GraphicsMode.FAST);
        client.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        client.options.getParticles().setValue(ParticlesMode.MINIMAL);
        client.options.getAo().setValue(false);
        client.options.getEntityShadows().setValue(false);
        client.options.getBobView().setValue(false);
        client.options.getMipmapLevels().setValue(0);
        client.options.getBiomeBlendRadius().setValue(0);
        client.options.getSimulationDistance().setValue(5);
        client.options.getViewDistance().setValue(6);
        client.options.getEnableVsync().setValue(false);
        client.options.write();
    }

    private void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer renderer = client.textRenderer;
        long now = System.currentTimeMillis();

        int fps = client.getCurrentFps();
        int lmb = countCps(leftClicks, now);
        int rmb = countCps(rightClicks, now);

        if (fps != lastFps) {
            lastFps = fps;
            cachedFpsText = "§fFPS: §a" + fps;
        }
        if (lmb != lastLmb || rmb != lastRmb) {
            lastLmb = lmb;
            lastRmb = rmb;
            cachedCpsText = "§fCPS: §a" + lmb + " §7| §a" + rmb;
        }

        drawFastBox(context, renderer, "§a§lMY§f§lCLIENT", 5, 5);
        drawFastBox(context, renderer, cachedFpsText, 5, 21);
        drawFastBox(context, renderer, cachedCpsText, 5, 37);
    }

    private void drawFastBox(DrawContext context, TextRenderer renderer, String text, int x, int y) {
        int width = renderer.getWidth(text);
        context.fill(x, y, x + width + 6, y + 12, 0x80000000);
        context.drawText(renderer, text, x + 3, y + 2, 0xFFFFFF, false);
    }

    private int countCps(long[] clicks, long now) {
        int count = 0;
        for (long time : clicks) {
            if (time > 0 && (now - time) <= 1000L) {
                count++;
            }
        }
        return count;
    }
}
