package com.pika.aiwatcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int CYAN = Color.rgb(56, 232, 255);
    private static final int GREEN = Color.rgb(99, 245, 154);
    private static final int TEXT = Color.rgb(232, 252, 255);
    private static final int MUTED = Color.rgb(134, 168, 174);
    private static final int BG = Color.rgb(7, 18, 24);
    private static final int SURFACE = Color.rgb(13, 32, 40);
    private static final int CREATE_DOCUMENT = 2001;
    private LinearLayout content;
    private SharedPreferences preferences;
    private ApiClient apiClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
        preferences = getSharedPreferences("pika_watcher", MODE_PRIVATE);
        apiClient = new ApiClient(this);
        migrateOldAccounts();
        showShell("Tổng quan");
    }

    private TextView text(String value, float size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setPadding(0, 8, 0, 8);
        return v;
    }

    private Button navButton(String label, final String screen) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setOnClickListener(v -> showShell(screen));
        return b;
    }

    private void showShell(String screen) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 56, 24, 12);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        TextView brand = text("PIKA AI WATCHER", 22, CYAN);
        brand.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(brand);
        header.addView(text("Giám sát nội dung thông minh • bảo mật trước tiên", 12, MUTED));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 20, 0, 20);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(SURFACE);
        String[][] items = {{"⌂", "Tổng quan"}, {"＋", "Thêm"}, {"◉", "Theo dõi"}, {"✦", "AI"}, {"⚙", "Cài đặt"}};
        for (String[] item : items) nav.addView(navButton(item[0] + "\n" + item[1], item[1]), new LinearLayout.LayoutParams(0, 64, 1));
        root.addView(nav);
        setContentView(root);

        switch (screen) {
            case "Thêm": addAccount(); break;
            case "Theo dõi": watchlist(); break;
            case "AI": ai(); break;
            case "Cài đặt": settings(); break;
            default: dashboard();
        }
    }

    private TextView card(String title, String body, int accent) {
        TextView v = text(title + "\n" + body, 15, TEXT);
        v.setBackgroundColor(SURFACE);
        v.setPadding(20, 18, 20, 18);
        return v;
    }

    private void dashboard() {
        JSONArray accounts = loadAccounts();
        content.addView(text("DASHBOARD", 13, GREEN));
        addUrlInput("Dán URL tài khoản để theo dõi", "Bắt đầu theo dõi");
        content.addView(card("Tài khoản cục bộ", accounts.length() + " URL đang lưu trên điện thoại", CYAN));
        content.addView(card("Chế độ GitHub-only", "Xuất accounts.json rồi đồng bộ thủ công lên GitHub Actions.\nKhông giả lập kết quả khi chưa có dữ liệu thật.", GREEN));
        content.addView(text("Nền tảng hỗ trợ: TikTok • Facebook • YouTube • Instagram • X • Reddit", 12, MUTED));
    }

    private void addAccount() {
        content.addView(text("THÊM TÀI KHOẢN", 13, GREEN));
        content.addView(text("Dán URL tài khoản mạng xã hội. URL sẽ được lưu cục bộ và chờ kiểm tra thật trên GitHub Actions.", 14, TEXT));
        addUrlInput("https://...", "Thêm URL");
        content.addView(card("Bảo mật", "Không lưu mật khẩu mạng xã hội. Token không nằm trong ứng dụng.", CYAN));
    }

    private void addUrlInput(String hint, String actionLabel) {
        EditText url = new EditText(this);
        url.setHint(hint);
        url.setHintTextColor(MUTED);
        url.setTextColor(TEXT);
        url.setSingleLine(true);
        url.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        content.addView(url);
        Button add = navButton(actionLabel, "Theo dõi");
        add.setTextColor(CYAN);
        add.setOnClickListener(v -> saveAccount(url.getText().toString()));
        content.addView(add);
    }

    private void saveAccount(String rawUrl) {
        String url = rawUrl.trim();
        if (!(url.startsWith("https://") || url.startsWith("http://"))) {
            Toast.makeText(this, "URL phải bắt đầu bằng http:// hoặc https://", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONArray accounts = loadAccounts();
        for (int i = 0; i < accounts.length(); i++) {
            if (url.equals(getString(accounts.optJSONObject(i), "url"))) {
                Toast.makeText(this, "URL này đã có trong danh sách", Toast.LENGTH_SHORT).show();
                showShell("Theo dõi");
                return;
            }
        }
        JSONObject account = new JSONObject();
        try {
            account.put("url", url);
            account.put("enabled", true);
            account.put("platform", detectPlatform(url));
            account.put("status", "pending");
            account.put("status_message", "Chưa có kết quả kiểm tra thật");
            account.put("last_checked_at", "");
            accounts.put(account);
            saveAccounts(accounts);
        } catch (JSONException e) {
            Toast.makeText(this, "Không thể lưu URL", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Đã lưu URL cục bộ", Toast.LENGTH_SHORT).show();
        if (apiClient.isConfigured()) {
            apiClient.addAccount(url, (ok, message) -> runOnUiThread(() ->
                    Toast.makeText(this, ok ? "Đã gửi URL lên backend" : "Đã lưu cục bộ; backend chưa nhận", Toast.LENGTH_LONG).show()));
        }
        showShell("Theo dõi");
    }

    private void watchlist() {
        JSONArray accounts = loadAccounts();
        content.addView(text("DANH SÁCH THEO DÕI", 13, GREEN));
        Button export = navButton("XUẤT accounts.json", "Theo dõi");
        export.setTextColor(CYAN);
        export.setOnClickListener(v -> exportAccounts());
        content.addView(export);
        if (accounts.length() == 0) {
            content.addView(card("Chưa có tài khoản", "Dán URL ở Dashboard để bắt đầu theo dõi.", CYAN));
        } else {
            for (int i = 0; i < accounts.length(); i++) addAccountCard(accounts.optJSONObject(i), i);
        }
        content.addView(text("Sau khi xuất, đưa accounts.json vào repository để GitHub Actions kiểm tra định kỳ.", 13, MUTED));
    }

    private void addAccountCard(JSONObject account, int index) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20, 16, 20, 12);
        box.setBackgroundColor(SURFACE);
        String url = getString(account, "url");
        String status = getString(account, "status");
        String last = getString(account, "last_checked_at");
        if (last.isEmpty()) last = "Chưa kiểm tra thật";
        String enabled = account.optBoolean("enabled", true) ? "Đang bật" : "Đã tắt";
        box.addView(text(url, 15, TEXT));
        box.addView(text("Nền tảng: " + getString(account, "platform") + "\nTrạng thái: " + status + " • " + enabled + "\nLần kiểm tra gần nhất: " + last, 13, MUTED));
        LinearLayout actions = new LinearLayout(this);
        Button edit = navButton("Sửa", "Theo dõi");
        edit.setTextColor(CYAN);
        edit.setOnClickListener(v -> editAccount(index));
        Button toggle = navButton(account.optBoolean("enabled", true) ? "Tắt" : "Bật", "Theo dõi");
        toggle.setTextColor(GREEN);
        toggle.setOnClickListener(v -> toggleAccount(index));
        Button delete = navButton("Xóa", "Theo dõi");
        delete.setTextColor(Color.rgb(255, 120, 120));
        delete.setOnClickListener(v -> deleteAccount(index));
        actions.addView(edit, new LinearLayout.LayoutParams(0, 52, 1));
        actions.addView(toggle, new LinearLayout.LayoutParams(0, 52, 1));
        actions.addView(delete, new LinearLayout.LayoutParams(0, 52, 1));
        box.addView(actions);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, 12);
        content.addView(box, params);
    }

    private void editAccount(int index) {
        JSONArray accounts = loadAccounts();
        JSONObject account = accounts.optJSONObject(index);
        if (account == null) return;
        EditText input = new EditText(this);
        input.setText(getString(account, "url"));
        input.setTextColor(TEXT);
        input.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("Sửa URL theo dõi").setView(input)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String url = input.getText().toString().trim();
                    if (!url.startsWith("https://") && !url.startsWith("http://")) {
                        Toast.makeText(this, "URL không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        account.put("url", url);
                        account.put("platform", detectPlatform(url));
                        account.put("status", "pending");
                        account.put("status_message", "URL đã sửa; chờ kiểm tra thật");
                        account.put("last_checked_at", "");
                        saveAccounts(accounts);
                        showShell("Theo dõi");
                    } catch (JSONException e) { Toast.makeText(this, "Không thể sửa URL", Toast.LENGTH_SHORT).show(); }
                }).show();
    }

    private void toggleAccount(int index) {
        JSONArray accounts = loadAccounts();
        JSONObject account = accounts.optJSONObject(index);
        if (account == null) return;
        try { account.put("enabled", !account.optBoolean("enabled", true)); saveAccounts(accounts); showShell("Theo dõi"); }
        catch (JSONException ignored) { }
    }

    private void deleteAccount(int index) {
        new AlertDialog.Builder(this).setTitle("Xóa URL?").setMessage("URL sẽ bị xóa khỏi bộ nhớ cục bộ.")
                .setNegativeButton("Hủy", null).setPositiveButton("Xóa", (dialog, which) -> {
                    JSONArray accounts = loadAccounts();
                    JSONArray result = new JSONArray();
                    for (int i = 0; i < accounts.length(); i++) if (i != index) result.put(accounts.optJSONObject(i));
                    saveAccounts(result);
                    showShell("Theo dõi");
                }).show();
    }

    private void exportAccounts() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "accounts.json");
        startActivityForResult(intent, CREATE_DOCUMENT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CREATE_DOCUMENT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                out.write(exportJson().getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, "Đã xuất accounts.json", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Không thể xuất file", Toast.LENGTH_LONG).show(); }
        }
    }

    private String exportJson() {
        JSONObject root = new JSONObject();
        try {
            root.put("accounts", loadAccounts());
            JSONObject settings = new JSONObject();
            settings.put("check_interval_minutes", 30);
            settings.put("notifications", true);
            settings.put("ai_summary", true);
            settings.put("avoid_duplicates", true);
            root.put("settings", settings);
        } catch (JSONException ignored) { }
        return root.toString() + "\n";
    }

    private JSONArray loadAccounts() {
        String raw = preferences.getString("accounts_json", "");
        if (!raw.isEmpty()) try { return new JSONArray(raw); } catch (JSONException ignored) { }
        Set<String> old = preferences.getStringSet("accounts", new LinkedHashSet<>());
        JSONArray migrated = new JSONArray();
        for (String url : old) {
            JSONObject a = new JSONObject();
            try { a.put("url", url); a.put("enabled", true); a.put("platform", detectPlatform(url)); a.put("status", "pending"); a.put("status_message", "Chưa có kết quả kiểm tra thật"); a.put("last_checked_at", ""); migrated.put(a); } catch (JSONException ignored) { }
        }
        if (migrated.length() > 0) saveAccounts(migrated);
        return migrated;
    }

    private void saveAccounts(JSONArray accounts) { preferences.edit().putString("accounts_json", accounts.toString()).apply(); }
    private String getString(JSONObject o, String key) { return o == null ? "" : o.optString(key, ""); }

    private String detectPlatform(String url) {
        String s = url.toLowerCase();
        if (s.contains("tiktok.com")) return "TikTok";
        if (s.contains("facebook.com") || s.contains("fb.watch")) return "Facebook";
        if (s.contains("youtube.com") || s.contains("youtu.be")) return "YouTube";
        if (s.contains("instagram.com")) return "Instagram";
        if (s.contains("twitter.com") || s.contains("x.com")) return "X";
        if (s.contains("reddit.com") || s.contains("redd.it")) return "Reddit";
        return "Chưa xác định";
    }

    private void ai() {
        content.addView(text("PHÂN TÍCH AI", 13, GREEN));
        content.addView(card("Tóm tắt nội dung", "Chưa có bài đăng thật để phân tích.", CYAN));
        content.addView(card("Bộ lọc từ khóa", "Chưa thiết lập từ khóa.", GREEN));
        content.addView(text("AI chỉ phân tích dữ liệu đã được GitHub Actions hoặc backend thu thập hợp lệ.", 13, MUTED));
    }

    private void settings() {
        content.addView(text("CÀI ĐẶT", 13, GREEN));
        content.addView(card("GitHub-only V1", "Xuất accounts.json và đồng bộ thủ công lên GitHub. GitHub Actions kiểm tra theo lịch.", CYAN));
        content.addView(text("KẾT NỐI BACKEND (TÙY CHỌN)", 13, GREEN));
        EditText backend = new EditText(this);
        backend.setHint("HTTPS backend tùy chọn");
        backend.setText(preferences.getString("backend_url", ""));
        backend.setHintTextColor(MUTED); backend.setTextColor(TEXT); backend.setSingleLine(true);
        content.addView(backend);
        EditText apiKey = new EditText(this);
        apiKey.setHint("API key tùy chọn");
        apiKey.setText(preferences.getString("api_key", ""));
        apiKey.setHintTextColor(MUTED); apiKey.setTextColor(TEXT); apiKey.setSingleLine(true);
        apiKey.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        content.addView(apiKey);
        Button save = navButton("LƯU KẾT NỐI", "Cài đặt");
        save.setTextColor(CYAN);
        save.setOnClickListener(v -> {
            String url = backend.getText().toString().trim();
            if (!url.isEmpty() && !url.startsWith("https://") && !url.startsWith("http://")) { Toast.makeText(this, "Endpoint không hợp lệ", Toast.LENGTH_SHORT).show(); return; }
            preferences.edit().putString("backend_url", url).putString("api_key", apiKey.getText().toString()).apply();
            Toast.makeText(this, "Đã lưu cấu hình tùy chọn", Toast.LENGTH_SHORT).show();
        });
        content.addView(save);
        content.addView(card("Trạng thái", apiClient.isConfigured() ? "Đã cấu hình backend tùy chọn" : "Đang dùng GitHub-only V1", GREEN));
        content.addView(text("PIKA AI WATCHER v1.0.0-debug", 12, MUTED));
    }

    private void migrateOldAccounts() { loadAccounts(); }
}
