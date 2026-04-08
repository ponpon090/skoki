package com.skoki.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.skoki.SkiJumpingGame;
import com.skoki.model.SkiJump;

import java.util.Arrays;
import java.util.List;

/**
 * Main menu screen.
 *
 * <p>Displays the game title, a list of available ski jumps with their
 * specifications, and keyboard hints.  The player uses the arrow keys to
 * select a jump and ENTER to start.</p>
 */
public class MainMenuScreen extends ScreenAdapter {

    private static final Color BG_TOP    = new Color(0.1f, 0.15f, 0.35f, 1f);
    private static final Color HIGHLIGHT = new Color(0.3f, 0.7f, 1.0f, 1f);
    private static final Color NORMAL    = new Color(0.85f, 0.9f, 1.0f, 1f);
    private static final Color SUBTITLE  = new Color(0.6f, 0.8f, 1.0f, 1f);

    private final SkiJumpingGame game;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final BitmapFont titleFont;
    private final GlyphLayout layout = new GlyphLayout();

    private final List<SkiJump> jumps = Arrays.asList(
            SkiJump.normalHill60(),
            SkiJump.normalHill90(),
            SkiJump.largeHill120(),
            SkiJump.largeHill130(),
            SkiJump.flyingHill185()
    );

    private int selectedIndex = 0;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public MainMenuScreen(SkiJumpingGame game) {
        this.game = game;
        this.batch = game.batch;
        this.font  = game.font;

        titleFont = new BitmapFont();
        titleFont.getData().setScale(3.0f);
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void show() {
        Gdx.input.setInputProcessor(null); // handled via polling
    }

    @Override
    public void render(float delta) {
        handleInput();

        Gdx.gl.glClearColor(BG_TOP.r, BG_TOP.g, BG_TOP.b, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();

        batch.begin();
        drawTitle(w, h);
        drawJumpList(w, h);
        drawHints(w, h);
        batch.end();
    }

    // -------------------------------------------------------------------------
    // Input handling (polling)
    // -------------------------------------------------------------------------

    private void handleInput() {
        if (Gdx.input.isKeyJustPressed(Keys.UP)) {
            selectedIndex = (selectedIndex - 1 + jumps.size()) % jumps.size();
        }
        if (Gdx.input.isKeyJustPressed(Keys.DOWN)) {
            selectedIndex = (selectedIndex + 1) % jumps.size();
        }
        if (Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.SPACE)) {
            startGame();
        }
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            Gdx.app.exit();
        }
    }

    private void startGame() {
        SkiJump chosen = jumps.get(selectedIndex);
        game.setScreen(new GameScreen(game, chosen));
    }

    // -------------------------------------------------------------------------
    // Drawing helpers
    // -------------------------------------------------------------------------

    private void drawTitle(float w, float h) {
        titleFont.setColor(Color.WHITE);
        String title = "SKI JUMPING 3D";
        layout.setText(titleFont, title);
        titleFont.draw(batch, title, (w - layout.width) / 2f, h - 40);

        font.setColor(SUBTITLE);
        String sub = "DSJ4 Style Simulator";
        layout.setText(font, sub);
        font.draw(batch, sub, (w - layout.width) / 2f, h - 85);
    }

    private void drawJumpList(float w, float h) {
        font.setColor(SUBTITLE);
        String header = "Select Ski Jump  [UP / DOWN]";
        layout.setText(font, header);
        font.draw(batch, header, (w - layout.width) / 2f, h - 140);

        float startY = h - 175;
        float lineH  = 50f;

        for (int i = 0; i < jumps.size(); i++) {
            SkiJump jump = jumps.get(i);
            boolean selected = (i == selectedIndex);

            Color col = selected ? HIGHLIGHT : NORMAL;
            font.setColor(col);
            float scale = selected ? 1.6f : 1.3f;
            font.getData().setScale(scale);

            String prefix = selected ? "> " : "  ";
            String line = String.format("%s%-30s  K%d  HS%d  %s",
                    prefix,
                    jump.getName(),
                    (int) jump.getKPoint(),
                    (int) jump.getHillSizeHs(),
                    jump.getLocation());

            layout.setText(font, line);
            font.draw(batch, line, (w - layout.width) / 2f, startY - i * lineH);
        }

        // Reset font scale
        font.getData().setScale(1.4f);
    }

    private void drawHints(float w, float h) {
        font.setColor(new Color(0.5f, 0.6f, 0.7f, 1f));
        font.getData().setScale(1.1f);
        String hint = "ENTER / SPACE – Start    ESC – Quit";
        layout.setText(font, hint);
        font.draw(batch, hint, (w - layout.width) / 2f, 30f);
        font.getData().setScale(1.4f);
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void dispose() {
        titleFont.dispose();
    }
}
