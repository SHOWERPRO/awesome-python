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
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static class ViewLine extends android.view.View { ViewLine(Activity a) { super(a); } }
    private final int bg = Color.rgb(8,9,12), panel = Color.rgb(22,23,29), red = Color.rgb(245,39,57);
    private LinearLayout root, content;
    private SharedPreferences prefs;
    private final ArrayList<Post> posts = new ArrayList<>();
    private final Set<String> followedAuthors = new HashSet<>();
    private final ArrayList<String> notifications = new ArrayList<>();
    private String profileName = "SHOWERPRO";
    private String section = "ЛЕНТА";
    private Uri pendingVideoUri;
    private SecureSessionStore sessionStore;
    private AuthClient authClient;
    private String accessToken = "";
    private String refreshToken = "";
    private String accountEmail = "";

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
        sessionStore = new SecureSessionStore(this);
        authClient = new AuthClient();
        restoreSession();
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
        TextView b = text(label + "     ›", 12, Color.WHITE, true);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(16), dp(15), dp(16), dp(15));
        b.setBackground(gradient(Color.rgb(48,27,34), Color.rgb(27,23,29), 14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(9); p.bottomMargin=dp(2);
        parent.addView(b,p); b.setOnClickListener(v -> action.run());
    }
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable gradient(int top, int bottom, int radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});
        d.setCornerRadius(dp(radius)); return d;
    }
    private TextView label(String value) {
        TextView t=text(value,10,Color.rgb(164,166,176),true);
        t.setLetterSpacing(0.13f); return t;
    }
    private void base(String active) {
        section=active;
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg); setContentView(root);
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20),dp(13),dp(20),dp(13));
        LinearLayout brandBox=new LinearLayout(this); brandBox.setOrientation(LinearLayout.VERTICAL);
        TextView brand=text("SHOWERPRO",21,Color.WHITE,true); brand.setLetterSpacing(0.045f);
        TextView sub=text("ИГРОВОЕ СООБЩЕСТВО",8,Color.rgb(145,147,157),true); sub.setLetterSpacing(0.17f);
        brandBox.addView(brand); brandBox.addView(sub);
        header.addView(brandBox,new LinearLayout.LayoutParams(0,-2,1));
        TextView live=text("●  "+active,9,Color.rgb(255,104,116),true);
        live.setPadding(dp(11),dp(8),dp(11),dp(8)); live.setBackground(shape(Color.rgb(48,20,27),dp(20)));
        header.addView(live);
        root.addView(header);
        ViewLine divider=new ViewLine(this); divider.setBackgroundColor(Color.rgb(37,38,45));
        root.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));

        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(17),dp(19),dp(17),dp(28)); scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout nav=new LinearLayout(this); nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(8),dp(9),dp(8),dp(9)); nav.setBackgroundColor(Color.rgb(14,15,19));
        String[] labels={"ЛЕНТА","ПОИСК","СОЗДАТЬ","3D","ПРОФИЛЬ"};
        String[] symbols={"⌂","⌕","+","◇","◉"};
        for(int i=0;i<labels.length;i++){
            final String name=labels[i]; boolean selected=name.equals(active);
            LinearLayout item=new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL); item.setGravity(Gravity.CENTER);
            item.setPadding(dp(4),dp(6),dp(4),dp(6));
            if(selected) item.setBackground(shape(Color.rgb(49,19,27),dp(15)));
            TextView glyph=text(symbols[i],20,selected?red:Color.rgb(154,156,166),true);
            TextView caption=text(name,9,selected?Color.WHITE:Color.rgb(154,156,166),true);
            item.addView(glyph); item.addView(caption);
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);
            ip.leftMargin=dp(3); ip.rightMargin=dp(3); nav.addView(item,ip);
            item.setOnClickListener(v->{if(name.equals("ЛЕНТА"))showHome();else if(name.equals("ПОИСК"))showSearch();else if(name.equals("СОЗДАТЬ"))showCreate();else if(name.equals("3D"))show3D();else showProfile();});
        }
        root.addView(nav);
    }

    private void show3D() {
        base("3D");
        content.addView(label("SHOWERPRO  /  LIVE PRODUCT PREVIEW"));
        TextView title=text("Приложение в 3D",25,Color.WHITE,true);
        title.setPadding(0,dp(7),0,dp(5)); content.addView(title);
        TextView hint=text("Поворачивай модель пальцем. Это интерактивный макет интерфейса и модулей проекта.",12,Color.rgb(164,166,176),false);
        content.addView(hint);
        WebView view=new WebView(this);
        view.setBackgroundColor(Color.rgb(8,9,12));
        WebSettings settings=view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        view.loadUrl("file:///android_asset/showerpro_3d.html");
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,dp(490));
        vp.topMargin=dp(12); vp.bottomMargin=dp(15); content.addView(view,vp);
        TextView status=text("ТЕКУЩЕЕ СОСТОЯНИЕ ПРОЕКТА",11,Color.rgb(255,91,108),true);
        status.setLetterSpacing(0.1f); content.addView(status);
        String[] items={"Готово в прототипе: локальная лента, публикации, лайки, комментарии, профиль и видео на устройстве.","Подготовлена серверная схема: профили, посты, комментарии, подписки, жалобы и уведомления.","В разработке: подключение авторизации Android к серверу.","Далее: синхронизация ленты, облачные медиа, чаты и push-уведомления."};
        for(String item:items){TextView row=text("•  "+item,12,Color.rgb(210,212,220),false);row.setPadding(0,dp(9),0,dp(5));content.addView(row);}
        TextView note=text("3D-модель показывает концепцию будущего интерфейса. Она не является трансляцией сборки в реальном времени.",10,Color.rgb(130,132,142),false);
        note.setPadding(0,dp(12),0,0);content.addView(note);
    }
\n    private void loadPosts() {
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
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15),dp(15),dp(15),dp(13));
        card.setBackground(shape(panel,dp(19)));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=dp(15); content.addView(card,cp);
        LinearLayout authorRow=new LinearLayout(this); authorRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView avatar=text(post.author.replace("@","").substring(0,1).toUpperCase(),15,Color.WHITE,true);
        avatar.setGravity(Gravity.CENTER); avatar.setBackground(gradient(Color.rgb(249,45,65),Color.rgb(103,17,36),30));
        authorRow.addView(avatar,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout authorInfo=new LinearLayout(this); authorInfo.setOrientation(LinearLayout.VERTICAL); authorInfo.setPadding(dp(11),0,0,0);
        authorInfo.addView(text(post.author,14,Color.WHITE,true));
        authorInfo.addView(text("В сообществе SHOWERPRO",10,Color.rgb(145,147,157),false));
        authorRow.addView(authorInfo,new LinearLayout.LayoutParams(0,-2,1));
        if(!post.author.equals("@"+profileName)&&!post.author.equals("@SHOWERPRO")&&!post.author.equals("@COMMUNITY")){
            TextView follow=text(followedAuthors.contains(post.author)?"Подписан":"＋ Подписаться",10,Color.WHITE,true);
            follow.setPadding(dp(10),dp(8),dp(10),dp(8)); follow.setBackground(shape(Color.rgb(55,23,31),dp(18)));
            authorRow.addView(follow);
            follow.setOnClickListener(v->{if(followedAuthors.contains(post.author)){followedAuthors.remove(post.author);addNotification("Вы отписались от "+post.author);}else{followedAuthors.add(post.author);addNotification("Вы подписались на "+post.author);}prefs.edit().putStringSet("followed_authors",new HashSet<>(followedAuthors)).apply();showHome();});
        }
        card.addView(authorRow);
        TextView topic=text("●  "+post.topic.toUpperCase(),9,Color.rgb(255,91,108),true);
        topic.setPadding(0,dp(14),0,dp(9)); card.addView(topic);
        LinearLayout media=new LinearLayout(this); media.setGravity(Gravity.CENTER); media.setOrientation(LinearLayout.VERTICAL);
        media.setBackground(gradient(Color.rgb(83,19,34),Color.rgb(35,17,25),18));
        TextView mark=text(post.mediaUri!=null&&!post.mediaUri.isEmpty()?"▶":"SP",post.mediaUri!=null&&!post.mediaUri.isEmpty()?24:29,Color.WHITE,true);
        mark.setGravity(Gravity.CENTER); media.addView(mark);
        TextView mediaCaption=text(post.mediaUri!=null&&!post.mediaUri.isEmpty()?"ВИДЕОПУБЛИКАЦИЯ":"SHOWERPRO  /  POST",9,Color.rgb(255,190,197),true);
        mediaCaption.setLetterSpacing(0.16f); media.addView(mediaCaption);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(132)); mp.bottomMargin=dp(13); card.addView(media,mp);
        if(post.mediaUri!=null&&!post.mediaUri.isEmpty()) media.setOnClickListener(v->{VideoView player=new VideoView(this);player.setVideoURI(Uri.parse(post.mediaUri));new AlertDialog.Builder(this).setTitle("Видео публикации").setView(player).setNegativeButton("Закрыть",(d,w)->player.stopPlayback()).show();player.start();});
        TextView body=text(post.caption,14,Color.rgb(231,232,237),false); body.setLineSpacing(dp(3),1.0f); card.addView(body);
        LinearLayout actions=new LinearLayout(this); actions.setGravity(Gravity.CENTER_VERTICAL); actions.setPadding(0,dp(14),0,0);
        TextView like=text((post.liked?"♥":"♡")+"  "+(post.liked?"Нравится":"Лайк"),12,post.liked?red:Color.rgb(202,204,212),true);
        TextView comments=text("▢  "+post.commentTexts.size()+" комментариев",12,Color.rgb(170,172,181),false);
        actions.addView(like,new LinearLayout.LayoutParams(0,-2,1)); actions.addView(comments); card.addView(actions);
        like.setOnClickListener(v->{post.liked=!post.liked;savePosts();showHome();});
        comments.setOnClickListener(v->{EditText input=new EditText(this);input.setHint("Напиши комментарий");input.setTextColor(Color.WHITE);input.setHintTextColor(Color.GRAY);StringBuilder history=new StringBuilder();for(String saved:post.commentTexts)history.append("• ").append(saved).append("\\n");if(history.length()==0)history.append("Пока нет комментариев.");new AlertDialog.Builder(this).setTitle("Комментарии").setMessage(history.toString()).setView(input).setNegativeButton("Закрыть",null).setPositiveButton("Отправить",(d,w)->{String value=input.getText().toString().trim();if(!value.isEmpty()){post.commentTexts.add("@"+profileName+": "+value);post.comments=post.commentTexts.size();savePosts();showHome();}}).show();});
        TextView report=text("⋯  Пожаловаться",10,Color.rgb(126,128,138),false); report.setPadding(0,dp(12),0,0); card.addView(report);
        report.setOnClickListener(v->{String[] reasons={"Спам","Оскорбления","Неподходящий контент","Другое"};new AlertDialog.Builder(this).setTitle("Причина жалобы").setItems(reasons,(dialog,which)->{addNotification("Жалоба сохранена: "+post.author+" — "+reasons[which]);new AlertDialog.Builder(this).setMessage("Жалоба сохранена на этом устройстве. Она не отправлена модераторам: онлайн-сервис ещё не подключён.").setPositiveButton("ОК",null).show();}).show();});
    }
    private void showHome() {
        base("ЛЕНТА");
        TextView eyebrow=label("SHOWERPRO  /  YOUR GAME SPACE"); content.addView(eyebrow);
        TextView title=text("Твоя игра.\nТвоё сообщество.",29,Color.WHITE,true);
        title.setLineSpacing(0,0.96f); title.setPadding(0,dp(8),0,dp(7)); content.addView(title);
        TextView sub=text("Клипы • Standoff 2 • Тактики • Команда",12,Color.rgb(164,166,176),false);
        sub.setPadding(0,0,0,dp(18)); content.addView(sub);
        LinearLayout hero=new LinearLayout(this); hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(17),dp(17),dp(17),dp(17)); hero.setBackground(gradient(Color.rgb(103,18,37),Color.rgb(39,17,26),22));
        TextView heroTag=text("ВРЕМЯ ПОКАЗАТЬ СВОЙ СКИЛЛ",9,Color.rgb(255,190,197),true); heroTag.setLetterSpacing(0.12f); hero.addView(heroTag);
        TextView heroTitle=text("Твой следующий\nлучший момент — здесь.",19,Color.WHITE,true);
        heroTitle.setPadding(0,dp(9),0,dp(13)); hero.addView(heroTitle);
        TextView action=text("＋  СОЗДАТЬ ПУБЛИКАЦИЮ",10,Color.WHITE,true);
        action.setGravity(Gravity.CENTER); action.setPadding(dp(14),dp(12),dp(14),dp(12));
        action.setBackground(shape(red,dp(12))); hero.addView(action);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.bottomMargin=dp(23); content.addView(hero,hp);
        hero.setOnClickListener(v->showCreate());
        LinearLayout sectionHead=new LinearLayout(this); sectionHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView fresh=text("ЛЕНТА СООБЩЕСТВА",10,Color.rgb(163,165,175),true); fresh.setLetterSpacing(0.12f);
        sectionHead.addView(fresh,new LinearLayout.LayoutParams(0,-2,1));
        sectionHead.addView(text(posts.size()+" ПОСТА",9,red,true)); content.addView(sectionHead);
        ViewLine gap=new ViewLine(this); gap.setBackgroundColor(Color.TRANSPARENT); content.addView(gap,new LinearLayout.LayoutParams(-1,dp(13)));
        for(int i=posts.size()-1;i>=0;i--)addPostCard(posts.get(i));
        if(posts.isEmpty()){
            TextView empty=text("Пока публикаций нет. Будь первым, кто поделится игровым моментом!",14,Color.LTGRAY,false);
            empty.setPadding(dp(17),dp(23),dp(17),dp(23)); empty.setBackground(shape(panel,dp(17))); content.addView(empty);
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
    private void restoreSession() {
        try {
            JSONObject saved = new JSONObject(sessionStore.read());
            accessToken = saved.optString("access_token", "");
            refreshToken = saved.optString("refresh_token", "");
            accountEmail = saved.optString("email", "");
            if (!accessToken.isEmpty()) {
                authClient.getUser(accessToken, new AuthClient.Callback() {
                    @Override public void onSuccess(JSONObject data) {
                        runOnUiThread(() -> {
                            accountEmail = data.optString("email", accountEmail);
                            showProfile();
                        });
                    }
                    @Override public void onError(String message) {
                        runOnUiThread(() -> {
                            if (!refreshToken.isEmpty()) refreshSession();
                            else { accessToken = ""; showProfile(); }
                        });
                    }
                });
            }
        } catch (Exception ignored) { }
    }

    private void saveSession(JSONObject data) {
        try {
            accessToken = data.optString("access_token", "");
            refreshToken = data.optString("refresh_token", "");
            JSONObject user = data.optJSONObject("user");
            accountEmail = user == null ? data.optString("email", "") : user.optString("email", "");
            JSONObject saved = new JSONObject();
            saved.put("access_token", accessToken);
            saved.put("refresh_token", refreshToken);
            saved.put("email", accountEmail);
            sessionStore.save(saved.toString());
        } catch (Exception ignored) { }
    }

    private void refreshSession() {
        authClient.refresh(refreshToken, new AuthClient.Callback() {
            @Override public void onSuccess(JSONObject data) {
                runOnUiThread(() -> { saveSession(data); showProfile(); });
            }
            @Override public void onError(String message) {
                runOnUiThread(() -> { sessionStore.clear(); accessToken = ""; refreshToken = ""; accountEmail = ""; showProfile(); });
            }
        });
    }

    private void showAuth() {
        base("АККАУНТ");
        content.addView(label("SHOWERPRO  /  ACCOUNT ACCESS"));
        TextView title = text("Твой аккаунт.\nТвоё пространство.", 27, Color.WHITE, true);
        title.setPadding(0, dp(9), 0, dp(7)); content.addView(title);
        TextView desc = text("Создай профиль или войди, чтобы подготовить синхронизацию с сервером.", 13, Color.rgb(164,166,176), false);
        content.addView(desc);
        final boolean[] signup = {false};
        TextView mode = text("НЕТ АККАУНТА?  СОЗДАТЬ", 11, Color.rgb(255,105,120), true);
        mode.setPadding(0, dp(20), 0, dp(12)); content.addView(mode);
        EditText username = new EditText(this);
        username.setSingleLine(true); username.setHint("Имя пользователя (для регистрации)");
        username.setTextColor(Color.WHITE); username.setHintTextColor(Color.GRAY);
        username.setBackground(shape(panel, dp(13))); username.setPadding(dp(14),dp(13),dp(14),dp(13));
        content.addView(username);
        EditText email = new EditText(this);
        email.setSingleLine(true); email.setInputType(33); email.setHint("Электронная почта");
        email.setTextColor(Color.WHITE); email.setHintTextColor(Color.GRAY);
        email.setBackground(shape(panel, dp(13))); email.setPadding(dp(14),dp(13),dp(14),dp(13));
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2); ep.topMargin=dp(10); content.addView(email,ep);
        EditText password = new EditText(this);
        password.setSingleLine(true); password.setInputType(129); password.setHint("Пароль");
        password.setTextColor(Color.WHITE); password.setHintTextColor(Color.GRAY);
        password.setBackground(shape(panel, dp(13))); password.setPadding(dp(14),dp(13),dp(14),dp(13));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2); pp.topMargin=dp(10); content.addView(password,pp);
        button(content, "ВОЙТИ", () -> {
            if (!authClient.isConfigured()) { showConfigHint(); return; }
            String mail=email.getText().toString().trim(), pass=password.getText().toString();
            if(mail.isEmpty() || pass.length()<8) { password.setError("Укажи почту и пароль от 8 символов"); return; }
            authClient.login(mail, pass, authCallback());
        });
        button(content, "СОЗДАТЬ АККАУНТ", () -> {
            if (!authClient.isConfigured()) { showConfigHint(); return; }
            String name=username.getText().toString().trim(), mail=email.getText().toString().trim(), pass=password.getText().toString();
            if(name.length()<3 || mail.isEmpty() || pass.length()<8) { username.setError("Имя — минимум 3 символа; пароль — минимум 8"); return; }
            authClient.signup(name, mail, pass, authCallback());
        });
        mode.setOnClickListener(v -> {
            signup[0]=!signup[0];
            username.setVisibility(signup[0]?android.view.View.VISIBLE:android.view.View.GONE);
            mode.setText(signup[0]?"УЖЕ ЕСТЬ АККАУНТ?  ВОЙТИ":"НЕТ АККАУНТА?  СОЗДАТЬ");
        });
        username.setVisibility(android.view.View.GONE);
        TextView privacy=text("Пароль отправляется только в Supabase Auth по HTTPS. Не используй пароль от других важных аккаунтов.",11,Color.rgb(137,139,149),false);
        privacy.setPadding(0,dp(18),0,0); content.addView(privacy);
    }

    private AuthClient.Callback authCallback() {
        return new AuthClient.Callback() {
            @Override public void onSuccess(JSONObject data) {
                runOnUiThread(() -> {
                    if (data.has("access_token")) {
                        saveSession(data);
                        if (accessToken.isEmpty()) {
                            new AlertDialog.Builder(MainActivity.this).setMessage("Проверь почту и подтверди регистрацию. Затем войди в аккаунт.").setPositiveButton("ОК", (d,w)->showAuth()).show();
                        } else showProfile();
                    } else {
                        new AlertDialog.Builder(MainActivity.this).setMessage("Аккаунт создан. Подтверди почту, если включена проверка email, затем войди.").setPositiveButton("ОК",(d,w)->showAuth()).show();
                    }
                });
            }
            @Override public void onError(String message) {
                runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this).setTitle("Не удалось выполнить вход").setMessage(message).setPositiveButton("Понятно",null).show());
            }
        };
    }

    private void showConfigHint() {
        new AlertDialog.Builder(this).setTitle("Сервер ещё не настроен")
            .setMessage("Для работы авторизации владелец проекта должен создать Supabase-проект и добавить SUPABASE_URL и SUPABASE_ANON_KEY в локальные параметры сборки. Секретный service-role key сюда добавлять нельзя.")
            .setPositiveButton("Понятно",null).show();
    }

    private void showProfile() {
        base("ПРОФИЛЬ");
        content.addView(label("SHOWERPRO  /  PERSONAL SPACE"));
        LinearLayout hero=new LinearLayout(this); hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18),dp(18),dp(18),dp(18));
        hero.setBackground(gradient(Color.rgb(105,18,38),Color.rgb(27,17,25),24));
        LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView avatar=text(profileName.substring(0,1).toUpperCase(),27,Color.WHITE,true);
        avatar.setGravity(Gravity.CENTER); avatar.setBackground(gradient(Color.rgb(250,55,77),Color.rgb(117,16,39),60));
        top.addView(avatar,new LinearLayout.LayoutParams(dp(66),dp(66)));
        LinearLayout identity=new LinearLayout(this); identity.setOrientation(LinearLayout.VERTICAL); identity.setPadding(dp(14),0,0,0);
        identity.addView(text(profileName,21,Color.WHITE,true));
        identity.addView(text(accessToken.isEmpty()?"ЛОКАЛЬНЫЙ ПРОФИЛЬ":"ПОДТВЕРЖДЁННЫЙ АККАУНТ",9,Color.rgb(255,190,197),true));
        top.addView(identity); hero.addView(top);
        if(!accountEmail.isEmpty()) { TextView mail=text(accountEmail,12,Color.rgb(221,205,210),false); mail.setPadding(0,dp(12),0,0); hero.addView(mail); }
        content.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout stats=new LinearLayout(this); stats.setPadding(0,dp(15),0,dp(18));
        String[][] stat={{String.valueOf(posts.size()),"ПУБЛИКАЦИИ"},{String.valueOf(followedAuthors.size()),"ПОДПИСКИ"},{"0","ПОДПИСЧИКИ"}};
        for(String[] item:stat){LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER);cell.addView(text(item[0],21,Color.WHITE,true));cell.addView(text(item[1],8,Color.rgb(145,147,157),true));stats.addView(cell,new LinearLayout.LayoutParams(0,-2,1));}
        content.addView(stats);
        TextView sectionTitle=text("УПРАВЛЕНИЕ ПРОФИЛЕМ",10,Color.rgb(255,105,120),true);sectionTitle.setLetterSpacing(.12f);content.addView(sectionTitle);
        button(content,"ИЗМЕНИТЬ ИМЯ",()->{EditText input=new EditText(this);input.setSingleLine(true);input.setText(profileName);new AlertDialog.Builder(this).setTitle("Имя профиля").setView(input).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{String n=input.getText().toString().trim().replace("@","");if(n.length()>=3){profileName=n;prefs.edit().putString("profile_name",n).apply();showProfile();}}).show();});
        button(content,"МОИ ПУБЛИКАЦИИ",()->{base("МОИ ПУБЛИКАЦИИ");for(int i=posts.size()-1;i>=0;i--)if(posts.get(i).author.equals("@"+profileName))addPostCard(posts.get(i));});
        button(content,"МОИ ПОДПИСКИ",()->{base("МОИ ПОДПИСКИ");if(followedAuthors.isEmpty())content.addView(text("Пока нет подписок.",13,Color.LTGRAY,false));else for(String author:followedAuthors)content.addView(text(author,15,Color.WHITE,true));});
        button(content,"УВЕДОМЛЕНИЯ",()->{base("УВЕДОМЛЕНИЯ");content.addView(text("АКТИВНОСТЬ",20,Color.WHITE,true));if(notifications.isEmpty())content.addView(text("Пока уведомлений нет.",13,Color.LTGRAY,false));else for(int i=notifications.size()-1;i>=0;i--)content.addView(text("• "+notifications.get(i),13,Color.WHITE,false));});
        if(accessToken.isEmpty()) button(content,"ВОЙТИ / СОЗДАТЬ АККАУНТ",()->showAuth());
        else button(content,"ВЫЙТИ ИЗ АККАУНТА",()->authClient.logout(accessToken,new AuthClient.Callback(){
            @Override public void onSuccess(JSONObject data){runOnUiThread(()->{sessionStore.clear();accessToken="";refreshToken="";accountEmail="";showProfile();});}
            @Override public void onError(String message){runOnUiThread(()->new AlertDialog.Builder(MainActivity.this).setMessage("Не удалось завершить сеанс на сервере: "+message).setPositiveButton("ОК",null).show());}
        }));
        TextView foot=text("SHOWERPRO 2035  •  DIGITAL COMMUNITY",9,Color.rgb(115,117,127),true);foot.setLetterSpacing(.12f);foot.setPadding(0,dp(22),0,0);content.addView(foot);
    }
}
