package com.kaiomax.kzgraphics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;

/**
 * Perfis que usam só opções reais do Minecraft. Antes de aplicar pela primeira vez,
 * guarda os valores originais para o botão "Restaurar padrão" voltar a eles.
 */
public final class KzPresets {
    private KzPresets() {
    }

    public static void apply(String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        GameOptions o = mc.options;
        KzConfig cfg = KzConfig.get();
        if (!cfg.hasOriginals()) {
            cfg.putOriginal("view", Integer.toString(o.getViewDistance().getValue()));
            cfg.putOriginal("sim", Integer.toString(o.getSimulationDistance().getValue()));
            cfg.putOriginal("particles", o.getParticles().getValue().name());
            cfg.putOriginal("graphics", o.getGraphicsMode().getValue().name());
            cfg.putOriginal("entity", Double.toString(o.getEntityDistanceScaling().getValue()));
            cfg.saveNow();
        }
        switch (name) {
            case "performance" -> set(o, 6, 5, ParticlesMode.MINIMAL, GraphicsMode.FAST, 0.5);
            case "quality" -> set(o, 12, 10, ParticlesMode.ALL, GraphicsMode.FANCY, 1.0);
            default -> set(o, 8, 6, ParticlesMode.DECREASED, GraphicsMode.FANCY, 0.75);
        }
        o.write();
        cfg.setPreset(name);
    }

    public static void restore() {
        MinecraftClient mc = MinecraftClient.getInstance();
        GameOptions o = mc.options;
        KzConfig cfg = KzConfig.get();
        if (cfg.hasOriginals()) {
            o.getViewDistance().setValue(parseInt(cfg.original("view", "12"), 12));
            o.getSimulationDistance().setValue(parseInt(cfg.original("sim", "12"), 12));
            o.getParticles().setValue(parseEnum(ParticlesMode.class, cfg.original("particles", ""), ParticlesMode.ALL));
            o.getGraphicsMode().setValue(parseEnum(GraphicsMode.class, cfg.original("graphics", ""), GraphicsMode.FANCY));
            o.getEntityDistanceScaling().setValue(parseDouble(cfg.original("entity", "1.0"), 1.0));
            o.write();
        }
        cfg.clearOriginals();
        cfg.setPreset("");
    }

    private static void set(GameOptions o, int view, int sim, ParticlesMode p, GraphicsMode g, double entity) {
        o.getViewDistance().setValue(view);
        o.getSimulationDistance().setValue(sim);
        o.getParticles().setValue(p);
        o.getGraphicsMode().setValue(g);
        o.getEntityDistanceScaling().setValue(entity);
    }

    /** Valor inválido no arquivo cai no padrão, em vez de derrubar o menu. */
    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(String s, double fallback) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String s, E fallback) {
        try {
            return Enum.valueOf(type, s);
        } catch (IllegalArgumentException | NullPointerException e) {
            return fallback;
        }
    }
}
