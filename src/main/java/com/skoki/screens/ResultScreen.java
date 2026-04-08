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
import com.skoki.scoring.ScoringSystem.JumpScore;

/**
 * Result screen displayed after a jump attempt.
 *
 * <p>Shows:
 * <ul>
 *   <li>Landing distance and distance points</li>
 *   <li>Style points from the five judges</li>
 *   <li>Wind compensation</li>
 *   <li>Total score</li>
 * </ul>
 * </p>
 *
 * <p>Controls: SPACE/ENTER – Retry same hill, ESC – Return to main menu.</p>
 */
public class ResultScreen extends ScreenAdapter {

    private static final Color BG      = new Color(0.05f, 0.1f, 0.2f, 1f);
    private static final Color GOLD    = new Color(1.0f, 0.85f, 0.0f, 1f);
    private static final Color WHITE   = Color.WHITE;
    private static final Color CYAN    = new Color(0.4f, 0.9f, 1.0f, 1f);

    private final SkiJumpingGame game;
    private final SkiJump hill;
    private final JumpScore score;

    private final SpriteBatch batch;
    private final BitmapFont font;
    private final BitmapFont titleFont;
    private final BitmapFont bigFont;
    private final GlyphLayout layout = new GlyphLayout();

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public ResultScreen(SkiJumpingGame game, SkiJump hill, JumpScore score) {
        this.game  = game;
        this.hill  = hill;
        this.score = score;

        batch = game.batch;
        font  = game.font;

        titleFont = new BitmapFont();
        titleFont.getData().setScale(2.5f);

        bigFont = new BitmapFont();
        bigFont.getData().setScale(4.0f);
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void show() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        handleInput();

        Gdx.gl.glClearColor(BG.r, BG.g, BG.b, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();

        batch.begin();
        drawResults(w, h);
        batch.end();
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------

    private void handleInput() {
        if (Gdx.input.isKeyJustPressed(Keys.SPACE) || Gdx.input.isKeyJustPressed(Keys.ENTER)) {
            game.setScreen(new GameScreen(game, hill));
        }
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            game.setScreen(new MainMenuScreen(game));
        }
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------

    private void drawResults(float w, float h) {
        // Title
        titleFont.setColor(WHITE);
        drawCentered(titleFont, "JUMP RESULT", w, h - 40);

        // Hill name
        font.setColor(CYAN);
        drawCentered(font, hill.getName() + " – " + hill.getLocation(), w, h - 90);

        // Distance (big)
        bigFont.setColor(GOLD);
        String distStr = String.format("%.1f m", score.getDistance());
        drawCentered(bigFont, distStr, w, h - 155);

        // Breakdown
        float rowY = h - 240;
        float rowH = 45f;

        drawRow(w, rowY,          "Distance Points:", String.format("%.1f pts", score.getDistancePoints()));
        drawRow(w, rowY - rowH,   "Style Points:",    String.format("%.1f pts", score.getStylePoints()));
        drawRow(w, rowY - rowH*2, "Wind Comp.:",      String.format("%+.1f m",  score.getWindCompensation()));

        // Separator line (drawn via font characters)
        font.setColor(new Color(0.3f, 0.4f, 0.5f, 1f));
        font.getData().setScale(1.0f);
        drawCentered(font, "─────────────────────────────────────────", w, rowY - rowH*2 - 20);
        font.getData().setScale(1.4f);

        // Total
        titleFont.setColor(GOLD);
        drawRow(w, rowY - rowH*3 - 15, "TOTAL:", String.format("%.1f pts", score.getTotal()));

        // K-point indicator
        font.setColor(new Color(0.5f, 0.7f, 1f, 1f));
        String kInfo;
        double diff = score.getDistance() - hill.getKPoint();
        if (diff > 0) {
            kInfo = String.format("K-Point +%.1f m  (K%d)", diff, (int) hill.getKPoint());
        } else {
            kInfo = String.format("K-Point %.1f m  (K%d)", diff, (int) hill.getKPoint());
        }
        drawCentered(font, kInfo, w, rowY - rowH*4 - 10);

        // Hints
        font.setColor(new Color(0.4f, 0.5f, 0.6f, 1f));
        font.getData().setScale(1.1f);
        drawCentered(font, "SPACE / ENTER – Retry    ESC – Menu", w, 30f);
        font.getData().setScale(1.4f);
    }

    private void drawRow(float w, float y, String label, String value) {
        float col1 = w * 0.3f;
        float col2 = w * 0.62f;
        font.setColor(new Color(0.8f, 0.85f, 0.9f, 1f));
        font.draw(batch, label, col1, y);
        font.setColor(WHITE);
        font.draw(batch, value, col2, y);
    }

    private void drawCentered(BitmapFont f, String text, float w, float y) {
        layout.setText(f, text);
        f.draw(batch, text, (w - layout.width) / 2f, y);
    }

    // -------------------------------------------------------------------------
    // Dispose
    // -------------------------------------------------------------------------

    @Override
    public void dispose() {
        titleFont.dispose();
        bigFont.dispose();
    }
}
