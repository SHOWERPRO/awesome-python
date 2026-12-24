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

public class MainActivity extends Activity {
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
    private void base(String active) {
        section = active;
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(bg); setContentView(root);
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(20,18,20,14);
        header.addView(text("SHOWERPRO",23,Color.WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        header.addView(text(active,11,red,true)); root.addView(header);
        ScrollView scroll = new ScrollView(this); content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(16,8,16,20);
        scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav = new LinearLayout(this); nav.setPadding(5,8,5,8); nav.setBackgroundColor(Color.rgb(17,17,19));
        String[] labels={"ЛЕНТА","ПОИСК","СОЗДАТЬ","ПРОФИЛЬ"};
        for(String label:labels) {
            TextView item=text(label,10,label.equals(active)?red:Color.LTGRAY,true); item.setGravity(Gravity.CENTER); item.setPadding(3,12,3,12);
            nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
            item.setOnClickListener(v -> { if(label.equals("ЛЕНТА")) showHome(); else if(label.equals("ПОИСК")) showSearch(); else if(label.equals("СОЗДАТЬ")) showCreate(); else showProfile(); });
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
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(14,14,14,14); card.setBackground(shape(panel,18));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=14; content.addView(card,cp);
        LinearLayout authorRow=new LinearLayout(this); authorRow.setGravity(Gravity.CENTER_VERTICAL);
        authorRow.addView(text(post.author,15,Color.WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        if(!post.author.equals("@"+profileName) && !post.author.equals("@SHOWERPRO") && !post.author.equals("@COMMUNITY")) {
            TextView follow=text(followedAuthors.contains(post.author)?"Вы подписаны":"Подписаться",11,red,true);
            authorRow.addView(follow); follow.setOnClickListener(v->{if(followedAuthors.contains(post.author)){followedAuthors.remove(post.author);addNotification("Вы отписались от "+post.author);}else{followedAuthors.add(post.author);addNotification("Вы подписались на "+post.author);}prefs.edit().putStringSet("followed_authors",new HashSet<>(followedAuthors)).apply();showHome();});
        }
        card.addView(authorRow);
        TextView topic=text(post.topic,10,red,true); topic.setPadding(0,4,0,10); card.addView(topic);
        TextView preview=text("SHOWERPRO  •  ПУБЛИКАЦИЯ",17,Color.WHITE,true); preview.setGravity(Gravity.CENTER); preview.setBackground(shape(Color.rgb(55,17,22),14));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,150); pp.bottomMargin=12; card.addView(preview,pp);
        card.addView(text(post.caption,14,Color.WHITE,false));
        if(post.mediaUri!=null && !post.mediaUri.isEmpty()) button(card,"СМОТРЕТЬ ВИДЕО",()->{VideoView player=new VideoView(this); player.setVideoURI(Uri.parse(post.mediaUri)); new AlertDialog.Builder(this).setTitle("Видео публикации").setView(player).setNegativeButton("Закрыть",(d,w)->player.stopPlayback()).show(); player.start();});
        LinearLayout actions=new LinearLayout(this); actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView like=text((post.liked?"♥":"♡")+"  "+(post.liked?"Нравится":"Лайк"),13,post.liked?red:Color.LTGRAY,true);
        TextView comments=text("Комментарии ("+post.commentTexts.size()+")",13,Color.LTGRAY,false);
        actions.addView(like,new LinearLayout.LayoutParams(0,-2,1)); actions.addView(comments);
        like.setPadding(0,14,0,2); comments.setPadding(8,14,0,2); card.addView(actions);
        TextView report=text("Пожаловаться на публикацию",10,Color.GRAY,false); report.setPadding(0,12,0,0); card.addView(report);
        report.setOnClickListener(v->{String[] reasons={"Спам","Оскорбления","Неподходящий контент","Другое"}; new AlertDialog.Builder(this).setTitle("Причина жалобы").setItems(reasons,(dialog,which)->{addNotification("Жалоба сохранена: "+post.author+" — "+reasons[which]);new AlertDialog.Builder(this).setMessage("Жалоба сохранена на этом устройстве. Она не отправлена модераторам: онлайн-сервис ещё не подключён.").setPositiveButton("ОК",null).show();}).show();});
        like.setOnClickListener(v->{post.liked=!post.liked;savePosts();showHome();});
        comments.setOnClickListener(v->{EditText input=new EditText(this); input.setHint("Напиши комментарий"); input.setTextColor(Color.WHITE); input.setHintTextColor(Color.GRAY); StringBuilder history=new StringBuilder(); for(String saved:post.commentTexts) history.append("• ").append(saved).append("\n"); if(history.length()==0) history.append("Пока нет комментариев."); new AlertDialog.Builder(this).setTitle("Комментарии").setMessage(history.toString()).setView(input).setNegativeButton("Закрыть",null).setPositiveButton("Отправить",(d,w)->{String value=input.getText().toString().trim(); if(!value.isEmpty()){post.commentTexts.add("@"+profileName+": "+value); post.comments=post.commentTexts.size(); savePosts(); showHome();}}).show();});
    }
    private void showHome() {
        base("ЛЕНТА"); content.addView(text("ТВОЯ ИГРОВАЯ ЛЕНТА",20,Color.WHITE,true));
        TextView sub=text("Клипы • Standoff 2 • Тактики • Сообщество",12,Color.LTGRAY,false); sub.setPadding(0,5,0,16); content.addView(sub);
        for(int i=posts.size()-1;i>=0;i--) addPostCard(posts.get(i));
        if(posts.isEmpty()) content.addView(text("Пока нет публикаций. Создай первую!",14,Color.LTGRAY,false));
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
