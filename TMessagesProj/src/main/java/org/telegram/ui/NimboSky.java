package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.utils.settings.SharedSettings;

import java.util.Calendar;
import java.util.HashMap;

/**
 * The halo is an arc over an avatar: online glows, typing runs a light along it, a new message flashes. It replaces
 * the green dot. The sky is the background of the chat list's header and changes with the time of the day.
 * The Windows version has the same in nimbo/nimbo_sky.cpp: change both.
 */
public class NimboSky extends View {

    public static final int ONLINE = 0, TYPING = 1, FLASH = 2, GHOST = 3;

    private static final long BREATH = 3200, RUN = 1150, FLASH_TIME = 1300, CLOUDS = 90_000;
    private static final int FLASHES = 2, NEW_MESSAGE = 10;
    private static final float ARC_START = 218, ARC_SPAN = 104;

    private static final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF arc = new RectF();

    static {
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    private static class Seen {
        int last;
        long started;
    }

    private static final HashMap<String, Seen> seenMessages = new HashMap<>();

    private static boolean animated() {
        return MessagesController.getGlobalMainSettings().getBoolean("view_animations", true);
    }

    public static boolean haloShown() {
        return SharedSettings.nimboHalo.get();
    }

    private static int haloColor(Theme.ResourcesProvider resourcesProvider) {
        final int custom = SharedSettings.nimboHaloColor.get();
        return custom != 0 ? custom : isDark(Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider)) ? 0xFFFFA45C : 0xFFF26A12;
    }

    private static boolean isDark(int color) {
        return ColorUtils.calculateLuminance(color) < 0.3;
    }

    /** The halo of a chat in the list. Asks the cell to draw again while it moves. */
    public static void drawChatHalo(View cell, Canvas canvas, RectF avatar, int account, long dialogId, MessageObject message,
                                    boolean online, boolean typing, Theme.ResourcesProvider resourcesProvider) {
        if (!haloShown() || avatar.width() < dp(30)) {
            return;
        }
        // in a busy group it would never stop: only if its sound is on
        final boolean lively = dialogId > 0 || !MessagesController.getInstance(account).isDialogMuted(dialogId, 0);
        typing &= lively;
        final long flash = lively ? flashStarted(account, dialogId, message) : 0;
        if (!online && !typing && flash == 0) {
            return;
        }
        draw(cell, canvas, avatar, flash != 0 ? FLASH : typing ? TYPING : ONLINE, haloColor(resourcesProvider), flash);
    }

    /** When the flash about a new message began, 0 if there is nothing to flash about. */
    private static long flashStarted(int account, long dialogId, MessageObject message) {
        if (message == null || message.getId() <= 0 || !animated()) {
            return 0;
        }
        final long now = SystemClock.elapsedRealtime();
        final String key = account + "_" + dialogId;
        Seen seen = seenMessages.get(key);
        if (seen == null) {
            seenMessages.put(key, seen = new Seen());
            seen.last = message.getId();
        } else if (message.getId() > seen.last) {
            seen.last = message.getId();
            final int passed = ConnectionsManager.getInstance(account).getCurrentTime() - message.messageOwner.date;
            seen.started = !message.isOut() && passed < NEW_MESSAGE ? now : 0;
        }
        if (seen.started != 0 && now - seen.started >= FLASHES * FLASH_TIME) {
            seen.started = 0;
        }
        return seen.started;
    }

    private static void stroke(Canvas canvas, int color, float width, float opacity, float from, float span) {
        arcPaint.setColor(ColorUtils.setAlphaComponent(color, Math.round(255 * opacity)));
        arcPaint.setStrokeWidth(width);
        canvas.drawArc(arc, from, span, false, arcPaint);
    }

    public static void draw(View view, Canvas canvas, RectF avatar, int state, int color, long flashStarted) {
        final boolean animated = animated();
        final long now = SystemClock.elapsedRealtime();
        final float unit = avatar.width() / 46f;
        arc.set(avatar);
        arc.inset(-5 * unit, -5 * unit);
        if (state == ONLINE) {
            final double phase = animated ? now % BREATH / (double) BREATH : 0;
            stroke(canvas, color, 6.5f * unit, (float) (0.22 + 0.10 * Math.cos(phase * 2 * Math.PI)), ARC_START, ARC_SPAN);
            stroke(canvas, color, 2.5f * unit, 1, ARC_START, ARC_SPAN);
            if (animated) {
                view.postInvalidateDelayed(160);
            }
        } else if (state == TYPING) {
            stroke(canvas, color, 2.5f * unit, 0.3f, ARC_START, ARC_SPAN);
            final float light = 34, progress = animated ? now % RUN / (float) RUN : 0.5f;
            final float from = ARC_START - light + progress * (ARC_SPAN + light);
            final float left = Math.max(from, ARC_START), right = Math.min(from + light, ARC_START + ARC_SPAN);
            if (right > left) {
                stroke(canvas, color, 3.2f * unit, 1, left, right - left);
            }
            if (animated) {
                view.postInvalidateOnAnimation();
            }
        } else if (state == FLASH) {
            final float progress = (now - flashStarted) % FLASH_TIME / (float) FLASH_TIME;
            final float scale = 0.94f + 0.12f * progress;
            canvas.save();
            canvas.scale(scale, scale, arc.centerX(), arc.centerY());
            stroke(canvas, color, 7 * unit, 1 - progress, ARC_START, ARC_SPAN);
            canvas.restore();
            stroke(canvas, color, 3.2f * unit, 1, ARC_START, ARC_SPAN);
            view.postInvalidateOnAnimation();
        } else {
            for (float a = 0; a <= ARC_SPAN; a += 6.5f) {
                stroke(canvas, color, 1.7f * unit, 1, ARC_START + a, 0.2f);
            }
        }
    }

    // The sky

    private static final int[][] PHASES = { // the hour it begins, the top and the bottom colors
        {0, 0xFF1A1430, 0xFF4A2B3E}, {5, 0xFFFFB08A, 0xFFFFE6B4}, {9, 0xFF8CC4EA, 0xFFE4F2F7}, {17, 0xFFE8694A, 0xFFFFC07A}, {21, 0xFF1A1430, 0xFF4A2B3E}
    };
    private static final int[][] DARK_PHASES = { // over a dark list it is always a night, only its shade tells the time
        {0, 0xFF1A1430, 0xFF4A2B3E}, {5, 0xFF2B1F45, 0xFF7A465C}, {9, 0xFF122040, 0xFF2C4C70}, {17, 0xFF33182E, 0xFF8A3F38}, {21, 0xFF1A1430, 0xFF4A2B3E}
    };
    private static final float[] STARS = {.09f, .32f, .27f, .62f, .44f, .27f, .63f, .52f, .77f, .30f, .91f, .66f, .97f, .34f};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), skyPaint = new Paint();
    private final Path cloud = new Path();
    private int shaderTop, shaderBottom, shaderHeight;

    public NimboSky(Context context) {
        super(context);
    }

    public static boolean skyShown() {
        return SharedSettings.nimboSky.get();
    }

    private static int[] colors() {
        final int custom = SharedSettings.nimboSkyColor.get();
        if (custom != 0) {
            return new int[]{custom, ColorUtils.blendARGB(custom, 0xFFFFFAF5, 0.45f)};
        }
        final Calendar time = Calendar.getInstance();
        final float hours = time.get(Calendar.HOUR_OF_DAY) + time.get(Calendar.MINUTE) / 60f;
        final int[][] phases = isDark(Theme.getColor(Theme.key_windowBackgroundWhite)) ? DARK_PHASES : PHASES;
        int i = phases.length - 1;
        while (phases[i][0] > hours) {
            --i;
        }
        // the first half an hour of a phase is a passage from the previous one
        final int[] now = phases[i], was = phases[Math.max(i - 1, 0)];
        final float part = Math.min(1, (hours - now[0]) * 2);
        return new int[]{ColorUtils.blendARGB(was[1], now[1], part), ColorUtils.blendARGB(was[2], now[2], part)};
    }

    /** Color of the title and the icons over the sky. */
    public static int textColor() {
        return isDark(colors()[0]) ? 0xFFFFF3E2 : 0xFF2A1206;
    }

    private void drawCloud(Canvas canvas, float left, float bottom, float w, int color) {
        final float h = w * 0.45f;
        cloud.rewind();
        cloud.addRoundRect(left, bottom - h * 0.55f, left + w, bottom + h * 0.65f, h * 0.3f, h * 0.3f, Path.Direction.CW);
        cloud.addCircle(left + w * 0.39f, bottom - h + w * 0.21f, w * 0.21f, Path.Direction.CW);
        cloud.addCircle(left + w * 0.67f, bottom - h * 0.80f + w * 0.17f, w * 0.17f, Path.Direction.CW);
        paint.setColor(color);
        canvas.drawPath(cloud, paint);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int width = getWidth(), height = getHeight();
        final int[] sky = colors();
        if (skyPaint.getShader() == null || shaderTop != sky[0] || shaderBottom != sky[1] || shaderHeight != height) {
            skyPaint.setShader(new LinearGradient(0, 0, 0, shaderHeight = height, shaderTop = sky[0], shaderBottom = sky[1], Shader.TileMode.CLAMP));
        }
        canvas.drawRect(0, 0, width, height, skyPaint);
        if (isDark(sky[0])) {
            paint.setColor(0xCCFFF3E2);
            for (int i = 0; i < STARS.length; i += 2) {
                canvas.drawCircle(STARS[i] * width, STARS[i + 1] * height, dpf2(1.1f), paint);
            }
        }
        final boolean animated = animated();
        final float sway = animated ? (float) Math.sin(SystemClock.elapsedRealtime() % CLOUDS / (double) CLOUDS * 2 * Math.PI) : 0;
        final int white = isDark(Theme.getColor(Theme.key_windowBackgroundWhite)) && isDark(sky[0]) ? Theme.getColor(Theme.key_windowBackgroundWhite) : 0xFFFFFAF5;
        // the title and the icons are over the clouds: these are faint and low
        drawCloud(canvas, width - dpf2(128 - 9 * sway), height + dp(6), dp(96), ColorUtils.setAlphaComponent(white, 0x99));
        drawCloud(canvas, width * 0.36f - dpf2(14 * sway), height + dp(12), dp(78), ColorUtils.setAlphaComponent(white, 0x66));
        if (animated && getAlpha() > 0) {
            postInvalidateDelayed(500);
        }
    }
}
