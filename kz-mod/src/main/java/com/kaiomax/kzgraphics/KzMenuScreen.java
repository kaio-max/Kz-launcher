package com.kaiomax.kzgraphics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.text.Text;

/** Tela KZ dentro do jogo: perfis com opções reais do Minecraft, FPS, memória e restauração. */
public class KzMenuScreen extends Screen {
    private final Screen parent;

    public KzMenuScreen(Screen parent) {
        super(Text.literal("KZ Graphics"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        KzConfig cfg = KzConfig.get();
        int row = height / 2 - 40;
        int cx = width / 2;

        addDrawableChild(ButtonWidget.builder(Text.literal("Desempenho"), b -> apply("performance"))
                .dimensions(cx - 152, row, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Equilibrado"), b -> apply("balanced"))
                .dimensions(cx - 50, row, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Qualidade"), b -> apply("quality"))
                .dimensions(cx + 52, row, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Restaurar padrão"), b -> {
                    KzPresets.restore();
                    b.setMessage(Text.literal("Restaurar padrão"));
                })
                .dimensions(cx - 100, row + 26, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(menuLabel(cfg.menuEnabled()), b -> {
                    cfg.setMenuEnabled(!cfg.menuEnabled());
                    b.setMessage(menuLabel(cfg.menuEnabled()));
                })
                .dimensions(cx - 100, row + 52, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Voltar"), b -> close())
                .dimensions(cx - 100, row + 78, 200, 20).build());
    }

    private void apply(String name) {
        KzPresets.apply(name);
        clearAndInit();
    }

    private static Text menuLabel(boolean on) {
        return Text.literal(on ? "Botão no ESC: ligado" : "Botão no ESC: desligado");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        GameOptions o = mc.options;
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
        long maxMb = rt.maxMemory() / (1024L * 1024L);
        KzConfig cfg = KzConfig.get();
        String preset = cfg.preset().isEmpty() ? "nenhum (valores do jogo)" : cfg.preset();

        int cx = width / 2;
        int y = height / 2 - 120;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, y, 0xFFFFFF);
        y += 18;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("FPS atual: " + mc.getCurrentFps()
                + "   (últimos 3 s: mín " + KzFpsStats.min() + ", média " + KzFpsStats.avg() + ")"), cx, y, 0xFFFFFF);
        y += 14;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Memória Java: " + usedMb + " / " + maxMb + " MB"), cx, y, 0xFFFFFF);
        y += 14;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Distância de renderização: " + o.getViewDistance().getValue()
                + "   Simulação: " + o.getSimulationDistance().getValue()), cx, y, 0xFFFFFF);
        y += 14;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Partículas: " + o.getParticles().getValue()
                + "   Gráficos: " + o.getGraphicsMode().getValue()
                + "   Entidades: " + String.format("%.2f", o.getEntityDistanceScaling().getValue())), cx, y, 0xFFFFFF);
        y += 14;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Perfil ativo: " + preset), cx, y, 0xFFFFFF);
        y += 14;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Escala de resolução interna: não disponível nas opções do jogo."), cx, y, 0xAAAAAA);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
