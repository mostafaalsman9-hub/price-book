package com.mano.pricebook;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#0B1220"), CARD = Color.parseColor("#17233A"), ACC = Color.parseColor("#38BDF8"),
            TXT = Color.parseColor("#F0F4FA"), SUB = Color.parseColor("#8E9BB3"), GRN = Color.parseColor("#4ADE80"),
            AMB = Color.parseColor("#FBBF24"), RD = Color.parseColor("#F87171"), DEEP = Color.parseColor("#0C3A52");
    SharedPreferences sp; JSONArray items; int tab = 0; LinearLayout body, tabs;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    String money(double v) { if (Math.abs(v - Math.rint(v)) < 0.005) return String.format(Locale.US, "%.0f", v); return String.format(Locale.US, "%.2f", v); }
    EditText num(String h) { EditText e = new EditText(this); e.setHint(h); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setSingleLine(true); return e; }
    LinearLayout form(View... v) { LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20), dp(10), dp(20), 0); f.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); for (View x : v) f.addView(x); return f; }
    double d(EditText e) { try { return Double.parseDouble(e.getText().toString().trim()); } catch (Exception x) { return -1; } }
    void save() { sp.edit().putString("it", items.toString()).apply(); render(); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        try { items = new JSONArray(sp.getString("it", "[]")); } catch (Exception e) { items = new JSONArray(); }
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(40), dp(16), dp(40)); sv.addView(c);
        c.addView(tv("🏷️ دفتر الأسعار", 30, ACC, true));
        c.addView(tv("اعرف أرخص سوبرماركت لسلة مشترياتك", 14, SUB, false));
        tabs = new LinearLayout(this); c.addView(tabs, lp(12));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, lp(10));
        setContentView(sv); render();
    }

    void render() {
        tabs.removeAllViews();
        String[] n = {"🏷️ الأصناف", "🛒 المقارنة"};
        for (int i = 0; i < 2; i++) {
            final int k = i;
            TextView t = tv(n[i], 15, tab == i ? Color.BLACK : TXT, true);
            t.setPadding(dp(18), dp(10), dp(18), dp(10)); t.setBackground(bg(tab == i ? ACC : CARD, 14));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(dp(8));
            t.setOnClickListener(v -> { tab = k; render(); });
            tabs.addView(t, p);
        }
        body.removeAllViews(); if (tab == 0) list(); else compare();
    }

    // last price recorded per store, in insertion order
    LinkedHashMap<String, Double> latest(JSONObject it) {
        LinkedHashMap<String, Double> m = new LinkedHashMap<>();
        JSONArray p = it.optJSONArray("p"); if (p == null) return m;
        for (int i = 0; i < p.length(); i++) { JSONObject e = p.optJSONObject(i); m.put(e.optString("s"), e.optDouble("v")); }
        return m;
    }

    // change of the given store's price between its last two entries
    double change(JSONObject it, String store) {
        JSONArray p = it.optJSONArray("p"); if (p == null) return 0;
        double prev = -1, last = -1;
        for (int i = 0; i < p.length(); i++) { JSONObject e = p.optJSONObject(i); if (e.optString("s").equals(store)) { if (last >= 0) prev = last; last = e.optDouble("v"); } }
        if (prev <= 0 || last <= 0) return 0;
        return (last - prev) / prev * 100;
    }

    void list() {
        TextView add = tv("＋ صنف جديد", 16, Color.BLACK, true); add.setGravity(Gravity.CENTER);
        add.setPadding(dp(14), dp(14), dp(14), dp(14)); add.setBackground(bg(ACC, 16));
        add.setOnClickListener(v -> addItem()); body.addView(add);
        if (items.length() == 0) { body.addView(tv("ابدأ بصنف بتشتريه كل أسبوع: لبن، زيت، سكر... وسجّل سعره في أكتر من سوبرماركت. البرنامج يوريك أرخصهم.", 14, SUB, false), lp(14)); return; }
        for (int i = items.length() - 1; i >= 0; i--) {
            final int k = i; final JSONObject it = items.optJSONObject(i);
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(dp(14), dp(12), dp(14), dp(12)); c.setBackground(bg(CARD, 14));
            c.addView(tv("🏷️ " + it.optString("n"), 17, TXT, true));
            LinkedHashMap<String, Double> m = latest(it);
            if (m.isEmpty()) c.addView(tv("لسه مفيش أسعار مسجلة. دوس على الصنف وأضف سعر.", 13, SUB, false), lp(3));
            else {
                String bs = ""; double bv = Double.MAX_VALUE;
                for (Map.Entry<String, Double> e : m.entrySet()) if (e.getValue() < bv) { bv = e.getValue(); bs = e.getKey(); }
                c.addView(tv("أرخص: " + bs + " — " + money(bv) + " ج.م", 15, GRN, true), lp(4));
                double ch = change(it, bs);
                if (Math.abs(ch) > 0.05) c.addView(tv(ch > 0 ? "▲ غلى " + money(Math.abs(ch)) + "% عن آخر مرة" : "▼ رخص " + money(Math.abs(ch)) + "% عن آخر مرة", 13, ch > 0 ? RD : GRN, false), lp(2));
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, Double> e : m.entrySet()) { if (sb.length() > 0) sb.append("   •   "); sb.append(e.getKey()).append(" ").append(money(e.getValue())); }
                c.addView(tv(sb.toString(), 12, SUB, false), lp(4));
            }
            c.setOnClickListener(v -> history(k));
            c.setOnLongClickListener(v -> { new AlertDialog.Builder(this).setMessage("حذف الصنف " + it.optString("n") + " وكل أسعاره؟").setPositiveButton("حذف", (x, w) -> { items.remove(k); save(); }).setNegativeButton("إلغاء", null).show(); return true; });
            body.addView(c, lp(8));
        }
        body.addView(tv("دوس على الصنف تسجّل سعر جديد. ضغطة طويلة تحذف الصنف.", 12, SUB, false), lp(12));
    }

    void addItem() {
        final EditText n = new EditText(this); n.setHint("اسم الصنف (مثال: لبن ١ لتر)"); n.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("صنف جديد").setView(form(n)).setPositiveButton("حفظ", (x, w) -> {
            String s = n.getText().toString().trim(); if (s.isEmpty()) { Toast.makeText(this, "اكتب اسم الصنف", Toast.LENGTH_SHORT).show(); return; }
            try { JSONObject j = new JSONObject(); j.put("n", s); j.put("p", new JSONArray()); items.put(j); save(); } catch (Exception e) {}
        }).setNegativeButton("إلغاء", null).show();
    }

    void history(final int idx) {
        final JSONObject it = items.optJSONObject(idx);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(18), dp(10), dp(18), dp(10)); c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        JSONArray p = it.optJSONArray("p");
        if (p == null || p.length() == 0) c.addView(tv("مفيش أسعار مسجلة", 14, SUB, false));
        else for (int i = p.length() - 1; i >= 0; i--) { JSONObject e = p.optJSONObject(i); c.addView(tv("• " + e.optString("s") + " — " + money(e.optDouble("v")) + " ج.م", 14, TXT, false), lp(4)); }
        ScrollView sv = new ScrollView(this); sv.addView(c);
        new AlertDialog.Builder(this).setTitle(it.optString("n")).setView(sv)
            .setPositiveButton("＋ سعر جديد", (x, w) -> addPrice(idx))
            .setNeutralButton("حذف آخر سعر", (x, w) -> { JSONArray q = items.optJSONObject(idx).optJSONArray("p"); if (q != null && q.length() > 0) { q.remove(q.length() - 1); save(); } })
            .setNegativeButton("إغلاق", null).show();
    }

    void addPrice(final int idx) {
        final JSONObject it = items.optJSONObject(idx);
        final EditText s = new EditText(this); s.setHint("اسم السوبرماركت"); s.setSingleLine(true);
        LinkedHashMap<String, Double> m = latest(it); if (!m.isEmpty()) s.setText(m.keySet().iterator().next());
        final EditText v = num("السعر (جنيه)");
        new AlertDialog.Builder(this).setTitle("سعر " + it.optString("n")).setView(form(s, v)).setPositiveButton("حفظ", (x, w) -> {
            String st = s.getText().toString().trim(); double pv = d(v);
            if (st.isEmpty() || pv <= 0) { Toast.makeText(this, "اكتب اسم المتجر والسعر", Toast.LENGTH_SHORT).show(); return; }
            try { JSONObject j = new JSONObject(); j.put("s", st); j.put("v", pv); it.getJSONArray("p").put(j); save(); } catch (Exception e) {}
        }).setNegativeButton("إلغاء", null).show();
    }

    void compare() {
        LinkedHashMap<String, Double> tot = new LinkedHashMap<>(), cnt = new LinkedHashMap<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            for (Map.Entry<String, Double> e : latest(it).entrySet()) {
                Double t = tot.get(e.getKey()); tot.put(e.getKey(), (t == null ? 0 : t) + e.getValue());
                Double q = cnt.get(e.getKey()); cnt.put(e.getKey(), (q == null ? 0 : q) + 1);
            }
        }
        if (tot.isEmpty()) { body.addView(tv("سجّل أسعار أصنافك في أكتر من متجر، وهنا يظهر إجمالي السلة في كل متجر وترتيبهم من الأرخص.", 14, SUB, false), lp(10)); return; }
        List<String> names = new ArrayList<>(tot.keySet());
        Collections.sort(names, (a, b) -> Double.compare(tot.get(a), tot.get(b)));
        LinearLayout s = new LinearLayout(this); s.setOrientation(LinearLayout.VERTICAL); s.setPadding(dp(16), dp(16), dp(16), dp(16)); s.setBackground(bg(DEEP, 20));
        s.addView(tv("🏆 الأرخص للسلة", 13, SUB, false));
        s.addView(tv(names.get(0), 24, TXT, true));
        s.addView(tv("إجمالي " + money(tot.get(names.get(0))) + " ج.م   •   " + cnt.get(names.get(0)).intValue() + " صنف", 14, ACC, true), lp(4));
        body.addView(s);
        for (int i = 0; i < names.size(); i++) {
            String n = names.get(i); double t = tot.get(n); int q = cnt.get(n).intValue();
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
            c.setPadding(dp(14), dp(12), dp(14), dp(12)); c.setBackground(bg(i == 0 ? Color.parseColor("#14432B") : CARD, 12));
            TextView l = tv((i == 0 ? "🏆 " : (i + 1) + ". ") + n, 16, TXT, true); l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            TextView r = tv(money(t) + " ج.م", 16, i == 0 ? GRN : AMB, true);
            c.addView(l); c.addView(r);
            LinearLayout wrap = new LinearLayout(this); wrap.setOrientation(LinearLayout.VERTICAL); wrap.addView(c);
            wrap.addView(tv(q + " صنف مسجل عند المتجر ده", 11, SUB, false), lp(2));
            body.addView(wrap, lp(8));
        }
        body.addView(tv("المقارنة بتستخدم آخر سعر مسجل لكل صنف في كل متجر. المتجر اللي مش فيه الصنف بيتحسب من غير الصنف ده، فقارن عدد الأصناف قبل ما تقرر.", 12, SUB, false), lp(12));
    }
}
