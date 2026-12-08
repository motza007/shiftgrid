package com.pmdeveloper.shiftgrid;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PRIVACY_URL = "https://gist.github.com/motza007";

    private SatinTheme theme;
    private ProEntitlementManager billing;
    private AdMobRewardedManager admob;
    private boolean thai;

    private ShiftViews.AuroraView aurora;
    private TextView payBigTv, subMetricsTv, badgeTv, footerTv;
    private GridLayout calGrid;
    private final Button[] stampBtns = new Button[5];
    private final List<ShiftCore.DayEntry> days = new ArrayList<>();
    private final TextView[] cellTvs = new TextView[31];

    private ShiftCore.ShiftCode activeStamp = ShiftCore.ShiftCode.MORNING;
    private double otStamp = 0.0;
    private double baseSalary = 22000.0;
    private double nightAllowance = 120.0;
    private Dialog unlockDialog;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) getWindow().setDecorFitsSystemWindows(false);
        thai = AppLang.isThai(this);
        theme = new SatinTheme(AppLang.isDark(this));
        for (int i = 0; i < 30; i++) {
            int r = i % 6;
            ShiftCore.ShiftCode sc = r < 2 ? ShiftCore.ShiftCode.MORNING : (r < 4 ? ShiftCore.ShiftCode.NIGHT : ShiftCore.ShiftCode.OFF);
            days.add(new ShiftCore.DayEntry(sc, (r == 1) ? 2.0 : 0.0));
        }

        admob = new AdMobRewardedManager(this);
        admob.initAndRequestConsent(this);
        billing = new ProEntitlementManager(this, (pro, price, msg) -> runOnUiThread(() -> {
            if (pro) dismissUnlockDialog();
            if (msg != null && !msg.isEmpty()) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshHeader();
        }));
        buildUi();
        selectStamp(ShiftCore.ShiftCode.MORNING);
        refreshGrid();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        aurora = new ShiftViews.AuroraView(this, theme);
        root.addView(aurora, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int p = dp(13);
        wrap.setPadding(p, dp(36), p, dp(22));
        root.addView(wrap, new FrameLayout.LayoutParams(-1, -1));

        // Top Bar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        top.addView(logo, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, 0, 0);
        TextView titleTv = new TextView(this);
        titleTv.setText("ShiftGrid");
        titleTv.setTextColor(theme.ink);
        titleTv.setTextSize(19f);
        titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        badgeTv = new TextView(this);
        badgeTv.setTextColor(theme.muted); badgeTv.setTextSize(11.5f);
        titles.addView(titleTv); titles.addView(badgeTv);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageButton menuBtn = new ImageButton(this);
        menuBtn.setImageResource(R.drawable.ic_menu);
        menuBtn.setColorFilter(theme.ink);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        menuBtn.setMinimumWidth(dp(48)); menuBtn.setMinimumHeight(dp(48));
        menuBtn.setOnClickListener(v -> showMenuSheet());
        top.addView(menuBtn, new LinearLayout.LayoutParams(dp(48), dp(48)));
        wrap.addView(top);

        // Hero Payroll Summary Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(theme.cardDrawable(this, 20f));
        hero.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(-1, -2);
        heroLp.topMargin = dp(8);
        wrap.addView(hero, heroLp);

        payBigTv = new TextView(this);
        payBigTv.setTextColor(theme.accentStart);
        payBigTv.setTextSize(28f);
        payBigTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        payBigTv.setGravity(Gravity.CENTER);
        hero.addView(payBigTv);

        subMetricsTv = new TextView(this);
        subMetricsTv.setTextColor(theme.muted);
        subMetricsTv.setTextSize(12.5f);
        subMetricsTv.setGravity(Gravity.CENTER);
        subMetricsTv.setLineSpacing(0f, 1.2f);
        hero.addView(subMetricsTv);

        // Stamp Picker Palette (M, A, N, H, Off) + Pattern button
        LinearLayout pal = new LinearLayout(this);
        pal.setOrientation(LinearLayout.HORIZONTAL);
        String[] sNames = {t("เช้า", "Morn"), t("บ่าย", "Aft"), t("ดึก", "Night"), t("หยุด2x", "Hol"), t("พัก", "Off")};
        ShiftCore.ShiftCode[] codes = {ShiftCore.ShiftCode.MORNING, ShiftCore.ShiftCode.AFTERNOON, ShiftCore.ShiftCode.NIGHT, ShiftCore.ShiftCode.HOLIDAY_WORK, ShiftCore.ShiftCode.OFF};
        for (int i = 0; i < 5; i++) {
            final ShiftCore.ShiftCode c = codes[i];
            Button b = new Button(this);
            b.setAllCaps(false); b.setText(sNames[i]); b.setTextSize(11.5f);
            b.setPadding(dp(2), 0, dp(2), 0);
            b.setOnClickListener(v -> selectStamp(c));
            stampBtns[i] = b;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.setMargins(dp(2), dp(8), dp(2), dp(6));
            pal.addView(b, lp);
        }
        wrap.addView(pal);

        // Compact 7-Column Month Grid Card
        LinearLayout gridCard = new LinearLayout(this);
        gridCard.setOrientation(LinearLayout.VERTICAL);
        gridCard.setBackground(theme.cardDrawable(this, 20f));
        gridCard.setPadding(dp(8), dp(10), dp(8), dp(10));
        LinearLayout.LayoutParams gcLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        wrap.addView(gridCard, gcLp);

        calGrid = new GridLayout(this);
        calGrid.setColumnCount(7);
        for (int i = 0; i < 30; i++) {
            final int idx = i;
            TextView cell = new TextView(this);
            cell.setGravity(Gravity.CENTER);
            cell.setTextSize(12f);
            cell.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            cell.setOnClickListener(v -> {
                ShiftCore.DayEntry d = days.get(idx);
                if (d.code == activeStamp && d.code != ShiftCore.ShiftCode.OFF) {
                    d.otHours = (d.otHours >= 4.0) ? 0.0 : (d.otHours + 2.0);
                } else {
                    d.code = activeStamp;
                    d.otHours = otStamp;
                }
                refreshGrid();
            });
            cellTvs[i] = cell;
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = dp(48);
            glp.columnSpec = GridLayout.spec(i % 7, 1f);
            glp.setMargins(dp(2), dp(3), dp(2), dp(3));
            calGrid.addView(cell, glp);
        }
        gridCard.addView(calGrid, new LinearLayout.LayoutParams(-1, -2));

        // Bottom Buttons (Auto Fill 4-2 + Share Schedule PNG + Export .xlsx)
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(-1, -2); btLp.topMargin = dp(8);

        LinearLayout rotBtn = theme.buildSatinButton(this, R.drawable.ic_plus, t("ลงกะ 4-2", "4-2 Auto"), false);
        rotBtn.setOnClickListener(v -> apply42Pattern());
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(48), 0.9f); lp1.rightMargin = dp(5);
        btns.addView(rotBtn, lp1);

        LinearLayout pngBtn = theme.buildSatinButton(this, R.drawable.ic_photo, t("แชร์รูปกะ", "Share PNG"), false);
        pngBtn.setOnClickListener(v -> shareSchedulePng());
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, dp(48), 1f); lp2.rightMargin = dp(5);
        btns.addView(pngBtn, lp2);

        LinearLayout xlsBtn = theme.buildSatinButton(this, R.drawable.ic_share, t("ส่งออก .xlsx", "Export .xlsx"), true);
        xlsBtn.setOnClickListener(v -> exportXlsx());
        btns.addView(xlsBtn, new LinearLayout.LayoutParams(0, dp(48), 1.05f));
        wrap.addView(btns, btLp);

        footerTv = new TextView(this);
        footerTv.setTextColor(theme.muted); footerTv.setTextSize(11.5f); footerTv.setGravity(Gravity.CENTER);
        footerTv.setPadding(0, dp(6), 0, 0);
        wrap.addView(footerTv);

        setContentView(root);
        refreshHeader();
    }

    private void selectStamp(ShiftCore.ShiftCode code) {
        activeStamp = code;
        ShiftCore.ShiftCode[] codes = {ShiftCore.ShiftCode.MORNING, ShiftCore.ShiftCode.AFTERNOON, ShiftCore.ShiftCode.NIGHT, ShiftCore.ShiftCode.HOLIDAY_WORK, ShiftCore.ShiftCode.OFF};
        for (int i = 0; i < 5; i++) {
            boolean act = (codes[i] == code);
            stampBtns[i].setBackground(theme.pillDrawable(this, act));
            stampBtns[i].setTextColor(act ? Color.WHITE : theme.ink);
        }
    }

    private void apply42Pattern() {
        if (!billing.hasProAccess()) { showUnlockDialog(1); return; }
        for (int i = 0; i < days.size(); i++) {
            int r = i % 6;
            ShiftCore.ShiftCode sc = r < 2 ? ShiftCore.ShiftCode.MORNING : (r < 4 ? ShiftCore.ShiftCode.NIGHT : ShiftCore.ShiftCode.OFF);
            days.set(i, new ShiftCore.DayEntry(sc, (r < 4) ? 2.0 : 0.0));
        }
        refreshGrid();
        Toast.makeText(this, t("ลงกะหมุนเวียน 4-2 พร้อม OT อัตโนมัติแล้ว", "Applied 4-2 shift rotation + OT"), Toast.LENGTH_SHORT).show();
    }

    private void refreshGrid() {
        ShiftCore.PayrollSummary sum = ShiftCore.computePayroll(baseSalary, 8.0, nightAllowance, days);
        String cur = t("฿", "$");
        payBigTv.setText(String.format(Locale.US, "%s%,.0f", cur, sum.totalGrossPay));
        subMetricsTv.setText(String.format(Locale.US,
            t("ทำงาน %d วัน  •  กะดึก %d  •  OT %.0f ชม. (+%s%,.0f)",
              "Work %d d  •  Night %d  •  OT %.0f h (+%s%,.0f)"),
            sum.workDays, sum.nightShifts, sum.totalOtHours, cur, sum.otPay + sum.nightAllowance + sum.holidayPay));

        for (int i = 0; i < 30; i++) {
            ShiftCore.DayEntry de = days.get(i);
            TextView tv = cellTvs[i];
            int bgCol = ShiftViews.colorForShift(de.code);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(10));
            gd.setColor(bgCol != 0 ? bgCol : theme.pillBg);
            gd.setStroke(dp(0.75f), theme.rimColor);
            tv.setBackground(gd);
            tv.setTextColor(bgCol != 0 ? Color.WHITE : theme.ink);
            String otTxt = de.otHours > 0 ? ("+" + (int) de.otHours) : "";
            tv.setText((i + 1) + "\n" + ShiftCore.codeShort(de.code, thai) + otTxt);
        }
    }

    private void shareSchedulePng() {
        try {
            ShiftCore.PayrollSummary sum = ShiftCore.computePayroll(baseSalary, 8.0, nightAllowance, days);
            Bitmap bmp = ShiftViews.renderScheduleCardBitmap(t("เดือนนี้ (30 วัน)", "Monthly Roster"), thai, days, sum);
            File out = new File(AppShareProvider.getExportsDir(this), "ShiftGrid_Schedule.png");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            bmp.recycle();
            Uri uri = AppShareProvider.buildUri("ShiftGrid_Schedule.png");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, t("แชร์รูปตารางกะ", "Share Schedule PNG")));
        } catch (Exception ex) {
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void exportXlsx() {
        if (!billing.hasProAccess()) { showUnlockDialog(2); return; }
        try {
            ShiftCore.PayrollSummary sum = ShiftCore.computePayroll(baseSalary, 8.0, nightAllowance, days);
            List<List<String>> rows = new ArrayList<>();
            rows.add(Arrays.asList("Day", "Shift", "OT Hours", "Total Summary"));
            for (int i = 0; i < days.size(); i++) {
                ShiftCore.DayEntry d = days.get(i);
                String extra = (i == 0) ? String.format(Locale.US, "Gross=%.2f | OT=%.2f", sum.totalGrossPay, sum.otPay) : "";
                rows.add(Arrays.asList(String.valueOf(i + 1), d.code.name(), String.format(Locale.US, "%.1f", d.otHours), extra));
            }
            File out = new File(AppShareProvider.getExportsDir(this), "ShiftGrid_Payroll.xlsx");
            OoxmlWriter.writeWorkbook(out, "ShiftRoster", rows);
            Uri uri = AppShareProvider.buildUri("ShiftGrid_Payroll.xlsx");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, t("ส่งออกตารางเงินเดือน .xlsx", "Export Payroll .xlsx")));
        } catch (Exception ex) {
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showSalaryEditor() {
        EditText et = new EditText(this);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf((int) baseSalary));
        new AlertDialog.Builder(this)
            .setTitle(t("ตั้งค่าเงินเดือนฐาน", "Base Monthly Salary"))
            .setView(et)
            .setPositiveButton(t("บันทึก", "Save"), (dg, w) -> {
                try { baseSalary = Math.max(1000, Double.parseDouble(et.getText().toString().trim())); refreshGrid(); }
                catch (Exception ignored) {}
            })
            .setNegativeButton(t("ยกเลิก", "Cancel"), null).show();
    }

    private void refreshHeader() {
        boolean pro = billing.hasProAccess();
        String tier = billing.isPro() ? t("Pro ถาวร", "Pro Lifetime") : (pro ? t("ปลดล็อก 24 ชม.", "24h Pass") : t("รุ่นฟรี", "Free"));
        badgeTv.setText(tier + "  •  " + t("แตะวันซ้ำเพื่อเพิ่ม OT", "Tap day again for +2h OT"));
        footerTv.setText(t("แตะ ≡ เพื่อแก้ไขเงินเดือนฐาน สลับ EN/TH หรือธีม", "Tap ≡ Menu to edit salary, EN/TH or theme"));
    }

    private void dismissUnlockDialog() { if (unlockDialog != null && unlockDialog.isShowing()) unlockDialog.dismiss(); unlockDialog = null; }

    private void showUnlockDialog(final int afterAction) {
        dismissUnlockDialog();
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.cardDrawable(this, 22f)); box.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView h = new TextView(this); h.setText(t("ปลดล็อกกะหมุนเวียน & ส่งออก Excel", "Unlock Rotation & .xlsx Payroll"));
        h.setTextColor(theme.ink); h.setTextSize(17.5f); h.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        TextView sub = new TextView(this); sub.setText(t("ดูโฆษณาเพื่อปลดล็อกฟรี 24 ชม. หรืออัปเกรดถาวร ", "Watch short ad for 24h unlock or lifetime Pro ") + billing.getPriceLabel(thai));
        sub.setTextColor(theme.muted); sub.setTextSize(13f); sub.setPadding(0, dp(8), 0, dp(14));

        LinearLayout adBtn = theme.buildSatinButton(this, R.drawable.ic_play, t("ดูโฆษณา ปลดล็อก 24 ชม.", "Watch Ad • 24h Pass"), true);
        adBtn.setOnClickListener(v -> admob.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
            @Override public void onRewardGranted() {
                billing.grant24hPass();
                runOnUiThread(() -> {
                    dismissUnlockDialog(); refreshHeader();
                    if (afterAction == 1) apply42Pattern(); else exportXlsx();
                });
            }
            @Override public void onAdUnavailable() { runOnUiThread(() -> Toast.makeText(MainActivity.this, t("โฆษณายังไม่พร้อม", "Ad not ready yet"), Toast.LENGTH_SHORT).show()); }
        }));
        LinearLayout proBtn = theme.buildSatinButton(this, R.drawable.ic_crown, t("อัปเกรด Pro ถาวร ", "Upgrade Pro ") + billing.getPriceLabel(thai), false);
        proBtn.setOnClickListener(v -> { dismissUnlockDialog(); billing.launchPurchaseFlow(this, thai); });
        LinearLayout closeBtn = theme.buildSatinButton(this, R.drawable.ic_close, t("ปิด", "Close"), false);
        closeBtn.setOnClickListener(v -> dismissUnlockDialog());
        box.addView(h); box.addView(sub);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.bottomMargin = dp(8);
        box.addView(adBtn, lp); box.addView(proBtn, lp); box.addView(closeBtn, new LinearLayout.LayoutParams(-1, dp(48)));
        d.setContentView(box);
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        unlockDialog = d; d.show();
    }

    private void showMenuSheet() {
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.cardDrawable(this, 22f)); box.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout salBtn = theme.buildSatinButton(this, R.drawable.ic_edit, t("ตั้งค่าเงินเดือนฐาน", "Edit Base Salary"), false);
        salBtn.setOnClickListener(v -> { d.dismiss(); showSalaryEditor(); });
        LinearLayout langBtn = theme.buildSatinButton(this, R.drawable.ic_language, t("สลับเป็น English", "Switch to ไทย"), false);
        langBtn.setOnClickListener(v -> { d.dismiss(); AppLang.toggleLang(this); recreate(); });
        LinearLayout darkBtn = theme.buildSatinButton(this, R.drawable.ic_theme_moon, t("สลับโหมด สว่าง / มืด", "Toggle Light / Dark"), false);
        darkBtn.setOnClickListener(v -> { d.dismiss(); AppLang.toggleDark(this); recreate(); });
        LinearLayout proBtn = theme.buildSatinButton(this, R.drawable.ic_crown, t("อัปเกรด ShiftGrid Pro ", "Upgrade Pro ") + billing.getPriceLabel(thai), true);
        proBtn.setOnClickListener(v -> { d.dismiss(); billing.launchPurchaseFlow(this, thai); });
        LinearLayout restBtn = theme.buildSatinButton(this, R.drawable.ic_check, t("กู้คืนการซื้อ Pro", "Restore Purchase"), false);
        restBtn.setOnClickListener(v -> { d.dismiss(); billing.restorePurchases(true); });
        LinearLayout privBtn = theme.buildSatinButton(this, R.drawable.ic_shield, t("นโยบายความเป็นส่วนตัว", "Privacy Policy"), false);
        privBtn.setOnClickListener(v -> { d.dismiss(); startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.bottomMargin = dp(8);
        box.addView(salBtn, lp); box.addView(langBtn, lp); box.addView(darkBtn, lp); box.addView(proBtn, lp); box.addView(restBtn, lp);
        box.addView(privBtn, new LinearLayout.LayoutParams(-1, dp(48)));
        d.setContentView(box);
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        d.show();
    }

    private int dp(float v) { return SatinTheme.dp(this, v); }
    private String t(String th, String en) { return AppLang.t(thai, th, en); }
}
