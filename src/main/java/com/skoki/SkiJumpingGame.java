package com.skoki;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.skoki.screens.MainMenuScreen;

/**
 * Root application class for the Ski Jumping 3D game.
 *
 * <p>Holds shared resources (font, sprite batch) and manages the screen
 * transition lifecycle.  The game starts on the {@link MainMenuScreen}.</p>
 */
public class SkiJumpingGame extends Game {

    /** Shared sprite batch used by 2-D screens (UI overlays, menus). */
    public SpriteBatch batch;

    /** Default bitmap font used across all screens. */
    public BitmapFont font;

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void create() {
        batch = new SpriteBatch();
        font  = new BitmapFont();
        font.getData().setScale(1.4f);
        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void render() {
        super.render(); // delegates to current screen
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        font.dispose();
    }
}
