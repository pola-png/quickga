package com.quicktype.android;

/**
 * Represents an active falling word on the Android playfield.
 */
public class FallingWord {

    public enum PowerType {
        NONE,
        FREEZE,
        DOUBLE_POINTS
    }

    private final String text;
    private float x;
    private float y;
    private final float speedPxPerSec;
    private final PowerType powerType;
    private float errorFlashTimer;

    public FallingWord(String text, float x, float y, float speedPxPerSec, PowerType powerType) {
        this.text = text;
        this.x = x;
        this.y = y;
        this.speedPxPerSec = speedPxPerSec;
        this.powerType = powerType;
    }

    public void update(float dtSeconds, boolean frozen) {
        if (!frozen) {
            y += speedPxPerSec * dtSeconds;
        }
        if (errorFlashTimer > 0f) {
            errorFlashTimer = Math.max(0f, errorFlashTimer - dtSeconds);
        }
    }

    public void triggerErrorFlash() {
        errorFlashTimer = 0.22f;
    }

    public String getText() {
        return text;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public PowerType getPowerType() {
        return powerType;
    }

    public float getErrorFlashTimer() {
        return errorFlashTimer;
    }
}
