package com.skoki.input;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;

/**
 * Processes keyboard and mouse input during a jump attempt.
 *
 * <p>The jump is triggered by pressing SPACE (or Up Arrow).  The exact timing
 * determines the {@code jumpQuality} value passed to the physics engine.</p>
 */
public class GameInputProcessor extends InputAdapter {

    /** Whether the player pressed the jump key this frame. */
    private boolean jumpPressed;

    /** Whether the player is holding the body-lean key. */
    private boolean leanForwardHeld;
    private boolean leanBackHeld;

    /** Flag cleared after being consumed by the game loop. */
    private boolean jumpConsumed;

    @Override
    public boolean keyDown(int keycode) {
        // Jump is triggered only by SPACE to avoid conflict with lean controls
        if (keycode == Keys.SPACE) {
            jumpPressed = true;
            jumpConsumed = false;
            return true;
        }
        // Lean controls use W/UP and S/DOWN exclusively
        if (keycode == Keys.W || keycode == Keys.UP) {
            leanForwardHeld = true;
            return true;
        }
        if (keycode == Keys.S || keycode == Keys.DOWN) {
            leanBackHeld = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyUp(int keycode) {
        if (keycode == Keys.W || keycode == Keys.UP) {
            leanForwardHeld = false;
            return true;
        }
        if (keycode == Keys.S || keycode == Keys.DOWN) {
            leanBackHeld = false;
            return true;
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // Accessors for game logic
    // -------------------------------------------------------------------------

    /**
     * Returns {@code true} if the jump key was pressed and not yet consumed.
     * Calling this method marks the event as consumed.
     */
    public boolean consumeJumpPressed() {
        if (jumpPressed && !jumpConsumed) {
            jumpConsumed = true;
            jumpPressed = false;
            return true;
        }
        return false;
    }

    public boolean isLeanForwardHeld() { return leanForwardHeld; }
    public boolean isLeanBackHeld()    { return leanBackHeld; }

    /** Reset all input state (call between jumps). */
    public void reset() {
        jumpPressed = false;
        jumpConsumed = false;
        leanForwardHeld = false;
        leanBackHeld = false;
    }
}
