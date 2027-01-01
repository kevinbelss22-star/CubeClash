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
import android.view.WindowInsets;

import java.util.Arrays;
import java.util.Random;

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
    private final PlayerProfile profile = new PlayerProfile();
    private final Typeface heavy = Typeface.create("sans-serif-black", Typeface.BOLD);
    private final Typeface bold = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private final long started = SystemClock.uptimeMillis();
    private final float[][] sparks = new float[44][5];
    private boolean loading = true;
    private boolean renderFailed;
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
        // The activity uses a software Canvas, avoiding an extra offscreen layer.
        setContentDescription("Cube Clash wird geladen.");
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = false;
        world = BitmapFactory.decodeResource(getResources(), R.drawable.training_camp, options);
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
            post(() -> setContentDescription("Cube Clash. Level " + profile.level + ", " + profile.xp + " von " +
                profile.xpRequired + " XP, " + profile.gold + " Gold, " + profile.rubies +
                " Rubine. Spieler, " + profile.wins + " Siege. Banner. Stadion Ausbildungs Lager. " +
                "Kämpfen. Start ausgewählt. Karten, Clans, Shop, Profil und Einstellungen sind noch ohne Funktion."));
        }
        canvas.save();
        canvas.scale(scale, scale);
        if (loading) {
            drawLoading(canvas, elapsed, progress);
        } else {
            drawLobby(canvas);
        }
        canvas.restore();
        // Das Menü ist statisch, somit arbeitet die Render-Schleife nur beim Laden.
        if (loading) postInvalidateOnAnimation();
    }

    private void drawLobby(Canvas c) {
        background(c, false, 0);
        gradientRect(c, 0, 0, WIDTH, Math.min(240, h * .31f), 0xef071725, 0x00071725);
        gradientRect(c, 0, h - 300, WIDTH, h, 0x00071119, 0xff07131e);
        float y = Math.max(19, topSafe + 10);
        // Ressourcen ganz oben: Level, XP, Gold, Rubine.
        level(c, 14, y, 46, 48);
        xp(c, 66, y, 105, 48);
        currency(c, 177, y, 101, 48, true, profile.gold);
        currency(c, 284, y, 102, 48, false, profile.rubies);
        profile(c, y+62);

        float navY = h - Math.max(0, bottomSafe) - 78;
        float battleY = navY - 83;
        float arenaY = battleY - 83;
        arena(c, arenaY);
        battle(c, battleY);
        nav(c, navY);
    }

    private void background(Canvas c, boolean splash, float elapsed) {
        fill(c, 0, 0, WIDTH, h, INK);
        if (world == null) return;
        float s = Math.max(WIDTH/world.getWidth(), h/world.getHeight());
        if (splash) s *= 1.07f + 0.008f*(float)Math.sin(elapsed*.9f);
        float w=world.getWidth()*s, hh=world.getHeight()*s;
        float l=(WIDTH-w)*.55f;
        float t=(h-hh)*.50f;
        color(0xffffffff);
        c.drawBitmap(world, null, new RectF(l,t,l+w,t+hh), p);
        if(splash) {
            fill(c,0,0,WIDTH,h,0x99051522);
            gradientRect(c,0,0,WIDTH,h*.70f,0xae051321,0x00102538);
            gradientRect(c,0,h*.48f,WIDTH,h,0x00091c2f,0xff07141e);
        }
    }

    private void drawLoading(Canvas c, float t, float progress) {
        background(c,true,t);
        for(float[] s : sparks) {
            float x=s[0]+(float)Math.sin(t*.65f+s[4])*13;
            float y=h-((s[1]*h+t*s[2])%h);
            int alpha=(int)(70+100*(.5+.5*Math.sin(t*2+s[4])));
            int shade=s[3]>3?GOLD:MINT;
            square(c,x,y,s[3],(alpha<<24)|(shade&0xffffff),t*25+s[4]*30);
        }
        float cy=h*.30f + 8*(float)Math.sin(t*2.5);
        // Leuchtender, rotierender Würfel und einzelne Voxelpartikel.
        for(int i=6;i>=1;i--) circle(c, WIDTH/2, cy, 38+i*13, ((7-i)*5<<24)|0x2adad0);
        c.save(); c.translate(WIDTH/2,cy);
        drawRotatingCube(c,t*1.55f,55);
        c.restore();
        outlined(c,"CUBE",WIDTH/2,cy+110,61,WHITE,0xff061d2b,6,heavy,Paint.Align.CENTER);
        outlined(c,"CLASH",WIDTH/2,cy+158,53,GOLD,0xff061d2b,6,heavy,Paint.Align.CENTER);
        line(c,112,cy+176,288,cy+176,1.7f,0x7770f5d0);

        float barY=Math.min(h-Math.max(bottomSafe+74,96),h*.80f);
        text(c, "Spiel wird geladen", WIDTH/2, barY-24, 15, WHITE, bold, Paint.Align.CENTER);
        panel(c,44,barY,312,21,6,0xff152837,0xff537383);
        float q=progress*progress*(3-2*progress);
        float bw=300*q;
        if (bw>0.5f) {
            color(MINT);
            p.setShader(new LinearGradient(50,0,350,0,0xff2bafb1,0xff8effd8,Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(50,barY+5,50+bw,barY+16),3,3,p);
            p.setShader(null);
            if(bw>14) line(c,52,barY+6,48+bw,barY+6,1.5f,0xa0e8fff5);
        }
        text(c,Math.min(100,(int)(q*100))+" %",WIDTH/2,barY+44,14,MUTED,bold,Paint.Align.CENTER);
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
        panel(c,x,y,w,hh,7,0xff16354c,0xff6a91ac);
        poly(c,new float[]{x+5,y+5,x+w-5,y+5,x+w-5,y+hh-11,x+w/2,y+hh-3,x+5,y+hh-11},0xff224d66);
        text(c,"LVL",x+w/2,y+15,9,0xffb3e1ef,bold,Paint.Align.CENTER);
        outlined(c,String.valueOf(profile.level),x+w/2,y+36,23,WHITE,INK,2.4f,heavy,Paint.Align.CENTER);
    }
    private void xp(Canvas c,float x,float y,float w,float hh) {
        panel(c,x,y,w,hh,7,0xf21a3649,0xff4b6c81);
        text(c,"XP",x+9,y+15,11,MINT,bold,Paint.Align.LEFT);
        text(c,profile.xp+"/"+profile.xpRequired,x+w-8,y+15,10,WHITE,bold,Paint.Align.RIGHT);
        round(c,x+8,y+24,x+w-8,y+39,4,0xff071c2a);
        float fill=(w-20)*Math.min(1f,Math.max(0f,profile.xp/(float)Math.max(1,profile.xpRequired)));
        if(fill>0)round(c,x+10,y+26,x+10+fill,y+37,3,BLUE);
        line(c,x+10,y+25,x+w-10,y+25,1.2f,0xff62838b);
        for(int i=1;i<=3;i++)line(c,x+10+(w-20)*i/4,y+29,x+10+(w-20)*i/4,y+34,1,0xff27495d);
    }
    private void currency(Canvas c,float x,float y,float w,float hh,boolean gold,int amount) {
        panel(c,x,y,w,hh,7,0xf21a3649,0xff4b6c81);
        if(gold) coin(c,x+20,y+24,12); else ruby(c,x+20,y+24,12);
        text(c,gold?"GOLD":"RUBINE",x+37,y+16,10,MUTED,bold,Paint.Align.LEFT);
        text(c,String.valueOf(amount),x+37,y+37,20,WHITE,heavy,Paint.Align.LEFT);
    }
    private void profile(Canvas c,float y) {
        panel(c,14,y,372,89,10,0xf3122d40,0xff5c798a);
        // Eigener kubischer Avatar, Spielername und Sieg-Kronen.
        round(c,22,y+10,84,y+79,7,0xff233f52);
        isoCube(c,53,y+42,19,0xfff5d177,0xff38d4c3,0xff116b85);
        text(c,profile.name,96,y+30,22,WHITE,heavy,Paint.Align.LEFT);
        crown(c,108,y+56,13);
        text(c,profile.wins+" Siege",126,y+62,14,0xfffce0a7,bold,Paint.Align.LEFT);
        line(c,232,y+12,232,y+77,1.2f,0xff466575);
        banner(c,271,y+35,20);
        text(c,"BANNER",271,y+73,10,MUTED,bold,Paint.Align.CENTER);
        line(c,309,y+12,309,y+77,1.2f,0xff466575);
        panel(c,321,y+25,50,45,7,0xff25475c,0xff698795);
        gear(c,346,y+47,13);
    }
    private void arena(Canvas c,float y) {
        // Das Stadion ist eine eigenständige Beschilderung auf der Voxel-Landschaft.
        panel(c,34,y,332,70,10,0xf0182e3b,0xffb69b54);
        line(c,52,y+4,348,y+4,1.5f,0xfff7ce75);
        fort(c,67,y+37,19,GOLD);
        text(c,"STADION",99,y+23,11,0xfff0cc78,bold,Paint.Align.LEFT);
        text(c,"Ausbildungs Lager",99,y+50,23,WHITE,heavy,Paint.Align.LEFT);
    }
    private void battle(Canvas c,float y) {
        Path shadow=chamfer(37,y+6,326,64,10);
        color(0xff563719);c.drawPath(shadow,p);
        Path button=chamfer(37,y,326,64,10);
        color(GOLD);
        p.setShader(new LinearGradient(0,y,0,y+64,0xffffe490,0xffe6a93d,Shader.TileMode.CLAMP));
        c.drawPath(button,p);p.setShader(null);
        stroke(c,button,0xfffff1b1,2.0f);
        Path inset=chamfer(43,y+5,314,50,7);
        stroke(c,inset,0x75fff9cb,1.4f);
        line(c,48,y+60,350,y+60,2,0xffb07525);
        swords(c,104,y+32,20,0xff263a46);
        text(c,"KÄMPFEN",215,y+40,28,0xff172c38,heavy,Paint.Align.CENTER);
    }
    private void nav(Canvas c,float y) {
        fill(c,0,y+9,WIDTH,h,0xff0b1c28);
        line(c,0,y+8,WIDTH,y+8,2,0xff567784);
        String[] names={"Start","Karten","Clans","Shop","Profil"};
        for(int i=0;i<5;i++){
            float x=8+i*78;
            if(i==0){
                panel(c,x,y-2,72,72,9,0xff24565b,0xff79ffe0);
                line(c,x+13,y+1,x+59,y+1,2,0xffa4ffe9);
            }else{
                round(c,x,y+13,x+72,y+69,5,0xff122939);
                if(i<4) line(c,x+75,y+23,x+75,y+62,1,0xff284050);
            }
            int ink=i==0?MINT:0xff91aeba;
            float cy=y+28;
            switch(i){
                case 0: homeIcon(c,x+36,cy,17,ink);break;
                case 1: cardsIcon(c,x+36,cy,17,ink);break;
                case 2: shieldIcon(c,x+36,cy,16,ink);break;
                case 3: shopIcon(c,x+36,cy,16,ink);break;
                case 4: personIcon(c,x+36,cy,16,ink);break;
            }
            text(c,names[i],x+36,y+60,13,i==0?WHITE:MUTED,bold,Paint.Align.CENTER);
        }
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
        color(0x9a030c14);c.drawPath(chamfer(x,y+3,w,hh,a),p);
        Path box=chamfer(x,y,w,hh,a);
        color(base);c.drawPath(box,p);stroke(c,box,edge,1.5f);
        line(c,x+a+2,y+2,x+w-a-2,y+2,1.2f,0x55ffffff);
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
