package com.skoki.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Game configuration loaded from {@code game.properties} on the classpath.
 *
 * <p>Provides typed access to configuration values with built-in defaults.</p>
 */
public class GameConfig {

    private static final String CONFIG_FILE = "game.properties";

    private final Properties props;

    // -------------------------------------------------------------------------
    // Singleton
    // -------------------------------------------------------------------------

    private static GameConfig instance;

    public static GameConfig getInstance() {
        if (instance == null) {
            instance = new GameConfig();
        }
        return instance;
    }

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    private GameConfig() {
        props = new Properties();
        // Load defaults first
        setDefaults();
        // Then load from file (overrides defaults)
        try (InputStream is = GameConfig.class.getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException e) {
            // Config file missing – defaults will be used
        }
    }

    // -------------------------------------------------------------------------
    // Defaults
    // -------------------------------------------------------------------------

    private void setDefaults() {
        props.setProperty("window.width",     "1280");
        props.setProperty("window.height",    "720");
        props.setProperty("window.title",     "Ski Jumping 3D");
        props.setProperty("window.fps",       "60");
        props.setProperty("physics.timestep", "0.016");
        props.setProperty("sound.enabled",    "true");
        props.setProperty("sound.volume",     "0.8");
        props.setProperty("graphics.quality", "HIGH");
        props.setProperty("debug.showFps",    "false");
        props.setProperty("debug.showPhysics","false");
    }

    // -------------------------------------------------------------------------
    // Typed accessors
    // -------------------------------------------------------------------------

    public int getInt(String key) {
        return Integer.parseInt(props.getProperty(key));
    }

    public double getDouble(String key) {
        return Double.parseDouble(props.getProperty(key));
    }

    public boolean getBoolean(String key) {
        return Boolean.parseBoolean(props.getProperty(key));
    }

    public String getString(String key) {
        return props.getProperty(key);
    }

    public int getWindowWidth()  { return getInt("window.width"); }
    public int getWindowHeight() { return getInt("window.height"); }
    public String getWindowTitle() { return getString("window.title"); }
    public int getTargetFps()    { return getInt("window.fps"); }
    public double getPhysicsTimestep() { return getDouble("physics.timestep"); }
    public boolean isSoundEnabled() { return getBoolean("sound.enabled"); }
    public float getSoundVolume()    { return (float) getDouble("sound.volume"); }
    public boolean isDebugFps()      { return getBoolean("debug.showFps"); }
    public boolean isDebugPhysics()  { return getBoolean("debug.showPhysics"); }
}
