package com.kaiomax.kzgraphics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Tela KZ dentro do jogo. Só mostra dados reais e a opção de ligar ou desligar o próprio menu. */
public class KzMenuScreen extends Screen {
    private final Screen parent;

    public KzMenuScreen(Screen parent) {
        super(Text.literal("KZ Graphics"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        KzConfig cfg = KzConfig.get();
        addDrawableChild(ButtonWidget.builder(menuLabel(cfg.menuEnabled()), b -> {
                    cfg.setMenuEnabled(!cfg.menuEnabled());
                    b.setMessage(menuLabel(cfg.menuEnabled()));
                })
                .dimensions(width / 2 - 100, height - 56, 200, 20)
                .build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Voltar"), b -> close())
                .dimensions(width / 2 - 100, height - 30, 200, 20)
                .build());
    }

    private static Text menuLabel(boolean on) {
        return Text.literal(on ? "Menu KZ: ligado" : "Menu KZ: desligado");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
        long maxMb = rt.maxMemory() / (1024L * 1024L);

        int cx = width / 2;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, 16, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("FPS: " + mc.getCurrentFps()), cx, 40, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Memória Java: " + usedMb + " / " + maxMb + " MB"), cx, 54, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Perfil do launcher: " + KzConfig.get().profile()), cx, 68, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Controle de resolução ainda não está ligado nesta versão."), cx, 88, 0xAAAAAA);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
