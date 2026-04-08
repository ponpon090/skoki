package com.skoki;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/**
 * Entry point for the desktop version of the game.
 */
public class DesktopLauncher {

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Ski Jumping 3D");
        config.setWindowedMode(1280, 720);
        config.setForegroundFPS(60);
        config.setResizable(true);
        config.useVsync(true);
        new Lwjgl3Application(new SkiJumpingGame(), config);
    }
}
