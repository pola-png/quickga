package com.quicktype.android;

/**
 * Lightweight particle used for word-completion bursts on Canvas.
 */
public class Particle {

    private float x;
    private float y;
    private final float vx;
    private final float vy;
    private float life;
    private final float maxLife;
    private final int color;
    private final float radius;

    public Particle(float x, float y, float vx, float vy, float maxLife, int color, float radius) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = maxLife;
        this.maxLife = maxLife;
        this.color = color;
        this.radius = radius;
    }

    public void update(float dt) {
        x += vx * dt;
        y += vy * dt;
        life -= dt;
    }

    public boolean isAlive() {
        return life > 0f;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getRadius() {
        return radius;
    }

    public int getAlphaInt() {
        float ratio = Math.max(0f, Math.min(1f, life / maxLife));
        return Math.round(ratio * 255f);
    }

    public int getColor() {
        return color;
    }
}
