package com.quicktype.android;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Custom 60 FPS Android Canvas view for QuickType Arcade.
 */
public class GameView extends View {

    private static final String PREFS_NAME = "quicktype_prefs";
    private static final String KEY_HIGH_SCORE = "high_score";

    private enum State {
        MENU,
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    private enum Difficulty {
        EASY("Easy", 36f, 2.35f, 5),
        NORMAL("Normal", 52f, 1.80f, 4),
        HARD("Hard", 70f, 1.35f, 3);

        final String label;
        final float baseSpeedDp;
        final float baseSpawnInterval;
        final int startingLives;

        Difficulty(String label, float baseSpeedDp, float baseSpawnInterval, int startingLives) {
            this.label = label;
            this.baseSpeedDp = baseSpeedDp;
            this.baseSpawnInterval = baseSpawnInterval;
            this.startingLives = startingLives;
        }
    }

    // Colors
    private static final int BG_TOP = Color.parseColor("#0F172A");
    private static final int BG_BOTTOM = Color.parseColor("#1E293B");
    private static final int HUD_BG = Color.argb(230, 15, 23, 42);
    private static final int ACCENT_CYAN = Color.parseColor("#38BDF8");
    private static final int ACCENT_GREEN = Color.parseColor("#4ADE80");
    private static final int ACCENT_GOLD = Color.parseColor("#FACC15");
    private static final int ACCENT_RED = Color.parseColor("#F87171");
    private static final int ACCENT_PURPLE = Color.parseColor("#C084FC");
    private static final int TEXT_PRIMARY = Color.parseColor("#F8FAFC");
    private static final int TEXT_MUTED = Color.parseColor("#94A3B8");
    private static final int CARD_BORDER = Color.parseColor("#64748B");

    private final float density;
    private final float scaledDensity;
    private final Random rng = new Random();
    private final List<FallingWord> words = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF[] difficultyCards = {new RectF(), new RectF(), new RectF()};
    private final RectF primaryButton = new RectF();
    private final RectF secondaryButton = new RectF();
    private final RectF wordBox = new RectF();

    private LinearGradient bgGradient;
    private LinearGradient dangerGradient;

    private State state = State.MENU;
    private Difficulty difficulty = Difficulty.NORMAL;

    private FallingWord lockedWord = null;
    private int typedIndex = 0;

    private int score = 0;
    private int highScore = 0;
    private int lives = 4;
    private int level = 1;
    private int wordsCleared = 0;
    private int combo = 0;
    private int bestCombo = 0;

    private int correctKeystrokes = 0;
    private int totalKeystrokes = 0;
    private float playTimeSeconds = 0f;
    private float spawnTimer = 0f;
    private float freezeTimer = 0f;
    private float doublePointsTimer = 0f;

    private int viewW = 0;
    private int viewH = 0;
    private float hudHeight = 0f;
    private float dangerY = 0f;
    private long lastTickNanos = 0L;

    public GameView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        loadHighScore();
    }

    private float dp(float v) {
        return v * density;
    }

    private float sp(float v) {
        return v * scaledDensity;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewW = w;
        viewH = h;
        hudHeight = dp(64);
        dangerY = h - dp(38);

        bgGradient = new LinearGradient(0, 0, 0, h, BG_TOP, BG_BOTTOM, Shader.TileMode.CLAMP);
        dangerGradient = new LinearGradient(
            0, dangerY - dp(24), 0, dangerY,
            Color.argb(0, 248, 113, 113), Color.argb(70, 248, 113, 113),
            Shader.TileMode.CLAMP
        );

        float margin = dp(16);
        float gap = dp(10);
        float cardW = (w - margin * 2 - gap * 2) / 3f;
        float cardH = dp(86);
        float cardTop = h * 0.45f;
        for (int i = 0; i < 3; i++) {
            float left = margin + i * (cardW + gap);
            difficultyCards[i].set(left, cardTop, left + cardW, cardTop + cardH);
        }

        float btnW = Math.min(dp(240), w - dp(48));
        float btnH = dp(48);
        float btnLeft = (w - btnW) / 2f;
        float btnTop = h * 0.68f;
        primaryButton.set(btnLeft, btnTop, btnLeft + btnW, btnTop + btnH);
        secondaryButton.set(btnLeft, btnTop + btnH + dp(14), btnLeft + btnW, btnTop + btnH * 2 + dp(14));

        lastTickNanos = System.nanoTime();
        postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_DOWN) {
            return super.onTouchEvent(event);
        }
        float x = event.getX();
        float y = event.getY();

        if (state == State.MENU) {
            Difficulty[] values = Difficulty.values();
            for (int i = 0; i < values.length; i++) {
                if (difficultyCards[i].contains(x, y)) {
                    difficulty = values[i];
                    invalidate();
                    return true;
                }
            }
            if (primaryButton.contains(x, y)) {
                startNewGame();
                return true;
            }
        } else if (state == State.PAUSED) {
            if (primaryButton.contains(x, y)) {
                state = State.PLAYING;
                lastTickNanos = System.nanoTime();
                return true;
            }
            if (secondaryButton.contains(x, y)) {
                state = State.MENU;
                return true;
            }
        } else if (state == State.GAME_OVER) {
            if (primaryButton.contains(x, y)) {
                startNewGame();
                return true;
            }
            if (secondaryButton.contains(x, y)) {
                state = State.MENU;
                return true;
            }
        }
        return true;
    }

    public void onLetterTyped(char rawChar) {
        if (state != State.PLAYING || !Character.isLetter(rawChar)) {
            return;
        }
        char lower = Character.toLowerCase(rawChar);
        totalKeystrokes++;

        if (lockedWord == null) {
            FallingWord best = findLowestMatchingWord(lower);
            if (best != null) {
                lockedWord = best;
                typedIndex = 1;
                correctKeystrokes++;
                if (typedIndex >= lockedWord.getText().length()) {
                    completeLockedWord();
                }
            } else {
                combo = 0;
            }
        } else {
            String target = lockedWord.getText();
            if (typedIndex < target.length() && target.charAt(typedIndex) == lower) {
                typedIndex++;
                correctKeystrokes++;
                if (typedIndex >= target.length()) {
                    completeLockedWord();
                }
            } else {
                lockedWord.triggerErrorFlash();
                combo = 0;
            }
        }
    }

    public void onBackspace() {
        if (state != State.PLAYING) {
            return;
        }
        if (lockedWord != null && typedIndex > 0) {
            typedIndex--;
            if (typedIndex == 0) {
                lockedWord = null;
            }
        }
    }

    public void onClearLock() {
        if (state == State.PLAYING) {
            lockedWord = null;
            typedIndex = 0;
        }
    }

    public void togglePause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
        } else if (state == State.PAUSED) {
            state = State.PLAYING;
            lastTickNanos = System.nanoTime();
        }
    }

    public void onPauseLifecycle() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
        }
    }

    private FallingWord findLowestMatchingWord(char firstChar) {
        FallingWord best = null;
        for (FallingWord w : words) {
            if (!w.getText().isEmpty() && w.getText().charAt(0) == firstChar) {
                if (best == null || w.getY() > best.getY()) {
                    best = w;
                }
            }
        }
        return best;
    }

    private void completeLockedWord() {
        FallingWord completed = lockedWord;
        words.remove(completed);
        lockedWord = null;
        typedIndex = 0;

        wordsCleared++;
        combo++;
        if (combo > bestCombo) {
            bestCombo = combo;
        }

        int multiplier = getComboMultiplier();
        int points = completed.getText().length() * 10 * multiplier;
        if (doublePointsTimer > 0f) {
            points *= 2;
        }
        score += points;
        if (score > highScore) {
            highScore = score;
        }

        level = 1 + (wordsCleared / 10);

        if (completed.getPowerType() == FallingWord.PowerType.FREEZE) {
            freezeTimer = 4.5f;
        } else if (completed.getPowerType() == FallingWord.PowerType.DOUBLE_POINTS) {
            doublePointsTimer = 8.0f;
        }

        spawnBurst(completed.getX() + dp(36), completed.getY() - dp(10), completed.getPowerType());
    }

    private void spawnBurst(float cx, float cy, FallingWord.PowerType powerType) {
        int color = switch (powerType) {
            case FREEZE -> ACCENT_CYAN;
            case DOUBLE_POINTS -> ACCENT_GOLD;
            case NONE -> ACCENT_GREEN;
        };
        for (int i = 0; i < 14; i++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            float speed = dp(50 + rng.nextFloat() * 130);
            float life = 0.35f + rng.nextFloat() * 0.35f;
            float radius = dp(2.5f + rng.nextFloat() * 3.0f);
            particles.add(new Particle(
                cx, cy,
                (float) Math.cos(angle) * speed,
                (float) Math.sin(angle) * speed,
                life, color, radius
            ));
        }
    }

    private void startNewGame() {
        words.clear();
        particles.clear();
        lockedWord = null;
        typedIndex = 0;

        score = 0;
        lives = difficulty.startingLives;
        level = 1;
        wordsCleared = 0;
        combo = 0;
        bestCombo = 0;
        correctKeystrokes = 0;
        totalKeystrokes = 0;
        playTimeSeconds = 0f;
        spawnTimer = 0.4f;
        freezeTimer = 0f;
        doublePointsTimer = 0f;

        state = State.PLAYING;
        lastTickNanos = System.nanoTime();
        spawnWord();
    }

    private void updateFrame() {
        long now = System.nanoTime();
        if (lastTickNanos == 0L) {
            lastTickNanos = now;
        }
        float dt = Math.min(0.05f, (now - lastTickNanos) / 1_000_000_000f);
        lastTickNanos = now;

        if (state == State.PLAYING && viewW > 0 && viewH > 0) {
            playTimeSeconds += dt;

            if (freezeTimer > 0f) {
                freezeTimer = Math.max(0f, freezeTimer - dt);
            }
            if (doublePointsTimer > 0f) {
                doublePointsTimer = Math.max(0f, doublePointsTimer - dt);
            }

            boolean frozen = freezeTimer > 0f;
            if (!frozen) {
                spawnTimer -= dt;
                if (spawnTimer <= 0f) {
                    spawnWord();
                    spawnTimer = Math.max(0.60f, difficulty.baseSpawnInterval - (level - 1) * 0.11f);
                }
            }

            Iterator<FallingWord> it = words.iterator();
            while (it.hasNext()) {
                FallingWord w = it.next();
                w.update(dt, frozen);
                if (w.getY() >= dangerY) {
                    it.remove();
                    if (w == lockedWord) {
                        lockedWord = null;
                        typedIndex = 0;
                    }
                    lives--;
                    combo = 0;
                    if (lives <= 0) {
                        lives = 0;
                        state = State.GAME_OVER;
                        saveHighScore();
                        break;
                    }
                }
            }
        }

        Iterator<Particle> pit = particles.iterator();
        while (pit.hasNext()) {
            Particle p = pit.next();
            p.update(dt);
            if (!p.isAlive()) {
                pit.remove();
            }
        }
    }

    private void spawnWord() {
        if (viewW <= 0) {
            return;
        }
        String text = WordBank.nextWord(level, rng);
        for (int attempt = 0; attempt < 4; attempt++) {
            boolean duplicate = false;
            for (FallingWord existing : words) {
                if (existing.getText().equals(text)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                break;
            }
            text = WordBank.nextWord(level, rng);
        }

        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setTextSize(sp(17));
        float textW = textPaint.measureText(text);
        float boxW = textW + dp(24);

        float minX = dp(12);
        float maxX = Math.max(minX + 4f, viewW - boxW - dp(12));
        float x = minX + rng.nextFloat() * (maxX - minX);

        float speedPx = dp(difficulty.baseSpeedDp + (level - 1) * 5.5f + rng.nextFloat() * 10f);

        FallingWord.PowerType power = FallingWord.PowerType.NONE;
        int roll = rng.nextInt(100);
        if (roll < 7) {
            power = FallingWord.PowerType.FREEZE;
        } else if (roll < 13) {
            power = FallingWord.PowerType.DOUBLE_POINTS;
        }

        words.add(new FallingWord(text, x, hudHeight + dp(22), speedPx, power));
    }

    private int getComboMultiplier() {
        return Math.min(5, 1 + (combo / 5));
    }

    private int getWpm() {
        if (playTimeSeconds < 1f) {
            return 0;
        }
        return Math.round((correctKeystrokes / 5f) / (playTimeSeconds / 60f));
    }

    private int getAccuracy() {
        if (totalKeystrokes == 0) {
            return 100;
        }
        return Math.round((correctKeystrokes * 100f) / totalKeystrokes);
    }

    private void loadHighScore() {
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        highScore = prefs.getInt(KEY_HIGH_SCORE, 0);
    }

    private void saveHighScore() {
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_HIGH_SCORE, highScore).apply();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        updateFrame();

        // Background
        if (bgGradient != null) {
            paint.setShader(bgGradient);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, 0, viewW, viewH, paint);
            paint.setShader(null);
        }

        // Subtle grid
        paint.setColor(Color.argb(14, 255, 255, 255));
        paint.setStrokeWidth(1f);
        float step = dp(40);
        for (float gx = 0; gx < viewW; gx += step) {
            canvas.drawLine(gx, 0, gx, viewH, paint);
        }
        for (float gy = 0; gy < viewH; gy += step) {
            canvas.drawLine(0, gy, viewW, gy, paint);
        }

        switch (state) {
            case MENU -> drawMenu(canvas);
            case PLAYING -> drawGameplay(canvas);
            case PAUSED -> {
                drawGameplay(canvas);
                drawPauseOverlay(canvas);
            }
            case GAME_OVER -> {
                drawGameplay(canvas);
                drawGameOverOverlay(canvas);
            }
        }

        postInvalidateOnAnimation();
    }

    private void drawMenu(Canvas canvas) {
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(sp(30));
        drawCenteredText(canvas, "QUICK GA", viewW / 2f, viewH * 0.17f, TEXT_PRIMARY);

        textPaint.setTypeface(Typeface.SANS_SERIF);
        textPaint.setTextSize(sp(14));
        drawCenteredText(canvas, "Type falling words before they hit the line", viewW / 2f, viewH * 0.24f, TEXT_MUTED);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(sp(16));
        drawCenteredText(canvas, "High Score: " + highScore, viewW / 2f, viewH * 0.31f, ACCENT_GOLD);

        textPaint.setTextSize(sp(13));
        drawCenteredText(canvas, "SELECT DIFFICULTY", viewW / 2f, viewH * 0.41f, ACCENT_CYAN);

        Difficulty[] values = Difficulty.values();
        for (int i = 0; i < values.length; i++) {
            Difficulty d = values[i];
            RectF r = difficultyCards[i];
            boolean selected = (d == difficulty);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(selected ? Color.argb(50, 56, 189, 248) : Color.argb(170, 15, 23, 42));
            canvas.drawRoundRect(r, dp(12), dp(12), paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(selected ? dp(2) : dp(1));
            paint.setColor(selected ? ACCENT_CYAN : CARD_BORDER);
            canvas.drawRoundRect(r, dp(12), dp(12), paint);

            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setTextSize(sp(15));
            drawCenteredText(canvas, d.label, r.centerX(), r.top + dp(34), selected ? TEXT_PRIMARY : TEXT_MUTED);

            textPaint.setTypeface(Typeface.SANS_SERIF);
            textPaint.setTextSize(sp(12));
            drawCenteredText(canvas, d.startingLives + " Lives", r.centerX(), r.top + dp(60), TEXT_MUTED);
        }

        drawButton(canvas, primaryButton, "START GAME", ACCENT_CYAN, BG_TOP);

        textPaint.setTypeface(Typeface.SANS_SERIF);
        textPaint.setTextSize(sp(12));
        drawCenteredText(canvas, "Cyan = Freeze Time   |   Gold = 2x Points", viewW / 2f, viewH * 0.86f, TEXT_MUTED);
    }

    private void drawGameplay(Canvas canvas) {
        if (freezeTimer > 0f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(26, 56, 189, 248));
            canvas.drawRect(0, hudHeight, viewW, dangerY, paint);
        }

        if (dangerGradient != null) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(dangerGradient);
            canvas.drawRect(0, dangerY - dp(24), viewW, dangerY, paint);
            paint.setShader(null);
        }
        paint.setColor(ACCENT_RED);
        paint.setStrokeWidth(dp(2));
        canvas.drawLine(0, dangerY, viewW, dangerY, paint);

        for (FallingWord w : words) {
            drawWord(canvas, w);
        }

        paint.setStyle(Paint.Style.FILL);
        for (Particle p : particles) {
            paint.setColor(p.getColor());
            paint.setAlpha(p.getAlphaInt());
            canvas.drawCircle(p.getX(), p.getY(), p.getRadius(), paint);
        }
        paint.setAlpha(255);

        // Bottom status strip
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(HUD_BG);
        canvas.drawRect(0, dangerY + dp(1), viewW, viewH, paint);

        textPaint.setTypeface(Typeface.SANS_SERIF);
        textPaint.setTextSize(sp(12));
        String status = (lockedWord != null)
            ? "Locked: \"" + lockedWord.getText().substring(0, typedIndex) + "\""
            : "Tap a word's first letter on the keyboard below";
        drawCenteredText(canvas, status, viewW / 2f, dangerY + dp(24), TEXT_MUTED);

        drawHud(canvas);
    }

    private void drawWord(Canvas canvas, FallingWord w) {
        textPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        textPaint.setTextSize(sp(17));

        String text = w.getText();
        float textW = textPaint.measureText(text);
        float padX = dp(12);
        float boxW = textW + padX * 2f;
        float boxH = dp(32);
        float bx = w.getX();
        float by = w.getY() - boxH + dp(6);
        wordBox.set(bx, by, bx + boxW, by + boxH);

        boolean isLocked = (w == lockedWord);
        int borderColor = switch (w.getPowerType()) {
            case FREEZE -> ACCENT_CYAN;
            case DOUBLE_POINTS -> ACCENT_GOLD;
            case NONE -> isLocked ? ACCENT_GREEN : CARD_BORDER;
        };
        if (w.getErrorFlashTimer() > 0f) {
            borderColor = ACCENT_RED;
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isLocked ? Color.argb(235, 15, 23, 42) : Color.argb(200, 15, 23, 42));
        canvas.drawRoundRect(wordBox, dp(10), dp(10), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(isLocked ? dp(2) : dp(1.2f));
        paint.setColor(borderColor);
        canvas.drawRoundRect(wordBox, dp(10), dp(10), paint);

        float tx = bx + padX;
        float ty = by + dp(22);

        if (isLocked && typedIndex > 0) {
            String typed = text.substring(0, typedIndex);
            String remaining = text.substring(typedIndex);
            textPaint.setColor(ACCENT_GREEN);
            canvas.drawText(typed, tx, ty, textPaint);
            float typedW = textPaint.measureText(typed);
            textPaint.setColor(TEXT_PRIMARY);
            canvas.drawText(remaining, tx + typedW, ty, textPaint);
        } else {
            int wordColor = switch (w.getPowerType()) {
                case FREEZE -> ACCENT_CYAN;
                case DOUBLE_POINTS -> ACCENT_GOLD;
                case NONE -> TEXT_PRIMARY;
            };
            textPaint.setColor(wordColor);
            canvas.drawText(text, tx, ty, textPaint);
        }
    }

    private void drawHud(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(HUD_BG);
        canvas.drawRect(0, 0, viewW, hudHeight, paint);

        paint.setColor(Color.parseColor("#334155"));
        paint.setStrokeWidth(dp(1));
        canvas.drawLine(0, hudHeight, viewW, hudHeight, paint);

        float colW = viewW / 5f;
        drawHudStat(canvas, "SCORE", String.valueOf(score), colW * 0.5f, TEXT_PRIMARY);
        drawHudStat(canvas, "COMBO", combo + "x" + getComboMultiplier(), colW * 1.5f,
            combo >= 5 ? ACCENT_GOLD : ACCENT_CYAN);
        drawHudStat(canvas, "WPM", String.valueOf(getWpm()), colW * 2.5f, ACCENT_GREEN);
        drawHudStat(canvas, "LVL", String.valueOf(level), colW * 3.5f, ACCENT_PURPLE);

        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < difficulty.startingLives; i++) {
            hearts.append(i < lives ? "♥" : "♡");
        }
        drawHudStat(canvas, "LIVES", hearts.toString(), colW * 4.5f, ACCENT_RED);

        if (freezeTimer > 0f || doublePointsTimer > 0f) {
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setTextSize(sp(11));
            float badgeY = hudHeight + dp(16);
            if (freezeTimer > 0f) {
                textPaint.setColor(ACCENT_CYAN);
                canvas.drawText(String.format("FREEZE %.1fs", freezeTimer), dp(12), badgeY, textPaint);
            }
            if (doublePointsTimer > 0f) {
                textPaint.setColor(ACCENT_GOLD);
                String lbl = String.format("2X PTS %.1fs", doublePointsTimer);
                canvas.drawText(lbl, viewW - textPaint.measureText(lbl) - dp(12), badgeY, textPaint);
            }
        }
    }

    private void drawHudStat(Canvas canvas, String label, String value, float centerX, int valueColor) {
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(sp(10));
        drawCenteredText(canvas, label, centerX, dp(22), TEXT_MUTED);

        textPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        textPaint.setTextSize(sp(15));
        drawCenteredText(canvas, value, centerX, dp(46), valueColor);
    }

    private void drawPauseOverlay(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(205, 15, 23, 42));
        canvas.drawRect(0, 0, viewW, viewH, paint);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(sp(30));
        drawCenteredText(canvas, "PAUSED", viewW / 2f, viewH * 0.42f, TEXT_PRIMARY);

        drawButton(canvas, primaryButton, "RESUME", ACCENT_CYAN, BG_TOP);
        drawButton(canvas, secondaryButton, "MAIN MENU", Color.parseColor("#334155"), TEXT_PRIMARY);
    }

    private void drawGameOverOverlay(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(220, 15, 23, 42));
        canvas.drawRect(0, 0, viewW, viewH, paint);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(sp(30));
        drawCenteredText(canvas, "GAME OVER", viewW / 2f, viewH * 0.24f, ACCENT_RED);

        textPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        textPaint.setTextSize(sp(18));
        drawCenteredText(canvas, "Score: " + score + "  |  Best: " + highScore, viewW / 2f, viewH * 0.35f, ACCENT_GOLD);

        textPaint.setTypeface(Typeface.SANS_SERIF);
        textPaint.setTextSize(sp(14));
        drawCenteredText(canvas,
            String.format("Words: %d   |   WPM: %d   |   Acc: %d%%", wordsCleared, getWpm(), getAccuracy()),
            viewW / 2f, viewH * 0.43f, TEXT_PRIMARY);
        drawCenteredText(canvas, "Best Combo: " + bestCombo, viewW / 2f, viewH * 0.49f, ACCENT_CYAN);

        drawButton(canvas, primaryButton, "PLAY AGAIN", ACCENT_CYAN, BG_TOP);
        drawButton(canvas, secondaryButton, "MAIN MENU", Color.parseColor("#334155"), TEXT_PRIMARY);
    }

    private void drawButton(Canvas canvas, RectF rect, String label, int bgColor, int fgColor) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRoundRect(rect, dp(12), dp(12), paint);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(sp(15));
        drawCenteredText(canvas, label, rect.centerX(), rect.centerY() + dp(5), fgColor);
    }

    private void drawCenteredText(Canvas canvas, String text, float centerX, float y, int color) {
        textPaint.setColor(color);
        float w = textPaint.measureText(text);
        canvas.drawText(text, centerX - w / 2f, y, textPaint);
    }
}
