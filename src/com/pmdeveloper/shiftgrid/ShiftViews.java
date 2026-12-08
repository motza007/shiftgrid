package com.pmdeveloper.shiftgrid;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

public final class ShiftViews {
    private ShiftViews() {}

    public static final class AuroraView extends View {
        private final Paint p1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int cBg, c1, c2, c3;
        public AuroraView(Context ctx, SatinTheme th) { super(ctx); applyTheme(th); }
        public void applyTheme(SatinTheme th) { cBg = th.surfaceBg; c1 = th.orb1; c2 = th.orb2; c3 = th.orb3; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            c.drawColor(cBg);
            float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            p1.setShader(new RadialGradient(w * 0.14f, h * 0.12f, w * 0.65f, c1, 0, Shader.TileMode.CLAMP));
            p2.setShader(new RadialGradient(w * 0.88f, h * 0.36f, w * 0.62f, c2, 0, Shader.TileMode.CLAMP));
            p3.setShader(new RadialGradient(w * 0.48f, h * 0.88f, w * 0.56f, c3, 0, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p1); c.drawRect(0, 0, w, h, p2); c.drawRect(0, 0, w, h, p3);
        }
    }

    public static int colorForShift(ShiftCore.ShiftCode code) {
        switch (code) {
            case MORNING: return 0xFF0284C7;
            case AFTERNOON: return 0xFFD97706;
            case NIGHT: return 0xFF7C3AED;
            case HOLIDAY_WORK: return 0xFFDC2626;
            default: return 0x00000000;
        }
    }

    public static Bitmap renderScheduleCardBitmap(String monthTitle, boolean thai, List<ShiftCore.DayEntry> days, ShiftCore.PayrollSummary sum) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1280, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFFFDF6FC);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF1A1B22); p.setTextSize(46f); p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        c.drawText("ShiftGrid  •  " + monthTitle, 54f, 88f, p);
        p.setColor(0xFF646674); p.setTextSize(30f); p.setTypeface(Typeface.DEFAULT);
        c.drawText(String.format(Locale.US, thai ? "วันทำงาน %d  •  กะดึก %d  •  OT %.1f ชม.  •  รวม ฿%.0f" : "Work %d d  •  Night %d  •  OT %.1f h  •  Total %.0f",
            sum.workDays, sum.nightShifts, sum.totalOtHours, sum.totalGrossPay), 54f, 140f, p);

        int cols = 7; float cw = (1080f - 108f) / cols; float ch = 152f;
        for (int i = 0; i < days.size(); i++) {
            int col = i % cols, row = i / cols;
            float x = 54f + col * cw + 6f, y = 188f + row * ch + 6f;
            ShiftCore.DayEntry de = days.get(i);
            int bg = colorForShift(de.code);
            p.setColor(bg == 0 ? 0xFFF3EBF5 : bg);
            c.drawRoundRect(x, y, x + cw - 12f, y + ch - 12f, 20f, 20f, p);
            p.setColor(bg == 0 ? 0xFF1A1B22 : Color.WHITE);
            p.setTextSize(28f); p.setTextAlign(Paint.Align.LEFT);
            c.drawText(String.valueOf(i + 1), x + 14f, y + 38f, p);
            p.setTextSize(36f); p.setTextAlign(Paint.Align.CENTER);
            c.drawText(ShiftCore.codeShort(de.code, thai), x + (cw - 12f) * 0.5f, y + 90f, p);
            if (de.otHours > 0) {
                p.setTextSize(22f);
                c.drawText("+" + (int) de.otHours + "h", x + (cw - 12f) * 0.5f, y + 122f, p);
            }
        }
        p.setTextAlign(Paint.Align.LEFT);
        return bmp;
    }
}
