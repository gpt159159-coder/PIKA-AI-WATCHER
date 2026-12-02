package com.pika.aiwatcher;

import android.Manifest;
import android.app.Activity;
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

public class MainActivity extends Activity {
    private static final int CYAN = Color.rgb(56, 232, 255);
    private static final int GREEN = Color.rgb(99, 245, 154);
    private static final int TEXT = Color.rgb(232, 252, 255);
    private static final int MUTED = Color.rgb(134, 168, 174);
    private static final int BG = Color.rgb(7, 18, 24);
    private static final int SURFACE = Color.rgb(13, 32, 40);
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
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
        root.setPadding(24, 28, 24, 12);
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
        content.addView(card("Trạng thái hệ thống", "Sẵn sàng kết nối backend\nChưa có tài khoản đang theo dõi", CYAN));
        content.addView(text("BÀI ĐĂNG MỚI", 13, GREEN));
        content.addView(card("Chưa có dữ liệu mới", "Thêm URL tài khoản để bắt đầu giám sát.\nPIKA không giả lập dữ liệu.", CYAN));
        content.addView(text("Nền tảng hỗ trợ: TikTok • Facebook • YouTube • Instagram • X • Reddit", 12, MUTED));
    }

    private void addAccount() {
        content.addView(text("THÊM TÀI KHOẢN", 13, GREEN));
        content.addView(text("Dán URL tài khoản mạng xã hội. Nền tảng chỉ được đánh dấu hoạt động sau khi backend kiểm thử thành công.", 14, TEXT));
        EditText url = new EditText(this);
        url.setHint("https://...");
        url.setHintTextColor(MUTED);
        url.setTextColor(TEXT);
        url.setSingleLine(true);
        content.addView(url);
        Button add = navButton("KIỂM TRA VÀ THÊM", "Theo dõi");
        add.setTextColor(CYAN);
        add.setOnClickListener(v -> {
            if (url.getText().toString().trim().isEmpty()) Toast.makeText(this, "Vui lòng nhập URL", Toast.LENGTH_SHORT).show();
            else Toast.makeText(this, "Đã ghi nhận URL, chờ backend xác thực", Toast.LENGTH_SHORT).show();
        });
        content.addView(add);
        content.addView(card("Bảo mật", "Không lưu mật khẩu mạng xã hội. Token không nằm trong ứng dụng.", CYAN));
    }

    private void watchlist() {
        content.addView(text("DANH SÁCH THEO DÕI", 13, GREEN));
        content.addView(card("Chưa có tài khoản", "Danh sách sẽ xuất hiện sau khi URL được backend xác thực.", CYAN));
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
        content.addView(card("Thông báo", "Đang bật • chống thông báo trùng", CYAN));
        content.addView(card("Chu kỳ kiểm tra", "30 phút (đồng bộ với watcher.yml hiện có)", CYAN));
        content.addView(card("Kết nối API", "Chưa cấu hình endpoint backend", GREEN));
        content.addView(text("PIKA AI WATCHER v1.0.0-debug", 12, MUTED));
    }
}
