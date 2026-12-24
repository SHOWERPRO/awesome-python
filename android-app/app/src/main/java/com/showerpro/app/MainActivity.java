package com.showerpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends Activity {\n    private static class ViewLine extends android.view.View { ViewLine(Activity a) { super(a); } }
    private final int bg = Color.rgb(10,10,12), panel = Color.rgb(25,25,29), red = Color.rgb(230,35,48);
    private LinearLayout root, content;
    private SharedPreferences prefs;
    private final ArrayList<Post> posts = new ArrayList<>();
    private final Set<String> followedAuthors = new HashSet<>();
    private final ArrayList<String> notifications = new ArrayList<>();
    private String profileName = "SHOWERPRO";
    private String section = "ЛЕНТА";
    private Uri pendingVideoUri;

    static class Post {
        String author, caption, topic, mediaUri;
        boolean liked;
        int comments;
        final ArrayList<String> commentTexts = new ArrayList<>();
        Post(String a, String c, String t, boolean l, int n) { author=a; caption=c; topic=t; liked=l; comments=n; mediaUri=null; }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("showerpro_local", MODE_PRIVATE);
        profileName = prefs.getString("profile_name", "SHOWERPRO");
        followedAuthors.addAll(prefs.getStringSet("followed_authors", new HashSet<>()));
        String savedActivity=prefs.getString("activity_log",""); if(!savedActivity.isEmpty()) for(String line:savedActivity.split("\\n")) notifications.add(line);
        loadPosts();
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        showHome();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private void button(LinearLayout parent, String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(red));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin=12;
        parent.addView(b,p); b.setOnClickListener(v -> action.run());
    }
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private void base(String active) {
        section = active;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setPadding(0, dp(4), 0, 0);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(12), dp(20), dp(12));
        TextView brand = text("SHOWERPRO", 22, Color.WHITE, true);
        brand.setLetterSpacing(0.035f);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView activeTag = text(active, 10, red, true);
        activeTag.setPadding(dp(10), dp(7), dp(10), dp(7));
        activeTag.setBackground(shape(Color.rgb(48,18,24), dp(20)));
        header.addView(activeTag);
        root.addView(header);

        ViewLine divider = new ViewLine(this);
        divider.setBackgroundColor(Color.rgb(39,39,44));
        root.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(18), dp(16), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        nav.setBackgroundColor(Color.rgb(18,18,21));
        String[] labels={"ЛЕНТА","ПОИСК","СОЗДАТЬ","ПРОФИЛЬ"};
        String[] symbols={"⌂","⌕","+","◉"};
        for(int i=0;i<labels.length;i++) {
            final String label=labels[i];
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            boolean selected=label.equals(active);
            TextView glyph=text(symbols[i],20,selected?red:Color.LTGRAY,true);
            TextView caption=text(label,9,selected?red:Color.LTGRAY,true);
            item.addView(glyph);
            item.addView(caption);
            item.setPadding(dp(4),dp(5),dp(4),dp(5));
            nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
            item.setOnClickListener(v -> {
                if(label.equals("ЛЕНТА")) showHome();
                else if(label.equals("ПОИСК")) showSearch();
                else if(label.equals("СОЗДАТЬ")) showCreate();
                else showProfile();
            });
        }
        root.addView(nav);
    }
    private void loadPosts() {
        posts.clear();
        String raw=prefs.getString("posts","");
        try {
            if(raw.isEmpty()) throw new Exception();
            JSONArray arr=new JSONArray(raw);
            for(int i=0;i<arr.length();i++){ JSONObject o=arr.getJSONObject(i); Post post=new Post(o.optString("author"),o.optString("caption"),o.optString("topic"),o.optBoolean("liked"),o.optInt("comments")); JSONArray savedComments=o.optJSONArray("commentTexts"); if(savedComments!=null){for(int j=0;j<savedComments.length();j++) post.commentTexts.add(savedComments.optString(j)); post.comments=post.commentTexts.size();} post.mediaUri=o.optString("mediaUri",null); posts.add(post); }
        } catch(Exception e) {
            posts.add(new Post("@SHOWERPRO","Добро пожаловать на SHOWERPRO. Здесь будут игровые клипы, разборы и авторские публикации.","ЗНАКОМСТВО",false,0));
            posts.add(new Post("@COMMUNITY","Публикуй лучшие моменты, делись тактиками и находи игроков.","СООБЩЕСТВО",false,0));
            savePosts();
        }
    }
    private String joinLines(ArrayList<String> values) { StringBuilder b=new StringBuilder(); for(String value:values){ if(b.length()>0)b.append('\n'); b.append(value); } return b.toString(); }
    private void addNotification(String value) { notifications.add(value); prefs.edit().putString("activity_log",joinLines(notifications)).apply(); }
    private void savePosts() {
        JSONArray arr=new JSONArray();
        try { for(Post p:posts){ JSONObject o=new JSONObject(); o.put("author",p.author); o.put("caption",p.caption); o.put("topic",p.topic); o.put("liked",p.liked); o.put("comments",p.comments); JSONArray savedComments=new JSONArray(); for(String comment:p.commentTexts) savedComments.put(comment); o.put("commentTexts",savedComments); if(p.mediaUri!=null)o.put("mediaUri",p.mediaUri); arr.put(o); } } catch(Exception ignored) {}
        prefs.edit().putString("posts",arr.toString()).apply();
    }
    private void addPostCard(Post post) {
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15),dp(15),dp(15),dp(12));
        card.setBackground(shape(panel,dp(18)));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.bottomMargin=dp(13);
        content.addView(card,cp);

        LinearLayout authorRow=new LinearLayout(this);
        authorRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView avatar=text(post.author.replace("@","").substring(0,1).toUpperCase(),15,Color.WHITE,true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(shape(Color.rgb(91,22,32),dp(24)));
        authorRow.addView(avatar,new LinearLayout.LayoutParams(dp(38),dp(38)));
        LinearLayout authorInfo=new LinearLayout(this);
        authorInfo.setOrientation(LinearLayout.VERTICAL);
        authorInfo.setPadding(dp(10),0,0,0);
        authorInfo.addView(text(post.author,14,Color.WHITE,true));
        authorInfo.addView(text("Участник SHOWERPRO",10,Color.rgb(155,155,163),false));
        authorRow.addView(authorInfo,new LinearLayout.LayoutParams(0,-2,1));
        if(!post.author.equals("@"+profileName) && !post.author.equals("@SHOWERPRO") && !post.author.equals("@COMMUNITY")) {
            TextView follow=text(followedAuthors.contains(post.author)?"Вы подписаны":"+ Подписаться",11,red,true);
            follow.setPadding(dp(10),dp(8),dp(10),dp(8));
            follow.setBackground(shape(Color.rgb(49,19,25),dp(18)));
            authorRow.addView(follow);
            follow.setOnClickListener(v->{if(followedAuthors.contains(post.author)){followedAuthors.remove(post.author);addNotification("Вы отписались от "+post.author);}else{followedAuthors.add(post.author);addNotification("Вы подписались на "+post.author);}prefs.edit().putStringSet("followed_authors",new HashSet<>(followedAuthors)).apply();showHome();});
        }
        card.addView(authorRow);

        TextView topic=text(post.topic.toUpperCase(),10,red,true);
        topic.setPadding(0,dp(12),0,dp(9));
        card.addView(topic);

        TextView preview=text(post.mediaUri!=null && !post.mediaUri.isEmpty()?"▶  ВИДЕОПУБЛИКАЦИЯ":"SHOWERPRO  •  ПУБЛИКАЦИЯ",16,Color.WHITE,true);
        preview.setGravity(Gravity.CENTER);
        preview.setLetterSpacing(0.025f);
        preview.setBackground(shape(Color.rgb(65,18,27),dp(14)));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(112));
        pp.bottomMargin=dp(12);
        card.addView(preview,pp);

        TextView body=text(post.caption,15,Color.rgb(238,238,241),false);
        body.setLineSpacing(dp(2),1.0f);
        card.addView(body);
        if(post.mediaUri!=null && !post.mediaUri.isEmpty()) {
            TextView play=text("Смотреть видео  →",12,red,true);
            play.setPadding(0,dp(10),0,dp(2));
            card.addView(play);
            play.setOnClickListener(v->{VideoView player=new VideoView(this); player.setVideoURI(Uri.parse(post.mediaUri)); new AlertDialog.Builder(this).setTitle("Видео публикации").setView(player).setNegativeButton("Закрыть",(d,w)->player.stopPlayback()).show(); player.start();});
        }

        LinearLayout actions=new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0,dp(10),0,0);
        TextView like=text((post.liked?"♥":"♡")+"  "+(post.liked?"Нравится":"Нравится"),13,post.liked?red:Color.LTGRAY,true);
        TextView comments=text("Комментарий  ·  "+post.commentTexts.size(),13,Color.LTGRAY,false);
        actions.addView(like,new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(comments);
        card.addView(actions);
        like.setOnClickListener(v->{post.liked=!post.liked;savePosts();showHome();});
        comments.setOnClickListener(v->{EditText input=new EditText(this); input.setHint("Напиши комментарий"); input.setTextColor(Color.WHITE); input.setHintTextColor(Color.GRAY); StringBuilder history=new StringBuilder(); for(String saved:post.commentTexts) history.append("• ").append(saved).append("\\n"); if(history.length()==0) history.append("Пока нет комментариев."); new AlertDialog.Builder(this).setTitle("Комментарии").setMessage(history.toString()).setView(input).setNegativeButton("Закрыть",null).setPositiveButton("Отправить",(d,w)->{String value=input.getText().toString().trim(); if(!value.isEmpty()){post.commentTexts.add("@"+profileName+": "+value); post.comments=post.commentTexts.size(); savePosts(); showHome();}}).show();});

        TextView report=text("⋯  Пожаловаться",10,Color.rgb(135,135,143),false);
        report.setPadding(0,dp(12),0,0);
        card.addView(report);
        report.setOnClickListener(v->{String[] reasons={"Спам","Оскорбления","Неподходящий контент","Другое"}; new AlertDialog.Builder(this).setTitle("Причина жалобы").setItems(reasons,(dialog,which)->{addNotification("Жалоба сохранена: "+post.author+" — "+reasons[which]);new AlertDialog.Builder(this).setMessage("Жалоба сохранена на этом устройстве. Она не отправлена модераторам: онлайн-сервис ещё не подключён.").setPositiveButton("ОК",null).show();}).show();});
    }
    private void showHome() {
        base("ЛЕНТА");
        TextView eyebrow=text("ИГРОВОЕ СООБЩЕСТВО",10,red,true);
        eyebrow.setLetterSpacing(0.12f);
        content.addView(eyebrow);
        TextView title=text("Твоя игровая лента",27,Color.WHITE,true);
        title.setPadding(0,dp(5),0,dp(4));
        content.addView(title);
        TextView sub=text("Клипы, Standoff 2, тактики и игроки — всё в одном месте.",13,Color.rgb(165,165,174),false);
        sub.setPadding(0,0,0,dp(18));
        content.addView(sub);

        LinearLayout quick=new LinearLayout(this);
        quick.setGravity(Gravity.CENTER_VERTICAL);
        quick.setPadding(dp(14),dp(12),dp(14),dp(12));
        quick.setBackground(shape(Color.rgb(42,17,23),dp(14)));
        TextView prompt=text("Есть чем поделиться?",13,Color.WHITE,true);
        quick.addView(prompt,new LinearLayout.LayoutParams(0,-2,1));
        TextView create=text("+  Создать",12,Color.WHITE,true);
        create.setPadding(dp(12),dp(9),dp(12),dp(9));
        create.setBackground(shape(red,dp(20)));
        quick.addView(create);
        LinearLayout.LayoutParams qlp=new LinearLayout.LayoutParams(-1,-2);
        qlp.bottomMargin=dp(20);
        content.addView(quick,qlp);
        quick.setOnClickListener(v->showCreate());

        TextView feedLabel=text("СВЕЖИЕ ПУБЛИКАЦИИ",10,Color.rgb(150,150,158),true);
        feedLabel.setLetterSpacing(0.10f);
        feedLabel.setPadding(0,0,0,dp(12));
        content.addView(feedLabel);
        for(int i=posts.size()-1;i>=0;i--) addPostCard(posts.get(i));
        if(posts.isEmpty()) {
            TextView empty=text("Пока здесь тихо. Создай первую публикацию и открой ленту для сообщества.",14,Color.LTGRAY,false);
            empty.setPadding(dp(16),dp(24),dp(16),dp(24));
            empty.setBackground(shape(panel,dp(16)));
            content.addView(empty);
        }
    }
    private void showSearch() {
        base("ПОИСК"); content.addView(text("ПОИСК ПУБЛИКАЦИЙ",21,Color.WHITE,true));
        EditText query=new EditText(this); query.setSingleLine(true); query.setHint("Автор, тема или текст"); query.setTextColor(Color.WHITE); query.setHintTextColor(Color.GRAY);
        query.setBackground(shape(panel,12)); query.setPadding(14,10,14,10); LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,-2); qp.topMargin=14; qp.bottomMargin=16; content.addView(query,qp);
        LinearLayout results=new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); content.addView(results);
        Runnable filter=()->{results.removeAllViews(); String q=query.getText().toString().toLowerCase(); int count=0;
            for(int i=posts.size()-1;i>=0;i--){Post p=posts.get(i); if((p.caption+" "+p.author+" "+p.topic).toLowerCase().contains(q)){TextView row=text(p.author+"  •  "+p.topic+"\n"+p.caption,14,Color.WHITE,false); row.setPadding(12,14,12,14); row.setBackground(shape(panel,12)); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=8; results.addView(row,rp); count++;}}
            if(count==0) results.addView(text("Ничего не найдено.",14,Color.LTGRAY,false)); };
        query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){filter.run();} public void afterTextChanged(Editable e){}});
        filter.run();
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==41 && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            pendingVideoUri=data.getData();
            try { getContentResolver().takePersistableUriPermission(pendingVideoUri,data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION)); } catch(Exception ignored) {}
            showCreate();
        }
    }
    private void showCreate() {
        base("СОЗДАТЬ"); content.addView(text("НОВАЯ ПУБЛИКАЦИЯ",22,Color.WHITE,true));
        EditText caption=new EditText(this); caption.setHint("О чём хочешь рассказать?"); caption.setTextColor(Color.WHITE); caption.setHintTextColor(Color.GRAY); caption.setMinLines(4); caption.setGravity(Gravity.TOP);
        caption.setBackground(shape(panel,12)); caption.setPadding(14,14,14,14); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=16; content.addView(caption,p);
        button(content,"ВЫБРАТЬ ВИДЕО",()->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT); pick.addCategory(Intent.CATEGORY_OPENABLE); pick.setType("video/*"); pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION); startActivityForResult(pick,41);});
        if(pendingVideoUri!=null) content.addView(text("Видео выбрано: "+pendingVideoUri.getLastPathSegment(),12,Color.LTGRAY,false));
        button(content,"ОПУБЛИКОВАТЬ",()->{String value=caption.getText().toString().trim(); if(value.isEmpty() && pendingVideoUri==null){caption.setError("Добавь текст или выбери видео");return;} Post post=new Post("@"+profileName,value,"ПУБЛИКАЦИЯ",false,0); post.mediaUri=pendingVideoUri==null?null:pendingVideoUri.toString(); posts.add(post); pendingVideoUri=null; savePosts();showHome();});
        TextView note=text("Видео можно прикрепить и смотреть локально на этом устройстве. Онлайн-загрузка и синхронизация пока не подключены.",12,Color.LTGRAY,false); note.setPadding(0,14,0,0); content.addView(note);
    }
    private void showProfile() {
        base("ПРОФИЛЬ"); content.addView(text("@"+profileName,24,Color.WHITE,true));
        content.addView(text("Подписок: "+followedAuthors.size()+" • Публикаций: "+posts.size(),13,Color.LTGRAY,false));
        button(content,"УВЕДОМЛЕНИЯ",()->{base("УВЕДОМЛЕНИЯ");content.addView(text("АКТИВНОСТЬ",20,Color.WHITE,true)); if(notifications.isEmpty())content.addView(text("Пока уведомлений нет.",13,Color.LTGRAY,false)); else for(int i=notifications.size()-1;i>=0;i--)content.addView(text("• "+notifications.get(i),13,Color.WHITE,false));});
        content.addView(text("Локальный профиль • "+posts.size()+" публикаций в ленте",13,Color.LTGRAY,false));
        button(content,"ИЗМЕНИТЬ ИМЯ",()->{EditText input=new EditText(this); input.setSingleLine(true); input.setText(profileName); new AlertDialog.Builder(this).setTitle("Имя профиля").setView(input).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{String n=input.getText().toString().trim().replace("@",""); if(!n.isEmpty()){profileName=n; prefs.edit().putString("profile_name",n).apply();showProfile();}}).show();});
        button(content,"МОИ ПОДПИСКИ",()->{base("МОИ ПОДПИСКИ"); if(followedAuthors.isEmpty())content.addView(text("Вы пока ни на кого не подписаны.",13,Color.LTGRAY,false)); else for(String author:followedAuthors)content.addView(text(author,15,Color.WHITE,true));});
        button(content,"МОИ ПУБЛИКАЦИИ",()->{base("МОИ ПУБЛИКАЦИИ"); for(int i=posts.size()-1;i>=0;i--) if(posts.get(i).author.equals("@"+profileName)) addPostCard(posts.get(i));});
        TextView note=text("Профиль пока хранится только на этом устройстве. Для входа с других устройств понадобится серверная авторизация.",12,Color.LTGRAY,false); note.setPadding(0,18,0,0); content.addView(note);
    }
}
