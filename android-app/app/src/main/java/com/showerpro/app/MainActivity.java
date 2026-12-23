package com.showerpro.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(10, 10, 12);
    private final int panel = Color.rgb(25, 25, 29);
    private final int red = Color.rgb(230, 35, 48);
    private LinearLayout root;
    private LinearLayout content;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        showHome();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void base(String section) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(20, 18, 20, 14);
        TextView brand = text("SHOWERPRO", 23, Color.WHITE, true);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView tag = text(section.toUpperCase(), 11, red, true);
        header.addView(tag);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 8, 16, 20);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(8, 10, 8, 10);
        nav.setBackgroundColor(Color.rgb(17,17,19));
        String[] labels = {"ЛЕНТА", "ПОИСК", "СОЗДАТЬ", "ВХОД", "ПРОФИЛЬ"};
        for (String label : labels) {
            TextView item = text(label, 10, label.equals(section) ? red : Color.LTGRAY, true);
            item.setGravity(Gravity.CENTER);
            item.setPadding(4, 10, 4, 10);
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> {
                if (label.equals("ЛЕНТА")) showHome();
                else if (label.equals("ПОИСК")) showInfo("Поиск", "Здесь появится поиск авторов, клипов и игровых тем.");
                else if (label.equals("СОЗДАТЬ")) showInfo("Создать публикацию", "Загрузка видео подключается на следующем этапе.");
                else if (label.equals("ВХОД")) showInfo("Аккаунт", "Регистрация и вход будут подключены к серверу.");
                else showInfo("Профиль", "Профиль автора SHOWERPRO.");
            });
        }
        root.addView(nav);
    }

    private void addPost(String author, String caption, String topic) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 14, 14, 14);
        card.setBackground(shape(panel, 18));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = 14;
        content.addView(card, cp);

        TextView name = text(author, 15, Color.WHITE, true);
        card.addView(name);
        TextView badge = text(topic, 10, red, true);
        badge.setPadding(0, 4, 0, 10);
        card.addView(badge);

        TextView preview = text("SHOWERPRO  •  VIDEO", 19, Color.WHITE, true);
        preview.setGravity(Gravity.CENTER);
        preview.setBackground(shape(Color.rgb(55, 17, 22), 14));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, 300);
        pp.bottomMargin = 12;
        card.addView(preview, pp);

        card.addView(text(caption, 14, Color.WHITE, false));
        TextView actions = text("♡  Нравится       ◯  Комментарии       ↗  Поделиться", 12, Color.LTGRAY, false);
        actions.setPadding(0, 14, 0, 2);
        card.addView(actions);
    }

    private void showHome() {
        base("ЛЕНТА");
        TextView intro = text("ТВОЯ ИГРОВАЯ ЛЕНТА", 20, Color.WHITE, true);
        intro.setPadding(2, 8, 2, 8);
        content.addView(intro);
        TextView sub = text("Клипы • Standoff 2 • Тактики • Сообщество", 12, Color.LTGRAY, false);
        sub.setPadding(2, 0, 2, 18);
        content.addView(sub);
        addPost("@SHOWERPRO", "Добро пожаловать на SHOWERPRO. Здесь будут игровые клипы, разборы и авторские публикации.", "ЗНАКОМСТВО");
        addPost("@COMMUNITY", "Публикуй лучшие моменты, делись тактиками и находи игроков.", "СООБЩЕСТВО");
    }

    private void showInfo(String title, String message) {
        base(title.toUpperCase());
        TextView heading = text(title, 24, Color.WHITE, true);
        heading.setPadding(0, 18, 0, 12);
        content.addView(heading);
        TextView body = text(message, 15, Color.LTGRAY, false);
        content.addView(body);
        Button back = new Button(this);
        back.setText("НА ГЛАВНУЮ");
        back.setTextColor(Color.WHITE);
        back.setBackgroundTintList(android.content.res.ColorStateList.valueOf(red));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 24;
        content.addView(back, p);
        back.setOnClickListener(v -> showHome());
    }
}
