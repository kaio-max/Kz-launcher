package com.kaiomax.kzgraphics;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class KzGraphicsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> KzFpsStats.sample(client.getCurrentFps()));

        // Botão "KZ Graphics" na tela de pausa (ESC), só se o menu estiver ligado na configuração.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof GameMenuScreen)) {
                return;
            }
            if (!KzConfig.get().menuEnabled()) {
                return;
            }
            ButtonWidget button = ButtonWidget.builder(
                    Text.literal("KZ Graphics"),
                    b -> client.setScreen(new KzMenuScreen(screen)))
                    .dimensions(scaledWidth - 110, 10, 100, 20)
                    .build();
            Screens.getButtons(screen).add(button);
        });
    }
}
