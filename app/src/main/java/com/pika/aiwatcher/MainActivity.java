package com.pika.aiwatcher;

import android.Manifest;
import android.app.Activity;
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

import java.util.LinkedHashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int CYAN = Color.rgb(56, 232, 255);
    private static final int GREEN = Color.rgb(99, 245, 154);
    private static final int TEXT = Color.rgb(232, 252, 255);
    private static final int MUTED = Color.rgb(134, 168, 174);
    private static final int BG = Color.rgb(7, 18, 24);
    private static final int SURFACE = Color.rgb(13, 32, 40);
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
        v.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        return v;
    }

    private void dashboard() {
        content.addView(text("DASHBOARD", 13, GREEN));
        addUrlInput("Dán URL tài khoản để theo dõi", "Bắt đầu theo dõi");
        content.addView(card("Trạng thái hệ thống", "Sẵn sàng kết nối backend\nChưa có tài khoản đang theo dõi", CYAN));
        content.addView(text("BÀI ĐĂNG MỚI", 13, GREEN));
        content.addView(card("Chưa có dữ liệu mới", "Thêm URL tài khoản để bắt đầu giám sát.\nPIKA không giả lập dữ liệu.", CYAN));
        content.addView(text("Nền tảng hỗ trợ: TikTok • Facebook • YouTube • Instagram • X • Reddit", 12, MUTED));
    }

    private void addAccount() {
        content.addView(text("THÊM TÀI KHOẢN", 13, GREEN));
        content.addView(text("Dán URL tài khoản mạng xã hội. Nền tảng chỉ được đánh dấu hoạt động sau khi backend kiểm thử thành công.", 14, TEXT));
        addUrlInput("https://...", "Kiểm tra và thêm");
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
        Set<String> accounts = new LinkedHashSet<>(preferences.getStringSet("accounts", new LinkedHashSet<>()));
        accounts.add(url);
        preferences.edit().putStringSet("accounts", accounts).apply();
        Toast.makeText(this, "Đã thêm vào danh sách theo dõi", Toast.LENGTH_SHORT).show();
        if (apiClient.isConfigured()) {
            apiClient.addAccount(url, (ok, message) -> runOnUiThread(() ->
                    Toast.makeText(this, ok ? "Đã gửi URL lên backend" : "Đã lưu cục bộ; backend chưa nhận: " + message, Toast.LENGTH_LONG).show()));
        }
        showShell("Theo dõi");
    }

    private void watchlist() {
        content.addView(text("DANH SÁCH THEO DÕI", 13, GREEN));
        Set<String> accounts = preferences.getStringSet("accounts", new LinkedHashSet<>());
        if (accounts.isEmpty()) {
            content.addView(card("Chưa có tài khoản", "Dán URL ở Dashboard để bắt đầu theo dõi.", CYAN));
        } else {
            for (String account : accounts) {
                content.addView(card("Đang chờ xác thực backend", account + "\nNền tảng: chưa xác định", CYAN));
            }
        }
        content.addView(text("Bộ lọc từ khóa và bật/tắt theo tài khoản sẽ hoạt động khi API đã kết nối.", 13, MUTED));
    }

    private void ai() {
        content.addView(text("PHÂN TÍCH AI", 13, GREEN));
        content.addView(card("Tóm tắt nội dung", "Chưa có bài đăng để phân tích.", CYAN));
        content.addView(card("Bộ lọc từ khóa", "Chưa thiết lập từ khóa.", GREEN));
        content.addView(text("AI chỉ phân tích dữ liệu đã được backend thu thập hợp lệ.", 13, MUTED));
    }

    private void settings() {
        content.addView(text("CÀI ĐẶT", 13, GREEN));
        content.addView(text("KẾT NỐI BACKEND", 13, GREEN));
        EditText backend = new EditText(this);
        backend.setHint("https://backend-cua-ban.example.com");
        backend.setText(preferences.getString("backend_url", ""));
        backend.setHintTextColor(MUTED);
        backend.setTextColor(TEXT);
        backend.setSingleLine(true);
        content.addView(backend);
        EditText apiKey = new EditText(this);
        apiKey.setHint("API key");
        apiKey.setText(preferences.getString("api_key", ""));
        apiKey.setHintTextColor(MUTED);
        apiKey.setTextColor(TEXT);
        apiKey.setSingleLine(true);
        apiKey.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        content.addView(apiKey);
        Button save = navButton("LƯU KẾT NỐI", "Cài đặt");
        save.setTextColor(CYAN);
        save.setOnClickListener(v -> {
            String url = backend.getText().toString().trim();
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                Toast.makeText(this, "Endpoint phải bắt đầu bằng http:// hoặc https://", Toast.LENGTH_SHORT).show();
                return;
            }
            preferences.edit().putString("backend_url", url).putString("api_key", apiKey.getText().toString()).apply();
            Toast.makeText(this, "Đã lưu cấu hình backend", Toast.LENGTH_SHORT).show();
        });
        content.addView(save);
        content.addView(card("Thông báo", "Đang bật • chống thông báo trùng", CYAN));
        content.addView(card("Chu kỳ kiểm tra", "30 phút (đồng bộ với watcher.yml hiện có)", CYAN));
        content.addView(card("Kết nối API", apiClient.isConfigured() ? "Đã cấu hình endpoint" : "Chưa cấu hình endpoint backend", GREEN));
        content.addView(text("PIKA AI WATCHER v1.0.0-debug", 12, MUTED));
    }
}
