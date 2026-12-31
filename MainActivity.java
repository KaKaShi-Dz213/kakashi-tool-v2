package com.kakashi.tool;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    static final int RED = Color.rgb(255, 70, 80), BG = Color.rgb(8, 11, 18), CARD = Color.rgb(20, 24, 34);
    static final String[] BRANDS = {"Auto detect", "Honor", "Huawei", "Xiaomi", "Samsung", "Oppo"};
    static final String[] TABS = {"Home", "Service App", "AGX", "Screen", "Advanced"};
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    String serial, brand = "Auto detect", details = "No device connected";
    LinearLayout page, nav;
    TextView status;
    int tab;

    @Override public void onCreate(Bundle b) { super.onCreate(b); welcome(); }

    void welcome() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(BG);
        boolean art = false;
        try (InputStream in = getAssets().open("welcome.png")) {
            ImageView img = new ImageView(this);
            img.setImageBitmap(BitmapFactory.decodeStream(in));
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            f.addView(img);
            art = true;
        } catch (IOException ignored) { }
        LinearLayout box = column();
        box.setPadding(40, 100, 40, 60);
        box.setGravity(art ? Gravity.BOTTOM : Gravity.CENTER);
        if (!art) {
            text(box, "KaKaShi TooL", 38, Color.rgb(80, 200, 255)).setGravity(Gravity.CENTER);
            text(box, "Modify and refresh your phone", 15, Color.WHITE).setGravity(Gravity.CENTER);
        }
        Button[] pick = new Button[1];
        pick[0] = button(box, "Select your device  >", () -> new AlertDialog.Builder(this)
                .setItems(BRANDS, (d, i) -> { brand = BRANDS[i]; pick[0].setText(brand); }).show());
        button(box, "Continue  >", this::home);
        f.addView(box);
        setContentView(f);
    }

    void home() {
        LinearLayout root = column();
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);
        LinearLayout top = new LinearLayout(this);
        top.setPadding(24, 24, 24, 0);
        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setPadding(28, 20, 28, 20);
        status.setBackground(card());
        top.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        Button term = new Button(this);
        term.setText(">_"); term.setTextColor(RED); term.setBackground(card());
        term.setOnClickListener(v -> terminal());
        top.addView(term);
        root.addView(top);
        ScrollView s = new ScrollView(this);
        page = column();
        page.setPadding(24, 16, 24, 24);
        s.addView(page);
        root.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        nav = new LinearLayout(this);
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            TextView t = new TextView(this);
            t.setText(new String[]{"\u2302", "\u2692", "\u26A1\uFE0E", "\u25AF", "\u2630"}[i] + "\n" + TABS[i]); t.setTextSize(12); t.setGravity(Gravity.CENTER);
            t.setPadding(0, 40, 0, 40);
            t.setOnClickListener(v -> open(n));
            nav.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
        }
        root.addView(nav);
        setContentView(root);
        open(0);
    }

    void open(int n) {
        tab = n;
        page.removeAllViews();
        status.setText(serial == null ? "\u25CB Not connected" : "\u25CF Device Connected\nWireless ADB  |  " + brand);
        for (int i = 0; i < TABS.length; i++) {
            TextView t = (TextView) nav.getChildAt(i);
            t.setTextColor(i == n ? RED : Color.GRAY);
            t.setBackgroundColor(i == n ? CARD : BG);
        }
        if (n == 0) {
            TextView t = text(page, "DEVICE OVERVIEW\n\n" + details, 15, Color.WHITE);
            t.setBackground(card()); t.setPadding(32, 32, 32, 32);
            item("Pair new device", () -> ask("Pairing IP:PORT", a -> ask("6-digit code",
                    c -> run(() -> show(adb("pair", a, c))))));
            device("Extended Information", () -> shell("dumpsys battery | grep -E 'level|temperature|health'; df -h /data; echo Security patch: $(getprop ro.build.version.security_patch)"));
            device("Model Specifications", () -> shell("echo CPU: $(getprop ro.product.cpu.abi); grep MemTotal /proc/meminfo; wm size; wm density"));
            item("Connect", () -> ask("Main IP:PORT", a -> run(() -> connect(a))));
        } else if (n == 1) {
            device("Remove brand bloatware", () -> pick(list("global"), true));
            device("Remove Chinese apps", () -> pick(list("china"), true));
            device("Optional (may break accounts/push)", () -> pick(list("optional"), false));
            device("Chinese keyboards", () -> pick(list("keyboard"), false));
            device("Chinese location (may affect GPS)", () -> pick(list("location"), false));
            device("Remove Google extras", () -> pick(lists("google", "global"), true));
            device("Remove Google app", () -> pick(Arrays.asList("com.google.android.googlequicksearchbox"), false));
            device("Remove Microsoft apps", () -> pick(lists("microsoft", "global"), true));
            device("Delete any app", () -> pick(null, false));
            device("Restore removed apps", this::restore);
            item("Install APK / APKS", () -> startActivityForResult(
                    new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), 1));
        } else if (n == 2) {
            device("Performance boost (animations)", () -> shell("for k in window_animation_scale transition_animation_scale animator_duration_scale; do settings put global $k 0.5; done"));
            device("Performance mode ON", () -> shell("cmd power set-fixed-performance-mode-enabled true"));
            device("High FPS 90", () -> fps(90));
            device("High FPS 120", () -> fps(120));
            device("Disable blur", () -> shell("settings put global disable_window_blurs 1"));
            device("Sleep an app", () -> ask("Package name", p -> run(() -> shell("cmd appops set " + p.replaceAll("[^A-Za-z0-9._]", "") + " RUN_ANY_IN_BACKGROUND ignore"))));
            device("Clear cache", () -> shell("pm trim-caches 999G"));
            device("RAM boost", () -> shell("am kill-all"));
            device("Back to normal", () -> shell("for k in window_animation_scale transition_animation_scale animator_duration_scale; do settings put global $k 1; done; settings delete system peak_refresh_rate; settings delete system min_refresh_rate; settings delete secure miui_refresh_rate; settings put global disable_window_blurs 0; cmd power set-fixed-performance-mode-enabled false; for p in $(pm list packages -3 | cut -d: -f2); do cmd appops set $p RUN_ANY_IN_BACKGROUND allow; done"));
        } else if (n == 3) {
            text(page, "Screen control is not ready yet.", 16, Color.LTGRAY);
        } else {
            item("ADB terminal", this::terminal);
            device("Set English language", () -> shell("am start -a android.settings.LOCALE_SETTINGS"));
            device("Reboot", () -> confirmThen("Reboot the phone?", () -> adb("-s", serial, "reboot")));
            item("Change device type", this::welcome);
        }
    }

    String adb(String... args) {
        try {
            List<String> cmd = new ArrayList<>();
            cmd.add(getApplicationInfo().nativeLibraryDir + "/libadb.so");
            cmd.addAll(Arrays.asList(args));
            ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
            pb.environment().put("HOME", getFilesDir().getPath());
            pb.environment().put("TMPDIR", getCacheDir().getPath());
            File out = File.createTempFile("adb", ".txt", getCacheDir());
            pb.redirectOutput(out);
            Process p = pb.start();
            if (!p.waitFor(60, TimeUnit.SECONDS)) p.destroy();
            String s = new String(java.nio.file.Files.readAllBytes(out.toPath())).trim();
            out.delete();
            return s;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    String sh(String... args) {
        List<String> a = new ArrayList<>(Arrays.asList("-s", serial, "shell"));
        a.addAll(Arrays.asList(args));
        return adb(a.toArray(new String[0]));
    }

    void show(String msg) {
        runOnUiThread(() -> new AlertDialog.Builder(this).setMessage(msg).setPositiveButton("OK", null).show());
    }

    void connect(String a) {
        String r = adb("connect", a);
        if (!r.contains("connected to")) { show(r); return; }
        serial = a;
        String maker = sh("getprop", "ro.product.manufacturer");
        if (brand.equals("Auto detect")) {
            String m = maker.toLowerCase();
            for (String x : BRANDS) if (m.contains(x.toLowerCase())) brand = x;
            if (m.contains("realme") || m.contains("oneplus")) brand = "Oppo";
            if (m.contains("redmi") || m.contains("poco")) brand = "Xiaomi";
        }
        details = "Manufacturer: " + maker + "\nModel: " + sh("getprop", "ro.product.model")
                + "\nCodename: " + sh("getprop", "ro.product.device")
                + "\nAndroid: " + sh("getprop", "ro.build.version.release")
                + "\nBuild: " + sh("getprop", "ro.build.display.id")
                + "\nChipset: " + sh("getprop", "ro.soc.model")
                + "\nBootloader locked: " + sh("getprop", "ro.boot.flash.locked")
                + "\nSlot: " + sh("getprop", "ro.boot.slot_suffix");
        runOnUiThread(() -> open(tab));
    }

    List<String> lists(String b, String section) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("lists.txt")))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] p = line.split("\\|");
                if (p[0].equals(b) && p[1].equals(section)) return Arrays.asList(p[2].split(" "));
            }
        } catch (IOException e) { show(e.getMessage()); }
        return new ArrayList<>();
    }

    List<String> list(String section) { return lists(brand.toLowerCase(), section); }

    /** wanted == null means every user app */
    void pick(List<String> wanted, boolean preChecked) {
        List<String> found = new ArrayList<>();
        String keyboard = sh("settings", "get", "secure", "default_input_method").split("/")[0];
        for (String line : sh("pm", "list", "packages", wanted == null ? "-3" : "-e").split("\n")) {
            String p = line.replace("package:", "").trim();
            if (!p.isEmpty() && !p.equals(keyboard) && (wanted == null || wanted.contains(p))) found.add(p);
        }
        if (found.isEmpty()) { show("Nothing found."); return; }
        Collections.sort(found);
        String[] items = found.toArray(new String[0]);
        boolean[] on = new boolean[items.length];
        Arrays.fill(on, preChecked);
        runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Select apps")
                .setMultiChoiceItems(items, on, (d, i, v) -> on[i] = v)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Next", (d, w) -> {
                    List<String> sel = new ArrayList<>();
                    for (int i = 0; i < items.length; i++) if (on[i]) sel.add(items[i]);
                    if (!sel.isEmpty()) confirmThen("Remove " + sel.size() + " app(s)? Data of apps you installed is lost.\n\n"
                            + String.join("\n", sel), () -> remove(sel));
                }).show());
    }

    void remove(List<String> sel) {
        StringBuilder log = new StringBuilder();
        String key = sh("getprop", "ro.serialno");
        Set<String> saved = new HashSet<>(getPreferences(MODE_PRIVATE).getStringSet(key, new HashSet<>()));
        for (String p : sel) {
            String r = sh("pm", "uninstall", "-k", "--user", "0", p);
            log.append(p).append(": ").append(r).append('\n');
            if (r.contains("Success")) saved.add(p);
        }
        getPreferences(MODE_PRIVATE).edit().putStringSet(key, saved).apply();
        show(log.toString());
    }

    void restore() {
        StringBuilder log = new StringBuilder();
        for (String p : getPreferences(MODE_PRIVATE).getStringSet(sh("getprop", "ro.serialno"), new HashSet<>()))
            log.append(sh("cmd", "package", "install-existing", p)).append('\n');
        show(log.length() == 0 ? "Nothing to restore." : log.toString());
    }

    void shell(String cmd) {
        String r = sh(cmd);
        show(r.isEmpty() ? "Done" : r);
    }

    void fps(int v) {
        shell("settings put system peak_refresh_rate " + v + "; settings put system min_refresh_rate " + v
                + (brand.equals("Xiaomi") ? "; settings put secure miui_refresh_rate " + v : ""));
    }

    void terminal() {
        if (serial == null) { show("Connect a phone first."); return; }
        ask("Shell command (runs immediately)", c -> run(() -> shell(c)));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        run(() -> install(uri));
    }

    void install(Uri uri) {
        if (serial == null) { show("Connect a phone first."); return; }
        try {
            File f = new File(getCacheDir(), "pick.bin");
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                java.nio.file.Files.copy(in, f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            List<String> apks = new ArrayList<>();
            try (ZipFile z = new ZipFile(f)) {
                for (ZipEntry e : Collections.list(z.entries()))
                    if (e.getName().endsWith(".apk")) {
                        File out = new File(getCacheDir(), "part" + apks.size() + ".apk");
                        try (InputStream in = z.getInputStream(e)) {
                            java.nio.file.Files.copy(in, out.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        }
                        apks.add(out.getPath());
                    }
            }
            if (apks.isEmpty()) {
                File one = new File(getCacheDir(), "one.apk");
                f.renameTo(one);
                apks.add(one.getPath());
            }
            List<String> a = new ArrayList<>(Arrays.asList("-s", serial, apks.size() > 1 ? "install-multiple" : "install", "-r"));
            a.addAll(apks);
            show(adb(a.toArray(new String[0])));
        } catch (IOException e) { show(e.getMessage()); }
    }

    interface Answer { void got(String s); }

    void ask(String title, Answer a) {
        EditText e = new EditText(this);
        e.setSingleLine();
        new AlertDialog.Builder(this).setTitle(title).setView(e).setNegativeButton("Cancel", null)
                .setPositiveButton("OK", (d, w) -> a.got(e.getText().toString().trim())).show();
    }

    void confirmThen(String msg, Runnable r) {
        runOnUiThread(() -> new AlertDialog.Builder(this).setMessage(msg).setNegativeButton("Cancel", null)
                .setPositiveButton("Yes", (d, w) -> run(r)).show());
    }

    void run(Runnable r) { worker.execute(r); }

    void item(String label, Runnable action) { button(page, label, action); }

    void device(String label, Runnable action) {
        item(label, () -> {
            if (serial == null) show("Connect a phone first.");
            else run(action);
        });
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    GradientDrawable card() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(235, 20, 24, 34));
        g.setStroke(3, Color.argb(150, 255, 70, 80));
        g.setCornerRadius(32);
        return g;
    }

    TextView text(LinearLayout p, String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        p.addView(t);
        return t;
    }

    Button button(LinearLayout p, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setBackground(card());
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 20, 0, 0);
        p.addView(b, lp);
        return b;
    }
}
