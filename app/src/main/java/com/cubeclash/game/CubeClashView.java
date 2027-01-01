package com.cubeclash.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.DisplayCutout;
import android.view.View;
import android.view.MotionEvent;
import android.view.WindowInsets;

import java.util.Arrays;
import java.util.Random;
import java.util.Locale;
import java.util.ArrayList;

/**
 * Die beiden nativen Spielbildschirme. Das Koordinatensystem nutzt eine feste
 * Breite von 400 logischen Einheiten und passt die Höhe an jedes Handy an.
 * Noch keine Kämpfe, Käufe, Navigation oder Einstellungen.
 */
public final class CubeClashView extends View {
    private static final float WIDTH = 400f;
    private static final long LOAD_MS = 3800L;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Bitmap world;
    private final Bitmap splashArt;
    private final Bitmap arenaArt;
    private final PlayerProfile profile;
    private final Bitmap[] cardArt = new Bitmap[CardCatalog.ALL.length];
    private final Typeface heavy = Typeface.create("sans-serif-black", Typeface.BOLD);
    private final Typeface bold = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private final long started = SystemClock.uptimeMillis();
    private final float[][] sparks = new float[44][5];
    private boolean loading = true;
    private boolean renderFailed;
    private static final int HOME = 0, CARDS = 1;
    private static final long SWITCH_MS = 320L;
    private int page = HOME, previousPage = HOME;
    private long switchStarted;
    private boolean switching;
    private float downX, downY;
    private boolean touchCancelled;
    private static final int NONE=0, MENU=1, UPGRADE=2, INFO=3;
    private static final int CLOSE=10, OPEN_UPGRADE=11, OPEN_INFO=12, CONFIRM=13, TAB_GENERAL=14, TAB_STATS=15;
    private int overlay=NONE, selectedCard=-1, infoTab=0;
    private float cardsScroll=0, maxScroll=0, scrollAtDown;
    private boolean verticalDrag;
    private String notice="";
    private final ArrayList<Hit> cardHits=new ArrayList<>(), modalHits=new ArrayList<>();
    private static final class Hit {
        final RectF rect; final int action;
        Hit(float l,float t,float r,float b,int action){this.rect=new RectF(l,t,r,b);this.action=action;}
    }
    private float h;
    private float topSafe, bottomSafe;

    private static final int INK = 0xff081a28, NIGHT = 0xff102738;
    private static final int LINE = 0xff466575, WHITE = 0xfff8fbee;
    private static final int MUTED = 0xffaac5ce, MINT = 0xff70f5d0;
    private static final int GOLD = 0xffffce59, RUBY = 0xffff526d;
    private static final int BLUE = 0xff36b8be;

    public CubeClashView(Context context) {
        super(context);
        setFocusable(true);
        setClickable(true);
        // The activity uses a software Canvas, avoiding an extra offscreen layer.
        setContentDescription("Cube Clash wird geladen.");
        profile=new PlayerProfile(context);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = false;
        world = BitmapFactory.decodeResource(getResources(), R.drawable.lobby_world, options);
        splashArt = BitmapFactory.decodeResource(getResources(), R.drawable.loading_scene, options);
        arenaArt = BitmapFactory.decodeResource(getResources(), R.drawable.training_arena, options);
        for(int i=0;i<cardArt.length;i++)cardArt[i]=BitmapFactory.decodeResource(getResources(),CardCatalog.ALL[i].art,options);
        Random random = new Random(217);
        for (float[] s : sparks) {
            s[0] = random.nextFloat() * WIDTH;
            s[1] = random.nextFloat();
            s[2] = 9f + random.nextFloat() * 22f;
            s[3] = 1.3f + random.nextFloat() * 3.8f;
            s[4] = random.nextFloat() * 6.283f;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (renderFailed) return;
        int checkpoint = canvas.save();
        try {
            drawFrame(canvas);
        } catch (RuntimeException | LinkageError error) {
            renderFailed = true;
            loading = false;
            Log.e("CubeClash", "Rendering failure", error);
            if (getContext() instanceof MainActivity) {
                post(() -> ((MainActivity) getContext()).showStartupError(error));
            }
        } finally {
            canvas.restoreToCount(checkpoint);
        }
    }

    private void drawFrame(Canvas canvas) {
        if (getWidth() == 0 || getHeight() == 0) return;
        float scale = getWidth() / WIDTH;
        h = getHeight() / scale;
        topSafe = 0f;
        bottomSafe = 0f;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowInsets insets = getRootWindowInsets();
            DisplayCutout cutout = insets == null ? null : insets.getDisplayCutout();
            if (cutout != null) {
                topSafe = cutout.getSafeInsetTop() / scale;
                bottomSafe = cutout.getSafeInsetBottom() / scale;
            }
        }
        float elapsed = (SystemClock.uptimeMillis() - started) / 1000f;
        float progress = Math.min(1f, (SystemClock.uptimeMillis() - started) / (float) LOAD_MS);
        if (loading && progress >= 1f) {
            loading = false;
            announcePage();
        }
        canvas.save();
        canvas.scale(scale, scale);
        if (loading) {
            drawLoading(canvas, elapsed, progress);
        } else {
            drawLobby(canvas, elapsed);
        }
        canvas.restore();
        // 24 fps for ambient animation; transitions/loading use frame callbacks.
        if (isShown() && getWindowVisibility() == View.VISIBLE) {
            if (loading || switching) postInvalidateOnAnimation();
            else postInvalidateDelayed(page == HOME ? 42 : 100);
        }
    }

    private float headerY() { return Math.max(19, topSafe + 10); }
    private float navY() { return h - Math.max(0, bottomSafe) - 83; }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == View.VISIBLE) invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if(loading||renderFailed||getWidth()==0)return true;
        float scale=getWidth()/WIDTH;
        float x=event.getX()/scale,y=event.getY()/scale;
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=x;downY=y;touchCancelled=false;verticalDrag=false;scrollAtDown=cardsScroll;
                return true;
            case MotionEvent.ACTION_MOVE:
                if(overlay==NONE && page==CARDS && !switching && downY>headerY()+54 && downY<navY()-2){
                    float dx=x-downX,dy=y-downY;
                    if(verticalDrag||(Math.abs(dy)>10&&Math.abs(dy)>Math.abs(dx)*1.1f)){
                        verticalDrag=true;cardsScroll=Math.max(0,Math.min(maxScroll,scrollAtDown-dy));invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                touchCancelled=true;return true;
            case MotionEvent.ACTION_UP:
                if(touchCancelled||verticalDrag)return true;
                float dx=x-downX,dy=y-downY;
                boolean tap=Math.abs(dx)<20&&Math.abs(dy)<20;
                if(overlay!=NONE){
                    if(tap)for(Hit hit:new ArrayList<>(modalHits))if(hit.rect.contains(x,y)){
                        modalAction(hit.action);performClick();break;
                    }
                    return true;
                }
                if(switching)return true;
                if(Math.abs(dx)>48&&Math.abs(dx)>Math.abs(dy)*1.25f&&downY<navY()&&downY>headerY()+55){
                    if(dx<0&&page==HOME)selectPage(CARDS);
                    else if(dx>0&&page==CARDS)selectPage(HOME);
                    return true;
                }
                if(tap&&y>=navY()-3){
                    int tab=Math.max(0,Math.min(4,(int)(x/80)));
                    if(tab==0)selectPage(HOME);else if(tab==1)selectPage(CARDS);
                    performClick();return true;
                }
                if(tap&&page==CARDS&&y>headerY()+54&&y<navY()-2){
                    for(Hit hit:cardHits)if(hit.rect.contains(x,y)){
                        selectedCard=hit.action;overlay=MENU;notice="";modalHits.clear();
                        Log.i("CubeClash","Card menu: "+CardCatalog.ALL[selectedCard].id);
                        invalidate();performClick();break;
                    }
                }
                return true;
            default:return true;
        }
    }

    boolean handleBack(){
        if(overlay!=NONE){
            if(overlay==MENU)overlay=NONE;else overlay=MENU;
            modalHits.clear();notice="";invalidate();return true;
        }
        if(page==CARDS&&!switching){selectPage(HOME);return true;}
        return false;
    }

    private void modalAction(int action){
        if(selectedCard<0)return;
        switch(action){
            case CLOSE:handleBack();break;
            case OPEN_UPGRADE:overlay=UPGRADE;notice="";Log.i("CubeClash","Upgrade opened: "+CardCatalog.ALL[selectedCard].id);break;
            case OPEN_INFO:overlay=INFO;infoTab=0;Log.i("CubeClash","Info opened: "+CardCatalog.ALL[selectedCard].id);break;
            case TAB_GENERAL:infoTab=0;break;
            case TAB_STATS:infoTab=1;Log.i("CubeClash","Stats opened: "+CardCatalog.ALL[selectedCard].id);break;
            case CONFIRM:
                if(profile.upgrade(selectedCard)){
                    notice="Upgrade erfolgreich!";Log.i("CubeClash","Upgrade success: "+CardCatalog.ALL[selectedCard].id+" Lv."+profile.levels[selectedCard]);
                }else notice="Nicht genug Ressourcen oder Maximum.";
                break;
            default:break;
        }
        modalHits.clear();invalidate();
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private void selectPage(int target) {
        if (target == page || switching) return;
        previousPage = page;
        page = target;
        switchStarted = SystemClock.uptimeMillis();
        switching = true;
        announcePage();
        invalidate();
    }

    private void announcePage() {
        final String description = page == HOME
                ? "Cube Clash. Start. Level " + profile.level + ", " + profile.xp + " von " + profile.xpRequired
                    + " XP. " + profile.gold + " Gold und " + profile.rubies + " Rubine. "
                    + profile.name + ", " + profile.wins + " Siege, Banner, Ausbildungs Lager, Kämpfen."
                : "Cube Clash. Karten. Deck, "+profile.deckCount()+" von zehn Plätzen. Sammlung, "+profile.ownedCount()+" von zwölf Karten.";
        Log.i("CubeClash", page == HOME ? "Screen: HOME" : "Screen: CARDS");
        post(() -> setContentDescription(description));
    }

    private void drawLobby(Canvas c, float time) {
        background(c, false, time);
        gradientRect(c,0,0,WIDTH,Math.min(218,h*.32f),0xda080f3a,0x00050e2f);
        gradientRect(c,0,h-260,WIDTH,h,0x00061129,0xfa0b1640);
        ambient(c,time,false);

        float y = headerY();
        float nav = navY();
        // Pages slide under a persistent resource bar and navigation bar.
        c.save();
        c.clipRect(0,y+54,WIDTH,nav-2);
        if (switching) {
            float t = Math.min(1f,(SystemClock.uptimeMillis()-switchStarted)/(float) SWITCH_MS);
            float e = 1f-(float)Math.pow(1-t,3);
            int direction = page > previousPage ? 1 : -1;
            c.save(); c.translate(-direction*WIDTH*e,0);
            drawPage(c,previousPage,y,nav,time); c.restore();
            c.save(); c.translate(direction*WIDTH*(1-e),0);
            drawPage(c,page,y,nav,time); c.restore();
            if(t >= 1f) switching=false;
        } else drawPage(c,page,y,nav,time);
        c.restore();

        // Ressourcen immer oben in der gewünschten Reihenfolge.
        level(c,14,y,46,48);
        xp(c,66,y,105,48);
        currency(c,177,y,101,48,true,profile.gold);
        currency(c,284,y,102,48,false,profile.rubies);
        nav(c,nav);
        if(overlay!=NONE)drawCardOverlay(c);
    }

    private void drawPage(Canvas c,int current,float y,float nav,float time) {
        if(current==CARDS) {
            cardsPage(c,y+63,nav,time);
            return;
        }
        profile(c,y+62);
        float battleY=nav-89;
        float plaqueY=battleY-79;
        drawArenaModel(c,y+156,plaqueY,time);
        arena(c,plaqueY);
        battle(c,battleY,time);
    }

    private void background(Canvas c, boolean splash, float elapsed) {
        fill(c,0,0,WIDTH,h,0xff101c45);
        Bitmap art=splash?splashArt:world;
        if(art==null) return;
        float s=Math.max(WIDTH/art.getWidth(),h/art.getHeight());
        if(splash) s*=1.025f+0.006f*(float)Math.sin(elapsed*.8f);
        float w=art.getWidth()*s, hh=art.getHeight()*s;
        float l=(WIDTH-w)*.5f, t=(h-hh)*.48f;
        color(0xffffffff);
        c.drawBitmap(art,null,new RectF(l,t,l+w,t+hh),p);
        if(splash) {
            gradientRect(c,0,0,WIDTH,h*.36f,0xaf071335,0x00070c28);
            gradientRect(c,0,h*.72f,WIDTH,h,0x00152040,0xff0a1028);
        } else {
            fill(c,0,0,WIDTH,h,0x20132150);
        }
    }

    private void ambient(Canvas c,float t,boolean splash) {
        int count=splash?sparks.length:22;
        for(int i=0;i<count;i++) {
            float[] s=sparks[i];
            float x=s[0]+(float)Math.sin(t*.65f+s[4])*13;
            float yy=h-((s[1]*h+t*s[2]*.7f)%h);
            int alpha=(int)((splash?80:34)+(splash?105:65)*(.5+.5*Math.sin(t*1.6+s[4])));
            int shade=i%3==0?GOLD:MINT;
            square(c,x,yy,s[3]*(splash?.8f:.55f),(alpha<<24)|(shade&0xffffff),t*13+s[4]*30);
        }
    }

    private void drawLoading(Canvas c,float t,float progress) {
        background(c,true,t);
        ambient(c,t,true);
        float logoY=Math.max(topSafe+62,h*.117f)+2*(float)Math.sin(t*2.6);
        // Original block emblem, with dimensional letters and warm highlights.
        c.save(); c.translate(66,logoY+5);
        drawRotatingCube(c,t*1.5f,35);
        c.restore();
        logoText(c,"CUBE",225,logoY+9,57,0xffe6f9ff);
        logoText(c,"CLASH",225,logoY+59,49,0xffffce59);
        line(c,131,logoY+72,321,logoY+72,2,0xa070f5d0);
        float barY=h-Math.max(bottomSafe+65,75);
        outlined(c,"Spiel wird geladen",WIDTH/2,barY-19,16,WHITE,0xff081529,3,heavy,Paint.Align.CENTER);
        panel(c,26,barY,348,24,7,0xff132b51,0xffa0dbfa);
        float q=progress*progress*(3-2*progress);
        float bw=336*q;
        if(bw>.5f) {
            color(MINT);
            p.setShader(new LinearGradient(32,0,368,0,0xff398fff,0xff71f5d6,Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(32,barY+5,32+bw,barY+19),4,4,p);
            p.setShader(null);
            if(bw>14) line(c,36,barY+6,30+bw,barY+6,1.5f,0xc0e8fff5);
        }
        outlined(c,Math.min(100,(int)(q*100))+" %",WIDTH/2,barY+46,16,WHITE,INK,2.4f,heavy,Paint.Align.CENTER);
    }
    private void logoText(Canvas c,String name,float x,float y,float size,int ink) {
        outlined(c,name,x,y+5,size,0xff513e8a,0xff0c163a,8,heavy,Paint.Align.CENTER);
        outlined(c,name,x,y,size,ink,0xff101c3a,5,heavy,Paint.Align.CENTER);
    }

    private void drawArenaModel(Canvas c,float top,float bottom,float time) {
        float available=Math.max(110,bottom-top);
        float size=Math.min(376,available-3);
        float y=top+(available-size)/2+4*(float)Math.sin(time*1.6);
        // Low-opacity floating pedestal shadow and a subtle ambient halo.
        color(0x59232a55);
        c.drawOval(new RectF(65,bottom-39,335,bottom+1),p);
        color(0x4035d8ca);
        c.drawOval(new RectF(105,bottom-23,295,bottom-5),p);
        if(arenaArt!=null) {
            float s=Math.min(size/arenaArt.getWidth(),size/arenaArt.getHeight());
            float aw=arenaArt.getWidth()*s, ah=arenaArt.getHeight()*s;
            float left=(WIDTH-aw)/2, yy=y+(size-ah)/2;
            color(0xffffffff);
            c.drawBitmap(arenaArt,null,new RectF(left,yy,left+aw,yy+ah),p);
        } else {
            isoCube(c,WIDTH/2,top+available/2,Math.min(size/3,58),0xff8ad666,0xff806442,0xff586c88);
        }
    }

    private void cardsPage(Canvas c,float y,float nav,float time) {
        final float deckTop=y+90, dw=70, dh=90, gap=7;
        final float collectionHeader=deckTop+2*(dh+gap)+14;
        final float collectionTop=collectionHeader+48;
        final float cw=116,ch=143;
        float totalBottom=collectionTop+4*(ch+9)+12;
        maxScroll=Math.max(0,totalBottom-(nav-5));
        cardsScroll=Math.max(0,Math.min(maxScroll,cardsScroll));
        cardHits.clear();
        c.save();c.clipRect(0,y-3,WIDTH,nav-3);c.translate(0,-cardsScroll);
        panel(c,15,y,370,60,9,0xf21d326a,0xff7bafff);
        cardsIcon(c,44,y+30,20,0xffc7d7ff);
        outlined(c,"KARTEN",76,y+39,27,WHITE,0xff101d45,2.6f,heavy,Paint.Align.LEFT);
        text(c,profile.ownedCount()+" / 12",368,y+38,15,MUTED,bold,Paint.Align.RIGHT);
        outlined(c,"DECK",22,deckTop-7,16,GOLD,INK,2,heavy,Paint.Align.LEFT);
        outlined(c,profile.deckCount()+" / 10",377,deckTop-7,15,WHITE,INK,1.8f,bold,Paint.Align.RIGHT);
        for(int i=0;i<10;i++){
            int id=profile.deck[i], col=i%5,row=i/5;
            float x=11+col*77.5f, yy=deckTop+row*(dh+gap);
            if(id>=0&&profile.owned(id)){
                drawCard(c,id,x,yy,dw,dh,true);
                cardHits.add(new Hit(x,yy-cardsScroll,x+dw,yy+dh-cardsScroll,id));
            }else{
                panel(c,x,yy,dw,dh,8,0xda182a55,0xff5874aa);
                line(c,x+dw/2-9,yy+dh/2,x+dw/2+9,yy+dh/2,2.4f,0xff7e98c2);
                line(c,x+dw/2,yy+dh/2-9,x+dw/2,yy+dh/2+9,2.4f,0xff7e98c2);
            }
        }
        panel(c,15,collectionHeader,370,40,8,0xf21d326a,0xff759fff);
        text(c,"SAMMLUNG",27,collectionHeader+26,15,GOLD,heavy,Paint.Align.LEFT);
        text(c,profile.ownedCount()+" von 12",372,collectionHeader+26,14,WHITE,bold,Paint.Align.RIGHT);
        for(int i=0;i<CardCatalog.ALL.length;i++){
            int col=i%3,row=i/3;float x=14+col*125, yy=collectionTop+row*(ch+9);
            drawCard(c,i,x,yy,cw,ch,false);
            cardHits.add(new Hit(x,yy-cardsScroll,x+cw,yy+ch-cardsScroll,i));
        }
        c.restore();
        if(maxScroll>0){
            float trackH=nav-y-10, thumb=Math.max(22,trackH*trackH/(trackH+maxScroll));
            if(trackH>0){
                round(c,392,y+2,395,nav-8,2,0x55223355);
                float thumbY=y+2+(trackH-thumb)*cardsScroll/maxScroll;
                round(c,392,thumbY,395,thumbY+thumb,2,0xffb5cfff);
            }
        }
    }

    private void drawCard(Canvas c,int id,float x,float y,float w,float hh,boolean deckTile){
        CardCatalog.Card card=CardCatalog.ALL[id];boolean owned=profile.owned(id);
        int edge=owned?card.rarity.color:0xff67748c;
        panel(c,x,y,w,hh,7,owned?0xff1a2c5a:0xff24304b,edge);
        float artBottom=y+(deckTile?hh-21:94);
        drawArt(c,id,x+4,y+4,w-8,artBottom-y-6);
        if(!owned){
            fill(c,x+4,y+4,x+w-4,artBottom,0x8c101827);
            lock(c,x+w/2, y+45,12,0xffe6edf7);
            outlined(c,"GESPERRT",x+w/2,artBottom-6,9,WHITE,INK,2,heavy,Paint.Align.CENTER);
        }
        // Einsatz-Essenz remains clearly distinct from collectible upgrade essence.
        octagon(c,x+12,y+13,11,0xff422f88);
        octagon(c,x+12,y+13,9,0xff8058d5);
        outlined(c,String.valueOf(card.cost),x+12,y+17,13,WHITE,0xff321f61,1.5f,heavy,Paint.Align.CENTER);
        if(deckTile){
            text(c,"Lv. "+profile.levels[id],x+w/2,y+hh-6,12,WHITE,bold,Paint.Align.CENTER);
        }else{
            float top=artBottom+12;
            wrap(c,card.name,x+w/2,top,w-10,12,WHITE,heavy,Paint.Align.CENTER,2,12);
            text(c,card.rarity.label,x+6,y+hh-7,10,edge,bold,Paint.Align.LEFT);
            text(c,owned?"Lv. "+profile.levels[id]:"—",x+w-6,y+hh-7,11,WHITE,bold,Paint.Align.RIGHT);
        }
    }

    private void drawArt(Canvas c,int id,float x,float y,float w,float hh){
        if(w<=0||hh<=0)return;
        Bitmap image=cardArt[id];
        round(c,x,y,x+w,y+hh,4,0xff24456c);
        if(image==null){
            isoCube(c,x+w/2,y+hh/2,Math.min(w,hh)*.26f,0xfff0cc69,0xff47cfb5,0xff397fa3);return;
        }
        float scale=Math.max(w/image.getWidth(),hh/image.getHeight());
        float dw=image.getWidth()*scale,dh=image.getHeight()*scale;
        c.save();c.clipRect(x,y,x+w,y+hh);color(0xffffffff);
        c.drawBitmap(image,null,new RectF(x+(w-dw)/2,y+(hh-dh)/2,x+(w+dw)/2,y+(hh+dh)/2),p);
        c.restore();
    }

    private void lock(Canvas c,float x,float y,float r,int ink){
        round(c,x-r*.7f,y-r*.05f,x+r*.7f,y+r*.8f,3,ink);
        Path path=new Path();path.moveTo(x-r*.43f,y-r*.05f);path.lineTo(x-r*.43f,y-r*.67f);
        path.lineTo(x+r*.43f,y-r*.67f);path.lineTo(x+r*.43f,y-r*.05f);
        stroke(c,path,ink,3);circle(c,x,y+r*.32f,r*.13f,INK);
    }

    private float modalY(){return Math.max(19,topSafe+12);}
    private float modalBottom(){return h-Math.max(bottomSafe+16,20);}
    private void drawCardOverlay(Canvas c){
        if(selectedCard<0||selectedCard>=CardCatalog.ALL.length)return;
        modalHits.clear();
        fill(c,0,0,WIDTH,h,0xc006102b);
        CardCatalog.Card card=CardCatalog.ALL[selectedCard];boolean owned=profile.owned(selectedCard);
        int lv=profile.levels[selectedCard];
        if(overlay==MENU){
            float y=Math.max(modalY(),h*.5f-136);
            panel(c,28,y,344,274,12,0xff182b59,card.rarity.color);
            text(c,"KARTE",45,y+25,13,card.rarity.color,heavy,Paint.Align.LEFT);
            closeButton(c,330,y+9);
            drawArt(c,selectedCard,45,y+43,114,114);
            wrap(c,card.name,174,y+67,174,19,WHITE,heavy,Paint.Align.LEFT,3,21);
            text(c,card.rarity.label,174,y+130,14,card.rarity.color,bold,Paint.Align.LEFT);
            text(c,owned?"Lv. "+lv:"Nicht freigeschaltet",174,y+150,13,MUTED,bold,Paint.Align.LEFT);
            text(c,owned?profile.essence[selectedCard]+" Kartenessenz":"Noch gesperrt",WIDTH/2,y+185,15,WHITE,bold,Paint.Align.CENTER);
            modalButton(c,46,y+209,145,47,"Upgrade",OPEN_UPGRADE,true,true);
            modalButton(c,209,y+209,145,47,"Info",OPEN_INFO,true,false);
            return;
        }

        float y=modalY(),bottom=modalBottom(),hh=bottom-y;
        panel(c,16,y,368,hh,12,0xff182b59,card.rarity.color);
        text(c,overlay==UPGRADE?"UPGRADE":"KARTEN-INFO",32,y+30,17,GOLD,heavy,Paint.Align.LEFT);
        closeButton(c,342,y+9);
        drawArt(c,selectedCard,33,y+47,90,90);
        wrap(c,card.name,137,y+66,226,19,WHITE,heavy,Paint.Align.LEFT,2,22);
        text(c,card.rarity.label+"  •  "+card.type,137,y+112,13,card.rarity.color,bold,Paint.Align.LEFT);
        text(c,owned?"Lv. "+lv:"Gesperrt • Lv. 1 Vorschau",137,y+131,12,MUTED,bold,Paint.Align.LEFT);
        if(overlay==UPGRADE) {
            float at=y+153;
            line(c,32,at,368,at,1.4f,0xff49679f);
            if(!owned){
                outlined(c,"NICHT FREIGESCHALTET",WIDTH/2,at+45,19,WHITE,INK,2,heavy,Paint.Align.CENTER);
                wrap(c,"Diese Karte kann erst nach ihrer Freischaltung verbessert werden.",WIDTH/2,at+75,310,14,MUTED,regular,Paint.Align.CENTER,3,18);
                modalButton(c,38,bottom-67,324,48,"Gesperrt",CONFIRM,false,true);
            }else if(lv>=PlayerProfile.MAX_LEVEL){
                outlined(c,"MAXIMUM",WIDTH/2,at+50,30,GOLD,INK,3,heavy,Paint.Align.CENTER);
                text(c,"Lv. 20 erreicht",WIDTH/2,at+84,16,WHITE,bold,Paint.Align.CENTER);
                modalButton(c,38,bottom-67,324,48,"Maximum",CONFIRM,false,true);
            }else{
                outlined(c,"Lv. "+lv+"  →  Lv. "+(lv+1),WIDTH/2,at+40,26,WHITE,INK,2.5f,heavy,Paint.Align.CENTER);
                int need=card.upgradeEssence(lv),cost=card.upgradeGold(lv);
                float rowY=at+60;
                upgradeRow(c,34,rowY,"Kartenessenz",profile.essence[selectedCard]+" / "+need,profile.essence[selectedCard]>=need);
                upgradeRow(c,34,rowY+61,"Goldkosten",String.format(Locale.GERMANY,"%,d",cost),profile.gold>=cost);
                text(c,"Dein Gold: "+String.format(Locale.GERMANY,"%,d",profile.gold),WIDTH/2,rowY+132,14,MUTED,bold,Paint.Align.CENTER);
                if(!notice.isEmpty())wrap(c,notice,WIDTH/2,bottom-88,330,14,notice.startsWith("Upgrade erfolgreich")?MINT:GOLD,bold,Paint.Align.CENTER,1,16);
                else if(!profile.canUpgrade(selectedCard))text(c,"Nicht genug Ressourcen",WIDTH/2,bottom-88,14,0xffffb1ae,bold,Paint.Align.CENTER);
                modalButton(c,38,bottom-67,324,48,"Bestätigen",CONFIRM,profile.canUpgrade(selectedCard),true);
            }
        }else{
            float tabY=y+151;
            infoTabButton(c,31,tabY,162,39,"Allgemeine Info",TAB_GENERAL,infoTab==0);
            infoTabButton(c,207,tabY,162,39,"Werteblatt",TAB_STATS,infoTab==1);
            float at=tabY+56;
            if(infoTab==0){
                text(c,"HINTERGRUND",35,at,13,GOLD,heavy,Paint.Align.LEFT);
                float after=wrap(c,card.lore,35,at+22,330,15,WHITE,regular,Paint.Align.LEFT,5,20);
                float rowY=after+15;
                generalRow(c,"Seltenheit",card.rarity.label,rowY,card.rarity.color);
                generalRow(c,"Typ",card.type,rowY+35,WHITE);
                generalRow(c,"Einsatz-Essenz",String.valueOf(card.cost),rowY+70,WHITE);
                generalRow(c,"Kartenessenz (Upgrade)",owned&&lv<20?String.valueOf(card.upgradeEssence(lv)):owned?"Maximum":"Gesperrt",rowY+105,WHITE);
                text(c,"ROLLE IM DECK",35,rowY+144,13,GOLD,heavy,Paint.Align.LEFT);
                wrap(c,card.role,35,rowY+167,330,16,WHITE,bold,Paint.Align.LEFT,2,20);
            }else{
                String[][] stats=card.stats(Math.max(1,lv));
                float rowH=Math.min(34,Math.max(19,(bottom-at-15)/stats.length));
                for(int i=0;i<stats.length;i++){
                    float yy=at+i*rowH;
                    if(i%2==0)round(c,28,yy-5,372,yy+rowH-6,3,0xff233a71);
                    text(c,stats[i][0],36,yy+rowH*.60f,12,MUTED,bold,Paint.Align.LEFT);
                    text(c,stats[i][1],364,yy+rowH*.60f,12.5f,WHITE,bold,Paint.Align.RIGHT);
                }
            }
        }
    }

    private void generalRow(Canvas c,String label,String value,float y,int ink){
        line(c,35,y-13,365,y-13,1.1f,0xff3f5b96);
        text(c,label,35,y+7,13,MUTED,bold,Paint.Align.LEFT);
        text(c,value,365,y+7,14,ink,bold,Paint.Align.RIGHT);
    }
    private void upgradeRow(Canvas c,float x,float y,String label,String value,boolean enough){
        panel(c,x,y,332,51,7,0xff253b71,0xff667fae);
        text(c,label,x+12,y+19,12,MUTED,bold,Paint.Align.LEFT);
        text(c,value,x+320,y+36,21,enough?MINT:0xffffa7a4,heavy,Paint.Align.RIGHT);
    }
    private void closeButton(Canvas c,float x,float y){
        panel(c,x,y,31,31,6,0xff3d528a,0xffa3bde5);
        line(c,x+9,y+9,x+22,y+22,2.5f,WHITE);line(c,x+22,y+9,x+9,y+22,2.5f,WHITE);
        modalHits.add(new Hit(x,y,x+31,y+31,CLOSE));
    }
    private void modalButton(Canvas c,float x,float y,float w,float hh,String label,int action,boolean enabled,boolean primary){
        int bg=!enabled?0xff43516c:primary?0xffdba33f:0xff356aab;
        int edge=!enabled?0xff68768f:primary?0xffffe798:0xff9edbff;
        panel(c,x,y,w,hh,9,bg,edge);
        outlined(c,label,x+w/2,y+hh*.64f,17,enabled?WHITE:0xffa9b5ce,INK,1.8f,heavy,Paint.Align.CENTER);
        if(enabled)modalHits.add(new Hit(x,y,x+w,y+hh,action));
    }
    private void infoTabButton(Canvas c,float x,float y,float w,float hh,String label,int action,boolean active){
        panel(c,x,y,w,hh,7,active?0xff467caa:0xff243962,active?MINT:0xff617aa6);
        text(c,label,x+w/2,y+25,13,active?WHITE:MUTED,heavy,Paint.Align.CENTER);
        modalHits.add(new Hit(x,y,x+w,y+hh,action));
    }
    private float wrap(Canvas c,String value,float x,float baseline,float maxWidth,float size,int ink,Typeface font,Paint.Align align,int maxLines,float step){
        p.setTypeface(font);p.setTextSize(size);
        String remaining=value.trim();float at=baseline;
        for(int n=0;n<maxLines&&!remaining.isEmpty();n++){
            if(p.measureText(remaining)<=maxWidth){text(c,remaining,x,at,size,ink,font,align);return at;}
            int fit=0;
            while(fit<remaining.length()&&p.measureText(remaining.substring(0,fit+1))<=maxWidth)fit++;
            fit=Math.max(1,fit);
            if(n==maxLines-1){
                String tail=remaining.substring(0,fit).trim()+"…";
                while(p.measureText(tail)>maxWidth&&tail.length()>1)tail=tail.substring(0,tail.length()-2)+"…";
                text(c,tail,x,at,size,ink,font,align);return at;
            }
            int space=remaining.lastIndexOf(' ',fit);
            int hyphen=remaining.lastIndexOf('-',fit-1);
            int cut=Math.max(space,hyphen+1);
            if(cut<=0)cut=fit;
            text(c,remaining.substring(0,cut).trim(),x,at,size,ink,font,align);
            remaining=remaining.substring(cut).trim();at+=step;
        }
        return at;
    }

    private void drawRotatingCube(Canvas c,float angle,float radius) {
        float[][] v = {{-1,-1,-1},{1,-1,-1},{1,1,-1},{-1,1,-1},
                       {-1,-1,1},{1,-1,1},{1,1,1},{-1,1,1}};
        float[][] projected = new float[8][3];
        float ca=(float)Math.cos(angle),sa=(float)Math.sin(angle);
        float cp=.91f,sp=-.4146f;
        for(int i=0;i<8;i++){
            float x=v[i][0]*ca+v[i][2]*sa;
            float z=-v[i][0]*sa+v[i][2]*ca;
            float y=v[i][1]*cp-z*sp;
            z=v[i][1]*sp+z*cp;
            projected[i][0]=x*radius*.68f; projected[i][1]=y*radius*.68f; projected[i][2]=z;
        }
        int[][] faces={{0,1,2,3},{4,5,6,7},{0,4,7,3},{1,5,6,2},{0,1,5,4},{3,2,6,7}};
        int[] cols={0xff158998,0xff45e1cf,0xff086d83,0xff2fb5bb,0xfff6d373,0xff205564};
        Integer[] order={0,1,2,3,4,5};
        Arrays.sort(order,(a,b)->Float.compare(depth(projected,faces[a]),depth(projected,faces[b])));
        for(int face:order){
            float[] pts=new float[8];
            float mx=0,my=0;
            for(int j=0;j<4;j++){float[] z=projected[faces[face][j]];pts[j*2]=z[0];pts[j*2+1]=z[1];mx+=z[0];my+=z[1];}
            poly(c,pts,cols[face]);
            strokePoly(c,pts,0xff0a3544,3);
            mx/=4;my/=4; float[] inset=new float[8];
            for(int j=0;j<4;j++){inset[j*2]=mx+(pts[j*2]-mx)*.64f;inset[j*2+1]=my+(pts[j*2+1]-my)*.64f;}
            poly(c,inset,face==4?0xfffceaad:0x355affed);
            strokePoly(c,inset,0x70285b68,1.4f);
        }
    }
    private float depth(float[][] v,int[] face){float d=0;for(int i:face)d+=v[i][2];return d/4;}

    private void level(Canvas c,float x,float y,float w,float hh) {
        panel(c,x,y,w,hh,7,0xff273f76,0xff97c6ff);
        poly(c,new float[]{x+5,y+5,x+w-5,y+5,x+w-5,y+hh-11,x+w/2,y+hh-3,x+5,y+hh-11},0xff405d9e);
        text(c,"LVL",x+w/2,y+15,9,0xffb3e1ef,bold,Paint.Align.CENTER);
        outlined(c,String.valueOf(profile.level),x+w/2,y+36,23,WHITE,INK,2.4f,heavy,Paint.Align.CENTER);
    }
    private void xp(Canvas c,float x,float y,float w,float hh) {
        panel(c,x,y,w,hh,7,0xf21a2d68,0xff7098e0);
        text(c,"XP",x+9,y+15,11,MINT,bold,Paint.Align.LEFT);
        text(c,profile.xp+"/"+profile.xpRequired,x+w-8,y+15,10,WHITE,bold,Paint.Align.RIGHT);
        round(c,x+8,y+24,x+w-8,y+39,4,0xff071c2a);
        float fill=(w-20)*Math.min(1f,Math.max(0f,profile.xp/(float)Math.max(1,profile.xpRequired)));
        if(fill>0)round(c,x+10,y+26,x+10+fill,y+37,3,BLUE);
        line(c,x+10,y+25,x+w-10,y+25,1.2f,0xff62838b);
        for(int i=1;i<=3;i++)line(c,x+10+(w-20)*i/4,y+29,x+10+(w-20)*i/4,y+34,1,0xff27495d);
    }
    private void currency(Canvas c,float x,float y,float w,float hh,boolean gold,int amount) {
        panel(c,x,y,w,hh,7,0xf21a2d68,0xff7098e0);
        if(gold) coin(c,x+20,y+24,12); else ruby(c,x+20,y+24,12);
        text(c,gold?"GOLD":"RUBINE",x+37,y+16,10,MUTED,bold,Paint.Align.LEFT);
        outlined(c,String.format(Locale.GERMANY,"%,d",amount),x+36,y+37,amount>9999?16:19,WHITE,0xff0c183d,1.8f,heavy,Paint.Align.LEFT);
    }
    private void profile(Canvas c,float y) {
        panel(c,14,y,372,89,10,0xf2253770,0xff759fff);
        // Eigener kubischer Avatar, Spielername und Sieg-Kronen.
        panel(c,22,y+10,62,69,7,0xff3d5499,0xffafc6ff);
        isoCube(c,53,y+42,19,0xfff5d177,0xff38d4c3,0xff116b85);
        outlined(c,profile.name,96,y+30,22,WHITE,0xff14234d,2.2f,heavy,Paint.Align.LEFT);
        crown(c,108,y+56,13);
        text(c,profile.wins+" Siege",126,y+62,14,0xfffce0a7,bold,Paint.Align.LEFT);
        line(c,232,y+12,232,y+77,1.2f,0xff6984bf);
        banner(c,271,y+35,20);
        text(c,"BANNER",271,y+73,10,MUTED,bold,Paint.Align.CENTER);
        line(c,309,y+12,309,y+77,1.2f,0xff6984bf);
        panel(c,321,y+25,50,45,7,0xff415d98,0xffa9c5ff);
        gear(c,346,y+47,13);
    }
    private void arena(Canvas c,float y) {
        // Original sign beneath the floating collectible arena model.
        panel(c,47,y,306,65,11,0xf0232d55,0xffcba75d);
        line(c,66,y+4,334,y+4,2,0xfff7ce75);
        text(c,"STADION",WIDTH/2,y+20,11,0xfff5ce78,heavy,Paint.Align.CENTER);
        outlined(c,"Ausbildungs Lager",WIDTH/2,y+48,23,WHITE,0xff101d37,2.2f,heavy,Paint.Align.CENTER);
    }
    private void battle(Canvas c,float y,float t) {
        // The narrow main action leaves the left and right sides free.
        Path shadow=chamfer(96,y+7,208,60,11);
        color(0xff7b451c);c.drawPath(shadow,p);
        Path button=chamfer(96,y,208,60,11);
        color(GOLD);
        p.setShader(new LinearGradient(0,y,0,y+60,0xffffe894,0xffe8a743,Shader.TileMode.CLAMP));
        c.drawPath(button,p);p.setShader(null);
        stroke(c,button,0xfffff1b1,2.4f);
        Path inset=chamfer(102,y+5,196,48,8);
        stroke(c,inset,0x90fff9cb,1.5f);
        line(c,108,y+56,292,y+56,2,0xffa56b20);
        swords(c,127,y+30,15,0xff49353a);
        outlined(c,"KÄMPFEN",214,y+39,24,WHITE,0xff80501e,2.6f,heavy,Paint.Align.CENTER);
        float pulse=(float)(.5+.5*Math.sin(t*2.15f));
        line(c,115,y+5,285,y+5,1.9f,((int)(85+60*pulse)<<24)|0x00fff7c0);
    }
    private void nav(Canvas c,float y) {
        gradientRect(c,0,y+7,WIDTH,h,0xff22396e,0xff111932);
        line(c,0,y+7,WIDTH,y+7,3,0xff7ea8db);
        String[] names={"Start","Karten","Clans","Shop","Event"};
        for(int i=0;i<5;i++){
            float x=8+i*78;
            boolean selected=i==page;
            if(selected){
                panel(c,x,y-4,72,76,10,0xff406fa9,0xffa3ffdf);
                line(c,x+13,y,x+59,y,2,0xffcbfff1);
            } else {
                panel(c,x,y+11,72,61,8,0xff293a69,0xff5672a6);
            }
            int ink=selected?0xff93ffe2:0xffbfd3f2;
            float cy=y+(selected?26:30);
            switch(i){
                case 0: homeIcon(c,x+36,cy,17,ink);break;
                case 1: cardsIcon(c,x+36,cy,17,ink);break;
                case 2: shieldIcon(c,x+36,cy,16,ink);break;
                case 3: shopIcon(c,x+36,cy,16,ink);break;
                case 4: eventIcon(c,x+36,cy,16,ink);break;
            }
            outlined(c,names[i],x+36,y+62,13,selected?WHITE:MUTED,0xff122042,1.3f,bold,Paint.Align.CENTER);
        }
    }
    private void eventIcon(Canvas c,float x,float y,float r,int ink) {
        // A little voxel calendar with a festival star, not a profile.
        panel(c,x-r*.86f,y-r*.65f,r*1.72f,r*1.42f,3,0xff647db4,ink);
        fill(c,x-r*.52f,y-r*.95f,x-r*.25f,y-r*.3f,ink);
        fill(c,x+r*.25f,y-r*.95f,x+r*.52f,y-r*.3f,ink);
        float[] star={x,y-r*.22f,x+r*.18f,y+r*.08f,x+r*.52f,y+r*.13f,x+r*.26f,y+r*.36f,x+r*.33f,y+r*.68f,x,y+r*.52f,x-r*.33f,y+r*.68f,x-r*.26f,y+r*.36f,x-r*.52f,y+r*.13f,x-r*.18f,y+r*.08f};
        poly(c,star,0xffffcf67);
    }

    // Originale, pixelig-kantige Vektor-Icons – keine übernommenen Spielgrafiken.
    private void coin(Canvas c,float x,float y,float r) {
        octagon(c,x+1,y+1,r,0xff6a4520);octagon(c,x,y,r,0xffc48b2d);
        octagon(c,x,y,r*.84f,GOLD);octagon(c,x,y,r*.59f,0xffe4a941);
        line(c,x-3,y-5,x+4,y-5,1.7f,0xffffefb8);line(c,x-5,y-3,x-5,y+3,1.5f,0xffffefb8);
        round(c,x-2,y-5,x+2,y+5,1,0xfff9d66b);
    }
    private void ruby(Canvas c,float x,float y,float r) {
        poly(c,new float[]{x-r*.72f,y-r,x+r*.72f,y-r,x+r,y-r*.05f,x,y+r,x-r,y-r*.05f},0xffbc2d53);
        poly(c,new float[]{x-r*.72f,y-r,x+r*.72f,y-r,x+r*.38f,y-r*.05f,x-r*.38f,y-r*.05f},0xffff9aaf);
        poly(c,new float[]{x-r,y-r*.05f,x-r*.38f,y-r*.05f,x,y+r},0xffff537b);
        poly(c,new float[]{x+r,y-r*.05f,x+r*.38f,y-r*.05f,x,y+r},0xffd8355e);
        poly(c,new float[]{x-r*.38f,y-r*.05f,x+r*.38f,y-r*.05f,x,y+r},0xffee416d);
    }
    private void crown(Canvas c,float x,float y,float r) {
        float[] v={x-r,y-r*.52f,x-r*.42f,y-r*.08f,x,y-r*.82f,x+r*.42f,y-r*.08f,x+r,y-r*.52f,x+r*.70f,y+r*.53f,x-r*.70f,y+r*.53f};
        poly(c,v,GOLD);strokePoly(c,v,0xff754b28,1);
        line(c,x-r*.66f,y+r*.34f,x+r*.66f,y+r*.34f,1.5f,0xffdf9634);
    }
    private void banner(Canvas c,float x,float y,float r) {
        line(c,x-r-3,y-r-4,x+r+3,y-r-4,2.6f,GOLD);
        poly(c,new float[]{x-r,y-r,x+r,y-r,x+r,y+r,x,y+r*.55f,x-r,y+r},0xff266b80);
        strokePoly(c,new float[]{x-r,y-r,x+r,y-r,x+r,y+r,x,y+r*.55f,x-r,y+r},GOLD,1.8f);
        isoCube(c,x,y-1,r*.48f,GOLD,0xffd5fff3,0xff3896a1);
    }
    private void gear(Canvas c,float x,float y,float r) {
        float[] pts=new float[16*2];
        for(int i=0;i<16;i++){
            double a=i*Math.PI/8;float rr=(i%2==0?r:r*.73f);
            pts[2*i]=x+rr*(float)Math.cos(a);pts[2*i+1]=y+rr*(float)Math.sin(a);
        }
        poly(c,pts,0xffd1e4e6);circle(c,x,y,r*.36f,0xff25475c);
    }
    private void fort(Canvas c,float x,float y,float r,int ink) {
        poly(c,new float[]{x-r,y-r*.7f,x-r*.62f,y-r*.7f,x-r*.62f,y-r*.30f,x-r*.22f,y-r*.30f,
            x-r*.22f,y-r*.7f,x+r*.22f,y-r*.7f,x+r*.22f,y-r*.30f,x+r*.62f,y-r*.30f,
            x+r*.62f,y-r*.7f,x+r,y-r*.7f,x+r,y+r*.75f,x-r,y+r*.75f},ink);
        round(c,x-r*.3f,y+r*.12f,x+r*.3f,y+r*.78f,2,INK);
        fill(c,x-r*.6f,y-r*.02f,x-r*.38f,y+r*.18f,INK);
        fill(c,x+r*.38f,y-r*.02f,x+r*.6f,y+r*.18f,INK);
    }
    private void swords(Canvas c,float x,float y,float r,int ink) {
        for(int sign:new int[]{-1,1}){
            c.save();c.translate(x,y);c.rotate(sign*42);
            poly(c,new float[]{-3,-r+3,0,-r-3,3,-r+3,3,r*.24f,-3,r*.24f},ink);
            fill(c,-8,r*.23f,8,r*.38f,ink);
            fill(c,-2,r*.38f,2,r*.78f,ink);fill(c,-4,r*.78f,4,r*.97f,ink);
            c.restore();
        }
    }
    private void isoCube(Canvas c,float x,float y,float r,int top,int left,int right) {
        poly(c,new float[]{x,y-r,x+r,y-r*.46f,x,y+r*.08f,x-r,y-r*.46f},top);
        poly(c,new float[]{x-r,y-r*.46f,x,y+r*.08f,x,y+r*1.10f,x-r,y+r*.57f},left);
        poly(c,new float[]{x,y+r*.08f,x+r,y-r*.46f,x+r,y+r*.57f,x,y+r*1.10f},right);
        line(c,x,y+r*.08f,x,y+r*1.10f,1.0f,0x7710293e);
    }
    private void homeIcon(Canvas c,float x,float y,float r,int ink) {
        poly(c,new float[]{x-r,y-r*.12f,x,y-r*.92f,x+r,y-r*.12f,x+r*.75f,y-r*.12f,x+r*.75f,y+r*.80f,x-r*.75f,y+r*.80f,x-r*.75f,y-r*.12f},ink);
        fill(c,x-r*.2f,y+r*.20f,x+r*.2f,y+r*.82f,0xff24565b);
    }
    private void cardsIcon(Canvas c,float x,float y,float r,int ink) {
        c.save();c.translate(x,y);c.rotate(-15);round(c,-r*.78f,-r*.78f,r*.26f,r*.82f,2,0xff426171);c.restore();
        c.save();c.translate(x,y);c.rotate(11);round(c,-r*.40f,-r*.83f,r*.70f,r*.83f,2,ink);
        isoCube(c,r*.15f,-r*.08f,r*.35f,0xffd6e4e6,0xff5d7b86,0xff314c59);c.restore();
    }
    private void shieldIcon(Canvas c,float x,float y,float r,int ink) {
        poly(c,new float[]{x-r*.86f,y-r*.8f,x+r*.86f,y-r*.8f,x+r*.72f,y+r*.22f,x,y+r*.92f,x-r*.72f,y+r*.22f},ink);
        poly(c,new float[]{x-r*.47f,y-r*.47f,x+r*.47f,y-r*.47f,x+r*.36f,y+r*.16f,x,y+r*.53f,x-r*.36f,y+r*.16f},0xff243f50);
        line(c,x,y-r*.36f,x,y+r*.24f,2,ink);line(c,x-r*.28f,y-r*.07f,x+r*.28f,y-r*.07f,2,ink);
    }
    private void shopIcon(Canvas c,float x,float y,float r,int ink) {
        round(c,x-r*.73f,y-r*.14f,x+r*.73f,y+r*.73f,2,ink);
        poly(c,new float[]{x-r*.95f,y-r*.12f,x-r*.57f,y-r*.77f,x+r*.57f,y-r*.77f,x+r*.95f,y-r*.12f},ink);
        for(int i=-1;i<=1;i++)line(c,x+i*r*.38f,y-r*.76f,x+i*r*.55f,y-r*.13f,2,0xff375362);
        fill(c,x-r*.24f,y+r*.18f,x+r*.24f,y+r*.74f,0xff375362);
    }
    private void personIcon(Canvas c,float x,float y,float r,int ink) {
        round(c,x-r*.43f,y-r*.86f,x+r*.43f,y-r*.04f,3,ink);
        poly(c,new float[]{x-r*.75f,y+r*.80f,x-r*.71f,y+r*.28f,x-r*.28f,y+r*.04f,x+r*.28f,y+r*.04f,x+r*.71f,y+r*.28f,x+r*.75f,y+r*.80f},ink);
    }

    // Zeichen-Helfer: eigene, gefaste Paneele und gut lesbare Kontraste.
    private Path chamfer(float x,float y,float w,float hh,float a) {
        return path(new float[]{x+a,y,x+w-a,y,x+w,y+a,x+w,y+hh-a,x+w-a,y+hh,x+a,y+hh,x,y+hh-a,x,y+a});
    }
    private void panel(Canvas c,float x,float y,float w,float hh,float a,int base,int edge) {
        color(0xba070c28);c.drawPath(chamfer(x,y+4,w,hh,a),p);
        Path box=chamfer(x,y,w,hh,a);
        color(base);c.drawPath(box,p);stroke(c,box,edge,2.0f);
        line(c,x+a+2,y+2,x+w-a-2,y+2,1.5f,0x72ffffff);
    }
    private void color(int col){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(col);}
    private void fill(Canvas c,float l,float t,float r,float b,int col){color(col);c.drawRect(l,t,r,b,p);}
    private void round(Canvas c,float l,float t,float r,float b,float radius,int col){
        color(col);c.drawRoundRect(new RectF(l,t,r,b),radius,radius,p);
    }
    private void circle(Canvas c,float x,float y,float r,int col){color(col);c.drawCircle(x,y,r,p);}
    private void square(Canvas c,float x,float y,float r,int col,float deg){
        c.save();c.rotate(deg,x,y);fill(c,x-r,y-r,x+r,y+r,col);c.restore();
    }
    private void line(Canvas c,float x,float y,float x2,float y2,float w,int col){
        color(col);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,x2,y2,p);
    }
    private void gradientRect(Canvas c,float l,float t,float r,float b,int a,int end){
        color(0xffffffff);p.setShader(new LinearGradient(0,t,0,b,a,end,Shader.TileMode.CLAMP));
        c.drawRect(l,t,r,b,p);p.setShader(null);
    }
    private Path path(float[] pts){
        Path q=new Path();q.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)q.lineTo(pts[i],pts[i+1]);q.close();return q;
    }
    private void poly(Canvas c,float[] pts,int col){color(col);c.drawPath(path(pts),p);}
    private void strokePoly(Canvas c,float[] pts,int col,float width){stroke(c,path(pts),col,width);}
    private void stroke(Canvas c,Path q,int col,float width){
        color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(q,p);p.setStyle(Paint.Style.FILL);
    }
    private void octagon(Canvas c,float x,float y,float r,int col){
        float[] pts=new float[16];for(int i=0;i<8;i++){double a=Math.PI/8+i*Math.PI/4;pts[i*2]=x+(float)Math.cos(a)*r;pts[i*2+1]=y+(float)Math.sin(a)*r;}poly(c,pts,col);
    }
    private void text(Canvas c,String s,float x,float baseline,float size,int col,Typeface f,Paint.Align a){
        color(col);p.setTypeface(f);p.setTextSize(size);p.setTextAlign(a);c.drawText(s,x,baseline,p);
    }
    private void outlined(Canvas c,String s,float x,float baseline,float size,int col,int border,float width,Typeface f,Paint.Align a){
        color(border);p.setTypeface(f);p.setTextSize(size);p.setTextAlign(a);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);p.setStrokeJoin(Paint.Join.ROUND);c.drawText(s,x,baseline,p);
        text(c,s,x,baseline,size,col,f,a);
    }
}
