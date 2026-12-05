package com.quicktype.android;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;

/**
 * Main Android Activity hosting the 60 FPS GameView and a zero-autocorrect arcade keyboard.
 */
public class MainActivity extends Activity {

    private static final String[] KEYBOARD_ROWS = {
        "QWERTYUIOP",
        "ASDFGHJKL",
        "ZXCVBNM"
    };

    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        applySystemBarInsets(root);

        gameView = new GameView(this);
        LinearLayout.LayoutParams gameParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        );
        root.addView(gameView, gameParams);

        LinearLayout keyboard = buildArcadeKeyboard();
        LinearLayout.LayoutParams kbParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        root.addView(keyboard, kbParams);

        setContentView(root);
    }

    @SuppressWarnings("deprecation")
    private void applySystemBarInsets(LinearLayout root) {
        root.setOnApplyWindowInsetsListener((v, windowInsets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = windowInsets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                );
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                v.setPadding(
                    windowInsets.getSystemWindowInsetLeft(),
                    windowInsets.getSystemWindowInsetTop(),
                    windowInsets.getSystemWindowInsetRight(),
                    windowInsets.getSystemWindowInsetBottom()
                );
            }
            return windowInsets;
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (gameView != null) {
            gameView.onPauseLifecycle();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (gameView != null) {
            if (keyCode == KeyEvent.KEYCODE_DEL) {
                gameView.onBackspace();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
                gameView.onClearLock();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_TAB) {
                gameView.togglePause();
                return true;
            }
            int unicode = event.getUnicodeChar();
            if (unicode != 0 && Character.isLetter((char) unicode)) {
                gameView.onLetterTyped((char) unicode);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private LinearLayout buildArcadeKeyboard() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Color.parseColor("#0B1120"));
        int padH = dp(6);
        int padV = dp(8);
        container.setPadding(padH, padV, padH, dp(12));

        // Row 1 & Row 2
        container.addView(buildLetterRow(KEYBOARD_ROWS[0], false));
        container.addView(buildLetterRow(KEYBOARD_ROWS[1], true));

        // Row 3 + Backspace
        LinearLayout row3 = buildLetterRow(KEYBOARD_ROWS[2], false);
        row3.addView(createActionKey("⌫", "#334155", "#F8FAFC", 1.5f, () -> gameView.onBackspace()));
        container.addView(row3);

        // Utility Row: CLEAR LOCK | PAUSE
        LinearLayout utilRow = new LinearLayout(this);
        utilRow.setOrientation(LinearLayout.HORIZONTAL);
        utilRow.setPadding(dp(2), dp(4), dp(2), 0);
        utilRow.addView(createActionKey("CLEAR", "#1E293B", "#94A3B8", 1f, () -> gameView.onClearLock()));
        utilRow.addView(createActionKey("PAUSE", "#1E293B", "#38BDF8", 1f, () -> gameView.togglePause()));
        container.addView(utilRow);

        return container;
    }

    private LinearLayout buildLetterRow(String letters, boolean indent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        int sidePad = indent ? dp(14) : dp(2);
        row.setPadding(sidePad, dp(3), sidePad, dp(3));

        for (int i = 0; i < letters.length(); i++) {
            char ch = letters.charAt(i);
            row.addView(createActionKey(
                String.valueOf(ch),
                "#1E293B",
                "#F8FAFC",
                1f,
                () -> gameView.onLetterTyped(ch)
            ));
        }
        return row;
    }

    private Button createActionKey(String label, String bgHex, String fgHex, float weight, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, label.length() > 1 ? 13 : 16);
        btn.setTextColor(Color.parseColor(fgHex));
        btn.setPadding(0, 0, 0, 0);
        btn.setMinimumHeight(0);
        btn.setMinHeight(0);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(bgHex));
        bg.setCornerRadius(dp(7));
        bg.setStroke(dp(1), Color.parseColor("#334155"));
        btn.setBackground(bg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(42), weight);
        int margin = dp(2);
        params.setMargins(margin, 0, margin, 0);
        btn.setLayoutParams(params);

        btn.setOnClickListener(v -> action.run());
        return btn;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
