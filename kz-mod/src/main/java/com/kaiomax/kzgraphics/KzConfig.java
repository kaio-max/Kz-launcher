package com.kaiomax.kzgraphics;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Configuração em config/kzgraphics.properties. Falha de leitura ou escrita usa os padrões e não derruba o jogo. */
public final class KzConfig {
    private static KzConfig instance;

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("kzgraphics.properties");
    private final Properties props = new Properties();

    private KzConfig() {
        load();
    }

    public static synchronized KzConfig get() {
        if (instance == null) {
            instance = new KzConfig();
        }
        return instance;
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException e) {
            // usa os padrões
        }
    }

    public boolean menuEnabled() {
        return Boolean.parseBoolean(props.getProperty("menu", "true"));
    }

    public void setMenuEnabled(boolean enabled) {
        props.setProperty("menu", Boolean.toString(enabled));
        save();
    }

    /** Perfil que o jogo aplicou por último (performance, balanced, quality) ou vazio. */
    public String preset() {
        return props.getProperty("preset", "");
    }

    public void setPreset(String preset) {
        props.setProperty("preset", preset);
        save();
    }

    /** Perfil escrito pelo launcher (chave "profile"), só para exibir. */
    public String launcherProfile() {
        return props.getProperty("profile", "");
    }

    public boolean hasOriginals() {
        return props.containsKey("orig.view");
    }

    public void putOriginal(String key, String value) {
        props.setProperty("orig." + key, value);
    }

    public String original(String key, String fallback) {
        return props.getProperty("orig." + key, fallback);
    }

    public void clearOriginals() {
        props.keySet().removeIf(k -> ((String) k).startsWith("orig."));
        save();
    }

    /** Grava tudo de uma vez (usado depois de guardar os valores originais). */
    public void saveNow() {
        save();
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "KZ Graphics Mobile");
            }
        } catch (IOException e) {
            // não consegue salvar: a opção vale só nesta sessão
        }
    }
}
