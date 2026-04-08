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
import com.skoki.input.GameInputProcessor;
import com.skoki.model.GamePhase;
import com.skoki.model.SkiJump;
import com.skoki.model.SkiJumper;
import com.skoki.physics.PhysicsEngine;
import com.skoki.physics.WindSimulator;
import com.skoki.rendering.GameRenderer;
import com.skoki.scoring.ScoringSystem;

/**
 * Main gameplay screen.
 *
 * <p>Manages the full jump lifecycle: inrun → flight → landing → result.
 * Physics is stepped in fixed increments for determinism.</p>
 *
 * <h3>Controls:</h3>
 * <ul>
 *   <li>SPACE – Start inrun; press again at the takeoff to jump</li>
 *   <li>W / UP Arrow – Lean forward during flight (increases lift)</li>
 *   <li>S / DOWN Arrow – Lean back during flight</li>
 *   <li>ESC – Return to main menu</li>
 * </ul>
 */
public class GameScreen extends ScreenAdapter {

    // Fixed physics step (seconds)
    private static final double PHYSICS_DT = 1.0 / 120.0;

    // Inrun position (0 = start, 1 = takeoff)
    private double inrunProgress = 0.0;

    // Accumulated time for fixed-step physics
    private double physicsAccum = 0.0;

    // Takeoff opportunity window (seconds the jumper is at/past the table)
    private double takeoffWindow = 0.0;
    private static final double TAKEOFF_WINDOW_MAX = 0.18; // 180 ms

    private final SkiJumpingGame game;
    private final SkiJump hill;
    private final SkiJumper jumper;
    private final PhysicsEngine physics;
    private final WindSimulator wind;
    private final ScoringSystem scoring;
    private final GameRenderer renderer;
    private final GameInputProcessor input;
    private final SpriteBatch hudBatch;
    private final BitmapFont hudFont;
    private final GlyphLayout layout = new GlyphLayout();

    private ScoringSystem.JumpScore lastScore;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public GameScreen(SkiJumpingGame game, SkiJump hill) {
        this.game    = game;
        this.hill    = hill;
        this.jumper  = new SkiJumper();
        this.wind    = new WindSimulator();
        this.physics = new PhysicsEngine(wind);
        this.scoring = new ScoringSystem();
        this.renderer = new GameRenderer();
        this.input    = new GameInputProcessor();

        hudBatch = new SpriteBatch();
        hudFont  = new BitmapFont();
        hudFont.getData().setScale(1.3f);

        renderer.loadHill(hill);
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
        resetJump();
    }

    @Override
    public void render(float delta) {
        handleInput(delta);
        stepPhysics(delta);

        // 3-D scene
        renderer.render(jumper);

        // HUD overlay
        renderHud();

        // If jump is finished, transition to result screen
        if (jumper.getPhase() == GamePhase.FINISHED && lastScore != null) {
            game.setScreen(new ResultScreen(game, hill, lastScore));
        }
    }

    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
    }

    @Override
    public void dispose() {
        renderer.dispose();
        hudBatch.dispose();
        hudFont.dispose();
        input.reset();
    }

    // -------------------------------------------------------------------------
    // Input handling
    // -------------------------------------------------------------------------

    private void handleInput(float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            game.setScreen(new MainMenuScreen(game));
            return;
        }

        switch (jumper.getPhase()) {
            case GATE:
                // SPACE starts the inrun
                if (input.consumeJumpPressed()) {
                    wind.randomiseBaseWind();
                    jumper.setPhase(GamePhase.INRUN);
                }
                break;

            case INRUN:
                // SPACE during the takeoff window triggers the jump
                if (takeoffWindow > 0 && input.consumeJumpPressed()) {
                    double quality = 1.0 - Math.abs(takeoffWindow - TAKEOFF_WINDOW_MAX / 2.0)
                            / (TAKEOFF_WINDOW_MAX / 2.0);
                    physics.performTakeoff(jumper, hill, quality);
                }
                break;

            case FLIGHT:
                // Adjust body angle for aerodynamics
                if (input.isLeanForwardHeld()) {
                    jumper.setBodyAngle(Math.max(-15, jumper.getBodyAngle() - 30 * delta));
                } else if (input.isLeanBackHeld()) {
                    jumper.setBodyAngle(Math.min(15, jumper.getBodyAngle() + 30 * delta));
                }
                break;

            default:
                break;
        }
    }

    // -------------------------------------------------------------------------
    // Physics stepping
    // -------------------------------------------------------------------------

    private void stepPhysics(double delta) {
        physicsAccum += delta;
        while (physicsAccum >= PHYSICS_DT) {
            physicsAccum -= PHYSICS_DT;
            wind.update(PHYSICS_DT);
            physics.update(jumper, hill, PHYSICS_DT);

            // Track inrun progress and open takeoff window
            if (jumper.getPhase() == GamePhase.INRUN) {
                double maxSpeed = estimateMaxInrunSpeed();
                inrunProgress = jumper.getInrunSpeed() / maxSpeed;

                // Takeoff point approached when inrun progress nears 1
                if (inrunProgress >= 0.92) {
                    takeoffWindow += PHYSICS_DT;
                    if (takeoffWindow >= TAKEOFF_WINDOW_MAX) {
                        // Missed window – auto-jump with low quality
                        physics.performTakeoff(jumper, hill, 0.2);
                        takeoffWindow = 0;
                    }
                }
            }

            // Compute score when landing phase finishes
            if (jumper.getPhase() == GamePhase.LANDING && lastScore == null) {
                double windComp = wind.getWindCompensation(hill.getHillSizeHs());
                lastScore = scoring.calculateTotal(
                        jumper.getLandingDistance(),
                        jumper.getJumpQuality(),
                        jumper.isTelemarkLanding(),
                        hill, windComp);
            }
        }
    }

    private double estimateMaxInrunSpeed() {
        // Estimated max inrun speed: v = sqrt(2 * g * sin(theta) * L)
        double theta = Math.toRadians(hill.getInrunAngle());
        return Math.sqrt(2.0 * 9.81 * Math.sin(theta) * hill.getInrunLength());
    }

    // -------------------------------------------------------------------------
    // HUD rendering
    // -------------------------------------------------------------------------

    private void renderHud() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();

        hudBatch.begin();

        // Top-left: hill name
        hudFont.setColor(Color.WHITE);
        hudFont.draw(hudBatch, hill.getName(), 20, h - 20);

        // Speed indicator
        String speedText = String.format("Speed: %.1f km/h",
                jumper.getInrunSpeed() * 3.6);
        if (jumper.getPhase() == GamePhase.FLIGHT) {
            speedText = String.format("Speed: %.1f km/h  Angle: %.1f°",
                    jumper.getSpeed() * 3.6, jumper.getFlightAngle());
        }
        hudFont.draw(hudBatch, speedText, 20, h - 50);

        // Wind
        hudFont.setColor(new Color(0.7f, 0.9f, 1f, 1f));
        hudFont.draw(hudBatch, "Wind: " + wind.getWindDescription(), 20, h - 80);

        // Phase instruction
        hudFont.setColor(Color.YELLOW);
        String instruction = getPhaseInstruction();
        layout.setText(hudFont, instruction);
        hudFont.draw(hudBatch, instruction, (w - layout.width) / 2f, 60f);

        // Distance (during/after flight)
        if (jumper.getPhase() == GamePhase.FLIGHT || jumper.getPhase() == GamePhase.LANDING) {
            hudFont.setColor(Color.WHITE);
            String dist = String.format("Distance: %.1f m", jumper.getX());
            layout.setText(hudFont, dist);
            hudFont.draw(hudBatch, dist, (w - layout.width) / 2f, h - 20);
        }

        hudBatch.end();
    }

    private String getPhaseInstruction() {
        switch (jumper.getPhase()) {
            case GATE:    return "Press SPACE to start";
            case INRUN:
                if (takeoffWindow > 0 && takeoffWindow < TAKEOFF_WINDOW_MAX) {
                    return "JUMP NOW!  [SPACE]";
                }
                return "Get ready to jump!  [SPACE]";
            case FLIGHT:  return "W = lean forward   S = lean back";
            case LANDING: return "Landing...";
            case FINISHED: return "Press SPACE to continue";
            default:      return "";
        }
    }

    // -------------------------------------------------------------------------
    // Reset
    // -------------------------------------------------------------------------

    private void resetJump() {
        jumper.reset();
        inrunProgress = 0;
        physicsAccum  = 0;
        takeoffWindow = 0;
        lastScore     = null;
        input.reset();
    }
}
