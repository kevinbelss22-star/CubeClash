package com.cubeclash.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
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
    private final Bitmap arenaArt, forestArt, chestAtlas;
    private final Bitmap combatBoard,combatForestBoard,combatTowerArt,combatUnitArt;
    private CombatEngine combat;
    private long combatFrame,combatNoticeUntil;
    private String combatId="",combatNotice="";
    private boolean combatPaused,combatConfirmSurrender,combatSaveAttempted,combatResultSound;
    private PlayerProfile.MatchResult battleResult;
    private int combatSelected=-1;
    private float dragX,dragY;
    private boolean combatDragging;
    private float fieldLeft,fieldTop,fieldRight,fieldBottom,handTop;
    private final ArrayList<Hit> combatHits=new ArrayList<>();
    private static final int PAUSE_BATTLE=900,RESUME_BATTLE=901,SURRENDER_BATTLE=902,CONFIRM_SURRENDER=903,RETURN_BATTLE=904,RETRY_BATTLE_SAVE=905;
    private static final int BATTLE_HELP=19;
    private GameAudio audio;
    private final Random lootRandom=new java.security.SecureRandom();
    private ChestLoot.Type selectedChest=ChestLoot.Type.EARTH;
    private ChestLoot.Roll chestRoll;
    private long chestStarted;
    private boolean rewardSoundPlayed;
    private int inventoryPage;
    void setAudio(GameAudio audio){this.audio=audio;}
    private void sound(int effect){if(audio!=null)audio.play(effect);}
    private PlayerProfile profile;
    private boolean modeChoice=BuildConfig.DEBUG;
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
    private static final int NONE=0, UPGRADE=2, INFO=3, SLOTS=4, PICK_CARD=5, DEV_TOOLS=6, SETTINGS=7, FILTER=8, ESSENCE_PREVIEW=9, STAGE_ROAD=11, STAGE_TEST=12, STAGE_UNLOCK=13, CHEST_CATALOG=14, CHEST_DETAIL=15, CHEST_REVEAL=16, CHEST_INVENTORY=17, AUDIO_SETTINGS=18;
    private static final int CLOSE=10, OPEN_UPGRADE=11, CONFIRM=13, TAB_GENERAL=14, TAB_STATS=15,
        DECK_ACTION=16, START_NORMAL=17, START_DEV=18, MODE_SWITCH=19,
        GOLD_SMALL=20, GOLD_LARGE=21, RUBY_SMALL=22, RUBY_LARGE=23,
        EMPTY_SLOT=100, ADD_SLOT=200, PICK_ID=300,
        DECK_SELECT=400, SHOW_DECKS=405, SHOW_COLLECTION=406, OPEN_FILTER=407,
        OPEN_DEV=408, CLEAR_FILTER=409, PREVIEW=410, FILTER_TOGGLE=500, TEST_CARD=600, OPEN_STAGE_TEST=700, MY_TOWERS=710, THEIR_TOWERS=720, APPLY_MATCH=730, OPEN_AUDIO=740, TOGGLE_MUSIC=741, TOGGLE_EFFECTS=742, CHEST_TYPE=800, CHEST_OPEN=810, CHEST_ALL=811, CHEST_DONE=812, CHEST_BAG=813, BAG_PREV=814, BAG_NEXT=815;
    private int selectedSlot=-1;
    private boolean collection=false;
    private int filters=0;
    private float cardContentTop;
    private BattleEssence preview;
    private float stageScroll=-1,stageMaxScroll,stageScrollAtDown,roadTop,roadBottom;
    private int myTowers=3,theirTowers=0;
    private long unlockStarted;
    private boolean stageDrag;
    private final String[] filterLabels={"Freigeschaltet","Gesperrt","Einheiten","Zauber","Gebäude","Erde","Gold","Saphir","Upgrade verfügbar","Im aktiven Deck"};
    private final ArrayList<Hit> cardControls=new ArrayList<>();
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
        if(!modeChoice)profile=new PlayerProfile(context);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = false;
        world = BitmapFactory.decodeResource(getResources(), R.drawable.lobby_world, options);
        splashArt = BitmapFactory.decodeResource(getResources(), R.drawable.loading_scene, options);
        arenaArt = BitmapFactory.decodeResource(getResources(), R.drawable.training_arena, options);
        forestArt = BitmapFactory.decodeResource(getResources(), R.drawable.forest_arena, options);
        chestAtlas = BitmapFactory.decodeResource(getResources(), R.drawable.chest_atlas, options);
        combatBoard=BitmapFactory.decodeResource(getResources(), R.drawable.battle_board, options);
        combatForestBoard=BitmapFactory.decodeResource(getResources(), R.drawable.battle_forest, options);
        combatTowerArt=BitmapFactory.decodeResource(getResources(), R.drawable.battle_towers, options);
        combatUnitArt=BitmapFactory.decodeResource(getResources(), R.drawable.battle_units, options);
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
            if(!modeChoice){announcePage();if(profile.pendingStageCelebration)showStageUnlock();else restoreChest();}
        }
        canvas.save();
        canvas.scale(scale, scale);
        if (loading) {
            drawLoading(canvas, elapsed, progress);
        } else if(modeChoice){
            drawModeChoice(canvas,elapsed);
        } else if(combat!=null) {
            drawCombat(canvas);
        } else {
            drawLobby(canvas, elapsed);
        }
        canvas.restore();
        // 24 fps for ambient animation; transitions/loading use frame callbacks.
        if (isShown() && getWindowVisibility() == View.VISIBLE) {
            if (loading || switching || modeChoice || (combat!=null&&!combatPaused&&combat.phase!=CombatEngine.Phase.FINISHED) || (overlay==CHEST_REVEAL&&SystemClock.uptimeMillis()-chestStarted<1500)) postInvalidateOnAnimation();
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
        if(combat!=null)return combatTouch(event.getActionMasked(),x,y);
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=x;downY=y;touchCancelled=false;verticalDrag=false;stageDrag=false;scrollAtDown=cardsScroll;stageScrollAtDown=stageScroll;
                return true;
            case MotionEvent.ACTION_MOVE:
                if(!modeChoice&&overlay==STAGE_ROAD&&downY>=roadTop&&downY<=roadBottom){
                    float dy=y-downY,dx=x-downX;
                    if(stageDrag||(Math.abs(dy)>7&&Math.abs(dy)>Math.abs(dx))){
                        stageDrag=true;stageScroll=Math.max(0,Math.min(stageMaxScroll,stageScrollAtDown-dy));invalidate();
                    }
                    return true;
                }
                if(!modeChoice && overlay==NONE && page==CARDS && !switching && downY>=cardContentTop && downY<navY()-2){
                    float dx=x-downX,dy=y-downY;
                    if(verticalDrag||(Math.abs(dy)>10&&Math.abs(dy)>Math.abs(dx)*1.1f)){
                        verticalDrag=true;cardsScroll=Math.max(0,Math.min(maxScroll,scrollAtDown-dy));invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                touchCancelled=true;return true;
            case MotionEvent.ACTION_UP:
                if(touchCancelled||verticalDrag||stageDrag)return true;
                float dx=x-downX,dy=y-downY;
                boolean tap=Math.abs(dx)<20&&Math.abs(dy)<20;
                if(modeChoice||overlay!=NONE){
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
                    if(tab==0)selectPage(HOME);else if(tab==1)selectPage(CARDS);else if(tab==3)openChestCatalog();
                    performClick();return true;
                }
                if(tap&&page==HOME&&x>=321&&x<=371&&y>=headerY()+87&&y<=headerY()+132){
                    overlay=SETTINGS;notice="";modalHits.clear();invalidate();performClick();return true;
                }
                if(tap&&page==HOME&&x>=8&&x<=91&&y>=navY()-98&&y<=navY()-16){
                    selectedChest=ChestLoot.Type.EARTH;overlay=CHEST_DETAIL;modalHits.clear();notice="";invalidate();performClick();return true;
                }
                if(tap&&page==HOME&&x>=96&&x<=304&&y>=navY()-89&&y<=navY()-22){startCombat();performClick();return true;}
                if(tap&&page==HOME&&x>=47&&x<=353&&y>=navY()-168&&y<=navY()-103){
                    openStageRoad();performClick();return true;
                }
                if(tap&&page==CARDS&&y>headerY()+54&&y<navY()-2){
                    for(Hit hit:cardControls)if(hit.rect.contains(x,y)){
                        cardControl(hit.action);performClick();return true;
                    }
                    if(y<cardContentTop)return true;
                    for(Hit hit:cardHits)if(hit.rect.contains(x,y)){
                        notice="";modalHits.clear();
                        if(hit.action>=EMPTY_SLOT&&hit.action<EMPTY_SLOT+10){
                            selectedSlot=hit.action-EMPTY_SLOT;overlay=PICK_CARD;selectedCard=-1;
                        }else{
                            selectedCard=hit.action;overlay=INFO;infoTab=0;
                            Log.i("CubeClash","Info opened: "+CardCatalog.ALL[selectedCard].id);
                        }
                        invalidate();performClick();break;
                    }
                }
                return true;
            default:return true;
        }
    }

    boolean handleBack(){
        if(loading||modeChoice)return false;
        if(combat!=null){
            if(combat.phase==CombatEngine.Phase.FINISHED){if(battleResult!=null)exitCombat();return true;}
            if(combatConfirmSurrender){combatConfirmSurrender=false;invalidate();}
            else if(combatPaused)resumeCombat();
            else pauseCombat();
            return true;
        }
        if(overlay!=NONE){
            if(overlay==CHEST_REVEAL){finishChest();return true;}
            if(overlay==CHEST_DETAIL||overlay==CHEST_INVENTORY){overlay=CHEST_CATALOG;modalHits.clear();invalidate();return true;}
            if(overlay==AUDIO_SETTINGS){overlay=SETTINGS;modalHits.clear();invalidate();return true;}
            if(overlay==STAGE_UNLOCK){profile.acknowledgeStage();openStageRoad();return true;}
            if(overlay==UPGRADE||overlay==SLOTS)overlay=INFO;else if(overlay==DEV_TOOLS)overlay=SETTINGS;
            else if(overlay==STAGE_TEST)overlay=DEV_TOOLS;else overlay=NONE;
            modalHits.clear();notice="";invalidate();return true;
        }
        if(page==CARDS&&!switching){selectPage(HOME);return true;}
        if(BuildConfig.DEBUG && page==HOME){goToModeChoice();return true;}
        return false;
    }

    private void goToModeChoice(){
        if(!BuildConfig.DEBUG)return;
        modeChoice=true;overlay=NONE;selectedCard=-1;selectedSlot=-1;notice="";
        modalHits.clear();invalidate();
    }

    private void selectMode(boolean dev){
        if(!BuildConfig.DEBUG&&dev)return;
        profile=new PlayerProfile(getContext(),dev);
        modeChoice=false;overlay=NONE;selectedCard=-1;selectedSlot=-1;
        cardsScroll=0;collection=false;filters=0;preview=null;page=HOME;previousPage=HOME;switching=false;notice="";
        Log.i("CubeClash","Mode: "+(profile.development?"DEVELOPMENT":"START"));
        announcePage();modalHits.clear();
        if(profile.pendingStageCelebration)showStageUnlock();else restoreChest();
        invalidate();
    }

    private void openStageRoad(){
        overlay=STAGE_ROAD;stageScroll=-1;modalHits.clear();notice="";
        Log.i("CubeClash","Stage road opened: "+profile.victoryPoints+" points");invalidate();
    }
    private void showStageUnlock(){
        overlay=STAGE_UNLOCK;unlockStarted=SystemClock.uptimeMillis();modalHits.clear();
        Log.i("CubeClash","Stage unlocked: Waldlichtung");invalidate();
    }
    private void modalAction(int action){
        if(modeChoice){
            if(action==START_NORMAL)selectMode(false);
            else if(action==START_DEV&&BuildConfig.DEBUG)selectMode(true);
            return;
        }
        if(action==CLOSE){handleBack();return;}
        if(overlay==BATTLE_HELP){
            if(action==906){overlay=NONE;selectPage(CARDS);}
        }else if(overlay==SETTINGS){
            if(action==OPEN_DEV&&BuildConfig.DEBUG&&profile.development){overlay=DEV_TOOLS;Log.i("CubeClash","Development settings opened");}
            else if(action==MODE_SWITCH)goToModeChoice();
            else if(action==OPEN_AUDIO)overlay=AUDIO_SETTINGS;
        }else if(overlay==AUDIO_SETTINGS){
            if(audio!=null){if(action==TOGGLE_MUSIC)audio.toggleMusic();else if(action==TOGGLE_EFFECTS)audio.toggleEffects();}
        }else if(overlay==CHEST_CATALOG){
            if(action>=CHEST_TYPE&&action<CHEST_TYPE+ChestLoot.Type.values().length){selectedChest=ChestLoot.Type.values()[action-CHEST_TYPE];overlay=CHEST_DETAIL;notice="";}
            else if(action==CHEST_BAG){inventoryPage=0;overlay=CHEST_INVENTORY;}
        }else if(overlay==CHEST_DETAIL){
            if(action==CHEST_ALL)openChestCatalog();
            else if(action==CHEST_OPEN)beginChest();
        }else if(overlay==CHEST_REVEAL){
            if(action==CHEST_DONE)finishChest();
        }else if(overlay==CHEST_INVENTORY){
            if(action==BAG_PREV)inventoryPage=Math.max(0,inventoryPage-1);
            else if(action==BAG_NEXT)inventoryPage++;
        }else if(overlay==FILTER){
            if(action==CLEAR_FILTER)filters=0;
            else if(action>=FILTER_TOGGLE&&action<FILTER_TOGGLE+filterLabels.length)filters^=1<<(action-FILTER_TOGGLE);
            cardsScroll=0;
            Log.i("CubeClash","Collection filters: "+filters+" results "+filteredCount());
        }else if(overlay==ESSENCE_PREVIEW){
            if(action>=TEST_CARD&&action<TEST_CARD+CardCatalog.ALL.length){
                int id=action-TEST_CARD;
                if(profile.deckSlot(id)>=0&&preview.spend(CardCatalog.ALL[id].cost,SystemClock.uptimeMillis()))
                    Log.i("CubeClash","Essence test spent: "+CardCatalog.ALL[id].cost+" balance "+preview.balance());
            }
        }else if(overlay==STAGE_TEST){
            if(!BuildConfig.DEBUG||!profile.development){overlay=NONE;return;}
            if(action>=MY_TOWERS&&action<MY_TOWERS+4)myTowers=action-MY_TOWERS;
            else if(action>=THEIR_TOWERS&&action<THEIR_TOWERS+4)theirTowers=action-THEIR_TOWERS;
            else if(action==APPLY_MATCH){
                PlayerProfile.MatchResult r=profile.testMatch(myTowers,theirTowers);
                if(r!=null){
                    notice=(r.delta>0?"Sieg":r.delta<0?"Niederlage":"Unentschieden")+" · "+(r.actualDelta>0?"+":"")+r.actualDelta+" SP";
                    if(r.gold>0||r.rubies>0)notice+=" · +"+r.gold+" Gold / +"+r.rubies+" Rubine";
                    Log.i("CubeClash","Stage result: "+myTowers+":"+theirTowers+" delta "+r.delta+" points "+profile.victoryPoints);
                    if(r.newStage)showStageUnlock();
                }
            }
        }else if(overlay==DEV_TOOLS){
            if(!BuildConfig.DEBUG||!profile.development){overlay=NONE;return;}
            if(action==OPEN_STAGE_TEST){overlay=STAGE_TEST;notice="";modalHits.clear();invalidate();return;}
            if(action==MODE_SWITCH){goToModeChoice();return;}
            boolean changed=false;
            switch(action){
                case GOLD_SMALL:changed=profile.addTestCurrency(true,1000);break;
                case GOLD_LARGE:changed=profile.addTestCurrency(true,10000);break;
                case RUBY_SMALL:changed=profile.addTestCurrency(false,50);break;
                case RUBY_LARGE:changed=profile.addTestCurrency(false,250);break;
            }
            notice=changed?"Testguthaben hinzugefügt":"Keine Änderung";
            if(changed)Log.i("CubeClash","Development balance: "+profile.gold+" / "+profile.rubies);
        }else if(overlay==PICK_CARD&&action>=PICK_ID&&action<PICK_ID+CardCatalog.ALL.length){
            int id=action-PICK_ID;
            if(profile.addToDeck(id,selectedSlot)){
                Log.i("CubeClash","Deck added: "+CardCatalog.ALL[id].id+" slot "+(selectedSlot+1));
                selectedCard=id;overlay=INFO;infoTab=0;notice="Karte hinzugefügt";
            }
        }else if(overlay==SLOTS&&action>=ADD_SLOT&&action<ADD_SLOT+10&&selectedCard>=0){
            int slot=action-ADD_SLOT;
            if(profile.addToDeck(selectedCard,slot)){
                Log.i("CubeClash","Deck added: "+CardCatalog.ALL[selectedCard].id+" slot "+(slot+1));
                overlay=INFO;notice="Karte hinzugefügt";
            }
        }else if(selectedCard>=0){
            switch(action){
                case OPEN_UPGRADE:overlay=UPGRADE;notice="";Log.i("CubeClash","Upgrade opened: "+CardCatalog.ALL[selectedCard].id);break;
                case TAB_GENERAL:infoTab=0;break;
                case TAB_STATS:infoTab=1;Log.i("CubeClash","Stats opened: "+CardCatalog.ALL[selectedCard].id);break;
                case DECK_ACTION:
                    if(profile.deckSlot(selectedCard)>=0){
                        if(profile.removeFromDeck(selectedCard)){
                            notice="Karte entfernt";
                            Log.i("CubeClash","Deck removed: "+CardCatalog.ALL[selectedCard].id);
                        }
                    }else if(profile.owned(selectedCard)&&profile.deckCount()<10){overlay=SLOTS;notice="";}
                    break;
                case CONFIRM:
                    if(profile.upgrade(selectedCard)){
                        notice="Upgrade erfolgreich!";Log.i("CubeClash","Upgrade success: "+CardCatalog.ALL[selectedCard].id+" Lv."+profile.levels[selectedCard]);
                    }else notice="Nicht genug Ressourcen oder Maximum.";
                    break;
            }
        }
        modalHits.clear();invalidate();
    }

    @Override public boolean performClick() {
        super.performClick();
        sound(0);
        return true;
    }

    private void selectPage(int target) {
        if (target == page || switching) return;
        previousPage = page;
        page = target;
        switchStarted = SystemClock.uptimeMillis();
        switching = true;
        sound(1);
        announcePage();
        invalidate();
    }

    private void announcePage() {
        final String description = page == HOME
                ? "Cube Clash. Start. Level " + profile.level + ", " + profile.xp + " von " + profile.xpRequired
                    + " XP. " + profile.gold + " Gold und " + profile.rubies + " Rubine. "
                    + profile.name + ", " + profile.wins + " Siege, "+profile.victoryPoints+" Siegespunkte, Banner, "+profile.stageName()+", Kämpfen."
                : "Cube Clash. Karten. Deck, "+profile.deckCount()+" von zehn Plätzen. Sammlung, "+profile.ownedCount()+" von "+CardCatalog.ALL.length+" Karten.";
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
        if(overlay==DEV_TOOLS)drawDevTools(c);
        else if(overlay==SETTINGS)drawSettings(c);
        else if(overlay==AUDIO_SETTINGS)drawAudioSettings(c);
        else if(overlay==CHEST_CATALOG)drawChestCatalog(c);
        else if(overlay==CHEST_DETAIL)drawChestDetail(c);
        else if(overlay==CHEST_REVEAL)drawChestReveal(c);
        else if(overlay==CHEST_INVENTORY)drawChestInventory(c);
        else if(overlay==BATTLE_HELP)drawBattleDeckHelp(c);
        else if(overlay==FILTER)drawFilters(c);
        else if(overlay==ESSENCE_PREVIEW)drawEssencePreview(c);
        else if(overlay==STAGE_ROAD)drawStageRoad(c);
        else if(overlay==STAGE_TEST)drawStageTest(c);
        else if(overlay==STAGE_UNLOCK)drawStageUnlock(c);
        else if(overlay==SLOTS||overlay==PICK_CARD)drawDeckPicker(c);
        else if(overlay!=NONE)drawCardOverlay(c);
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
        drawEarthShortcut(c,battleY,time);
        if(BuildConfig.DEBUG&&profile.development){
            panel(c,15,y+157,116,22,5,0xff3e2e54,0xffdd9aff);
            text(c,"DEVELOPMENT",73,y+172,11,0xfff0d7ff,heavy,Paint.Align.CENTER);
        }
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
        Bitmap stageImage=profile.forestUnlocked()?forestArt:arenaArt;
        if(stageImage!=null) {
            float s=Math.min(size/stageImage.getWidth(),size/stageImage.getHeight());
            float aw=stageImage.getWidth()*s, ah=stageImage.getHeight()*s;
            float left=(WIDTH-aw)/2, yy=y+(size-ah)/2;
            color(0xffffffff);
            c.drawBitmap(stageImage,null,new RectF(left,yy,left+aw,yy+ah),p);
        } else {
            isoCube(c,WIDTH/2,top+available/2,Math.min(size/3,58),0xff8ad666,0xff806442,0xff586c88);
        }
    }

    private void cardControl(int action){
        if(action==SHOW_DECKS||action==SHOW_COLLECTION){
            collection=action==SHOW_COLLECTION;cardsScroll=0;
            Log.i("CubeClash","Card section: "+(collection?"COLLECTION":"DECKS"));
        }else if(action>=DECK_SELECT&&action<DECK_SELECT+PlayerProfile.MAX_DECKS){
            if(profile.selectDeck(action-DECK_SELECT)){cardsScroll=0;Log.i("CubeClash","Active deck: "+(profile.activeDeck+1));}
        }else if(action==OPEN_FILTER){overlay=FILTER;modalHits.clear();}
        else if(action==PREVIEW&&profile.deckCount()>0){
            preview=new BattleEssence(BattleEssence.CAP,SystemClock.uptimeMillis(),profile.averageDeckCost());
            overlay=ESSENCE_PREVIEW;modalHits.clear();
            Log.i("CubeClash","Essence test interval: "+BattleEssence.stepForAverage(profile.averageDeckCost())+" ms");
        }
        invalidate();
    }
    private boolean matchesFilter(int id){
        CardCatalog.Card card=CardCatalog.ALL[id];
        int ownership=filters&3, types=filters&28, rarity=filters&224;
        int kind=card.spell()?8:card.type.equals("Gebäude")?16:4;
        if(ownership!=0&&(ownership&(profile.owned(id)?1:2))==0)return false;
        if(types!=0&&(types&kind)==0)return false;
        if(rarity!=0&&(rarity&(32<<card.rarity.rank))==0)return false;
        if((filters&256)!=0&&!profile.canUpgrade(id))return false;
        return (filters&512)==0||profile.deckSlot(id)>=0;
    }
    private int filteredCount(){int n=0;for(int id=0;id<CardCatalog.ALL.length;id++)if(matchesFilter(id))n++;return n;}
    private String decimalOne(double value){return String.format(Locale.GERMANY,"%.1f",value);}
    private String decimalTwo(double value){return String.format(Locale.GERMANY,"%.2f",value);}
    private void sectionTab(Canvas c,float x,float y,float w,String label,boolean active,int action){
        panel(c,x,y,w,44,8,active?0xff285e62:0xee182b48,active?MINT:0xff577893);
        if(active)fill(c,x+12,y+40,x+w-12,y+42,MINT);
        outlined(c,label,x+w/2,y+29,19,active?WHITE:MUTED,INK,1.3f,heavy,Paint.Align.CENTER);
        cardControls.add(new Hit(x,y,x+w,y+44,action));
    }
    private void cardsPage(Canvas c,float y,float nav,float time) {
        cardHits.clear();cardControls.clear();
        sectionTab(c,14,y,181,"Decks",!collection,SHOW_DECKS);
        sectionTab(c,205,y,181,"Sammlung",collection,SHOW_COLLECTION);
        float head=y+53;
        if(collection){
            int count=filteredCount();
            panel(c,14,head,372,56,8,0xf21a3645,0xff639caa);
            text(c,profile.ownedCount()+" / "+CardCatalog.ALL.length+" gesammelt",26,head+22,15,WHITE,heavy,Paint.Align.LEFT);
            text(c,count+" Karten sichtbar",26,head+42,12,MUTED,bold,Paint.Align.LEFT);
            String label=filters==0?"Filter":"Filter · "+Integer.bitCount(filters);
            panel(c,270,head+9,104,38,7,filters==0?0xff34586b:0xff257762,filters==0?0xffa3bcc9:MINT);
            text(c,label,322,head+34,15,WHITE,heavy,Paint.Align.CENTER);
            cardControls.add(new Hit(270,head+9,374,head+47,OPEN_FILTER));
            cardContentTop=head+65;
            final float cw=116,ch=156;
            float total=cardContentTop+Math.max(1,(count+2)/3)*(ch+9)+8;
            maxScroll=Math.max(0,total-(nav-5));cardsScroll=Math.max(0,Math.min(maxScroll,cardsScroll));
            c.save();c.clipRect(0,cardContentTop,WIDTH,nav-3);c.translate(0,-cardsScroll);
            int n=0;
            for(int id=0;id<CardCatalog.ALL.length;id++)if(matchesFilter(id)){
                float x=14+(n%3)*125, yy=cardContentTop+(n/3)*(ch+9);n++;
                drawCard(c,id,x,yy,cw,ch,false);cardHits.add(new Hit(x,yy-cardsScroll,x+cw,yy+ch-cardsScroll,id));
            }
            if(count==0){
                panel(c,14,cardContentTop+12,372,126,9,0xee193642,LINE);
                text(c,"Keine passenden Karten",200,cardContentTop+60,19,WHITE,heavy,Paint.Align.CENTER);
                text(c,"Filter anpassen oder zurücksetzen.",200,cardContentTop+87,13,MUTED,bold,Paint.Align.CENTER);
            }
            c.restore();
        }else{
            for(int i=0;i<PlayerProfile.MAX_DECKS;i++){
                float x=14+i*75.5f;boolean active=i==profile.activeDeck;
                panel(c,x,head,70,53,7,active?0xff69552f:0xee20384b,active?GOLD:0xff648599);
                text(c,"Deck "+(i+1),x+35,head+22,14,active?WHITE:MUTED,heavy,Paint.Align.CENTER);
                text(c,profile.deckCount(i)+"/10",x+35,head+40,12,active?GOLD:MUTED,bold,Paint.Align.CENTER);
                cardControls.add(new Hit(x,head,x+70,head+53,DECK_SELECT+i));
            }
            cardContentTop=head+62;
            final float dw=70,dh=112,gap=8,deckTop=cardContentTop+27;
            float summary=deckTop+2*(dh+gap)+5,total=summary+170;
            maxScroll=Math.max(0,total-(nav-5));cardsScroll=Math.max(0,Math.min(maxScroll,cardsScroll));
            c.save();c.clipRect(0,cardContentTop,WIDTH,nav-3);c.translate(0,-cardsScroll);
            outlined(c,"AKTIVES DECK "+(profile.activeDeck+1),15,deckTop-9,15,GOLD,INK,1.5f,heavy,Paint.Align.LEFT);
            text(c,profile.deckCount()+" / 10 Plätze",384,deckTop-9,14,WHITE,bold,Paint.Align.RIGHT);
            for(int i=0;i<10;i++){
                int id=profile.deck[i];float x=11+(i%5)*77.5f,yy=deckTop+(i/5)*(dh+gap);
                if(profile.owned(id)){drawCard(c,id,x,yy,dw,dh,true);cardHits.add(new Hit(x,yy-cardsScroll,x+dw,yy+dh-cardsScroll,id));}
                else{
                    panel(c,x,yy,dw,dh,8,0xdf172e43,0xff577e94);
                    circle(c,x+dw/2,yy+dh*.42f,16,0xff294b5a);
                    line(c,x+dw/2-9,yy+dh*.42f,x+dw/2+9,yy+dh*.42f,2.4f,MINT);
                    line(c,x+dw/2,yy+dh*.42f-9,x+dw/2,yy+dh*.42f+9,2.4f,MINT);
                    text(c,"Platz "+(i+1),x+dw/2,yy+dh-11,11,MUTED,bold,Paint.Align.CENTER);
                    cardHits.add(new Hit(x,yy-cardsScroll,x+dw,yy+dh-cardsScroll,EMPTY_SLOT+i));
                }
            }
            panel(c,14,summary,372,163,10,0xf0193645,0xff74c6b8);
            text(c,"KAMPFESSENZ",28,summary+23,15,MINT,heavy,Paint.Align.LEFT);
            int count=profile.deckCount();double avg=profile.averageDeckCost();
            double rate=BattleEssence.stepForAverage(avg)/1000.0;
            propertyBox(c,26,summary+33,108,52,"1 Essenz",count==0?"—":decimalTwo(rate)+" s",MINT);
            propertyBox(c,146,summary+33,108,52,"Ø Kartenkosten",count==0?"—":decimalTwo(avg),GOLD);
            propertyBox(c,266,summary+33,108,52,"Gesamtkosten",count==0?"—":String.valueOf(profile.deckTotalCost()),WHITE);
            text(c,count==0?"Füge Karten hinzu, um die Rate zu berechnen.":"12 Essenz: "+decimalTwo(rate*BattleEssence.CAP)+" s · Ø Karte: "+decimalTwo(avg*rate)+" s",28,summary+105,13,MUTED,bold,Paint.Align.LEFT);
            float yy=summary+117;
            panel(c,26,yy,348,34,6,count>0?0xff28655d:0xff43515a,count>0?MINT:LINE);
            text(c,"Essenz testen",200,yy+23,15,count>0?WHITE:MUTED,heavy,Paint.Align.CENTER);
            if(count>0&&yy-cardsScroll>=cardContentTop&&yy+34-cardsScroll<=nav-3)
                cardControls.add(new Hit(26,yy-cardsScroll,374,yy+34-cardsScroll,PREVIEW));
            c.restore();
        }
        if(maxScroll>0){
            float trackH=nav-cardContentTop-7,thumb=Math.max(22,trackH*trackH/(trackH+maxScroll));
            if(trackH>0){
                round(c,392,cardContentTop,395,nav-7,2,0x55223355);
                float thumbY=cardContentTop+(trackH-thumb)*cardsScroll/maxScroll;
                round(c,392,thumbY,395,thumbY+thumb,2,0xff80cfc3);
            }
        }
    }

    private void drawCard(Canvas c,int id,float x,float y,float w,float hh,boolean deckTile){
        CardCatalog.Card card=CardCatalog.ALL[id];boolean owned=profile.owned(id);
        int edge=owned?card.rarity.color:0xff67748c;
        panel(c,x,y,w,hh,7,owned?0xff1a2c5a:0xff24304b,edge);
        float artBottom=y+(deckTile?hh-29:94);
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
            text(c,"Lv. "+profile.levels[id],x+w/2,y+hh-17,11,WHITE,bold,Paint.Align.CENTER);
            text(c,essenceLabel(id),x+w/2,y+hh-5,10,MINT,bold,Paint.Align.CENTER);
        }else{
            float top=artBottom+12;
            wrap(c,card.name,x+w/2,top,w-10,12,WHITE,heavy,Paint.Align.CENTER,2,12);
            text(c,card.rarity.label,x+6,y+hh-20,10,edge,bold,Paint.Align.LEFT);
            text(c,owned?"Lv. "+profile.levels[id]:"—",x+w-6,y+hh-20,11,WHITE,bold,Paint.Align.RIGHT);
            if(owned){
                round(c,x+6,y+hh-16,x+w-6,y+hh-4,3,0xff071e30);
                float frac=profile.levels[id]>=20?1f:Math.min(1f,profile.essence[id]/(float)card.upgradeEssence(profile.levels[id]));
                if(frac>0)round(c,x+7,y+hh-15,x+7+(w-14)*frac,y+hh-5,2,0xff267c73);
                outlined(c,essenceLabel(id),x+w/2,y+hh-6,10,WHITE,INK,1,bold,Paint.Align.CENTER);
                if(profile.deckSlot(id)>=0){octagon(c,x+w-12,y+13,10,0xff25846d);text(c,"✓",x+w-12,y+17,12,WHITE,heavy,Paint.Align.CENTER);}
            }else text(c,profile.cardAvailable(id)?"Noch nicht erhalten":"Ab Waldlichtung",x+w/2,y+hh-6,10,MUTED,bold,Paint.Align.CENTER);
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

    /** Wide hero uses a top-weighted crop on character portraits, preserving faces. */
    private void drawHeroArt(Canvas c,int id,float x,float y,float w,float hh){
        Bitmap image=cardArt[id];
        if(image==null){drawArt(c,id,x,y,w,hh);return;}
        CardCatalog.Card card=CardCatalog.ALL[id];
        boolean character=!card.spell()&&!card.type.equals("Gebäude");
        float s=Math.max(w/image.getWidth(),hh/image.getHeight());
        float dw=image.getWidth()*s,dh=image.getHeight()*s;
        float left=x+(w-dw)*.5f,top=y+(hh-dh)*(character?.035f:.5f);
        c.save();c.clipRect(x,y,x+w,y+hh);color(0xffffffff);
        c.drawBitmap(image,null,new RectF(left,top,left+dw,top+dh),p);c.restore();
    }

    private void lock(Canvas c,float x,float y,float r,int ink){
        round(c,x-r*.7f,y-r*.05f,x+r*.7f,y+r*.8f,3,ink);
        Path path=new Path();path.moveTo(x-r*.43f,y-r*.05f);path.lineTo(x-r*.43f,y-r*.67f);
        path.lineTo(x+r*.43f,y-r*.67f);path.lineTo(x+r*.43f,y-r*.05f);
        stroke(c,path,ink,3);circle(c,x,y+r*.32f,r*.13f,INK);
    }

    private float modalY(){return Math.max(19,topSafe+12);}
    private float modalBottom(){return h-Math.max(bottomSafe+16,20);}
    private String essenceLabel(int id){
        if(!profile.owned(id))return "Gesperrt";
        if(profile.levels[id]>=PlayerProfile.MAX_LEVEL)return "MAX";
        return profile.essence[id]+" / "+CardCatalog.ALL[id].upgradeEssence(profile.levels[id]);
    }
    private float fitText(String s,float width,float original,Typeface font){
        p.setTypeface(font);float size=original;p.setTextSize(size);
        while(size>7&&p.measureText(s)>width){size-=.5f;p.setTextSize(size);}
        return size;
    }
    private void drawModeChoice(Canvas c,float time){
        background(c,true,time);ambient(c,time,true);modalHits.clear();
        float logoY=Math.max(topSafe+65,h*.125f);
        c.save();c.translate(66,logoY+5);drawRotatingCube(c,time*.9f,35);c.restore();
        logoText(c,"CUBE",225,logoY+9,57,0xffe6f9ff);
        logoText(c,"CLASH",225,logoY+59,49,0xffffce59);
        float y=Math.min(h-215,Math.max(topSafe+130,h*.5f+28));
        panel(c,22,y,356,197,12,0xf0163645,0xffbd9b5b);
        text(c,"SPIELMODUS",200,y+25,14,GOLD,heavy,Paint.Align.CENTER);
        modeButton(c,38,y+38,324,52,"Start","Normaler Spielstand",START_NORMAL,0xff297c65,MINT);
        if(BuildConfig.DEBUG)modeButton(c,38,y+100,324,52,"Development","Separater Test-Spielstand",START_DEV,0xff50416d,0xffd5b5ff);
        text(c,"Testmodus nur in dieser Entwicklerversion",200,y+178,11,MUTED,bold,Paint.Align.CENTER);
    }
    private void modeButton(Canvas c,float x,float y,float w,float hh,String label,String desc,int action,int base,int edge){
        panel(c,x,y,w,hh,8,base,edge);
        text(c,label,x+16,y+22,19,WHITE,heavy,Paint.Align.LEFT);
        text(c,desc,x+16,y+41,12,0xffdce9e9,bold,Paint.Align.LEFT);
        line(c,x+w-23,y+18,x+w-16,y+26,2,edge);line(c,x+w-16,y+26,x+w-23,y+34,2,edge);
        modalHits.add(new Hit(x,y,x+w,y+hh,action));
    }
    private void drawSettings(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        float height=profile.development&&BuildConfig.DEBUG?240:185,y=h*.5f-height/2;
        panel(c,18,y,364,height+62,12,0xff193642,0xff74c6b8);
        text(c,"EINSTELLUNGEN",34,y+30,21,WHITE,heavy,Paint.Align.LEFT);
        closeButton(c,340,y+8);
        text(c,profile.development?"Test-Spielstand":"Normaler Spielstand",34,y+57,13,MUTED,bold,Paint.Align.LEFT);
        text(c,"v"+BuildConfig.VERSION_NAME,366,y+57,12,MUTED,bold,Paint.Align.RIGHT);
        if(profile.development&&BuildConfig.DEBUG){
            modeButton(c,34,y+76,332,58,"Development","Test-Ressourcen verwalten",OPEN_DEV,0xff50416d,0xffd5b5ff);
            actionButton(c,34,y+150,332,48,"Modus wechseln",MODE_SWITCH,true,0xff3f536b,0xffc7d9f3);
        }else if(BuildConfig.DEBUG){
            actionButton(c,34,y+87,332,48,"Modus wechseln",MODE_SWITCH,true,0xff3f536b,0xffc7d9f3);
        }
        actionButton(c,34,y+height-26,332,48,"Musik & Sounds",OPEN_AUDIO,true,0xff285e5a,MINT);
    }
    private void openChestCatalog(){
        if(profile.pendingChest()!=null){restoreChest();return;}
        overlay=CHEST_CATALOG;modalHits.clear();notice="";invalidate();
    }
    private void restoreChest(){
        ChestLoot.Roll pending=profile.pendingChest();
        if(pending!=null){chestRoll=pending;selectedChest=pending.type;overlay=CHEST_REVEAL;chestStarted=SystemClock.uptimeMillis()-1500;rewardSoundPlayed=true;modalHits.clear();}
    }
    private void beginChest(){
        if(profile.pendingChest()!=null){restoreChest();return;}
        ChestLoot.Roll result=profile.openChest(selectedChest,System.currentTimeMillis(),lootRandom);
        if(result==null){notice="Kiste momentan nicht verfügbar.";return;}
        chestRoll=result;chestStarted=SystemClock.uptimeMillis();rewardSoundPlayed=false;overlay=CHEST_REVEAL;notice="";sound(2);
        Log.i("CubeClash","Chest opened: "+result.type.name()+" rewards "+result.items.size());
        announcePage();
    }
    private void finishChest(){
        if(chestRoll==null||SystemClock.uptimeMillis()-chestStarted<1100)return;
        if(!profile.acknowledgeChest())return;
        overlay=CHEST_CATALOG;chestRoll=null;modalHits.clear();notice="";invalidate();
    }
    private String earthTimer(){
        long remaining=ChestLoot.remaining(System.currentTimeMillis(),profile.earthNext());
        long seconds=(remaining+999)/1000;
        return seconds==0?"GRATIS":String.format(Locale.GERMANY,"%02d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60);
    }
    private String chestStatus(ChestLoot.Type type){
        if(type==ChestLoot.Type.EARTH)return earthTimer();
        if(type==ChestLoot.Type.LEAGUE)return "Ab Liga-Stages";
        if(type==ChestLoot.Type.CLAN)return "Nur für Clans";
        return profile.development?"Dev-Test":"Noch gesperrt";
    }
    private void chestArt(Canvas c,ChestLoot.Type type,float x,float y,float w,float hh){
        if(chestAtlas==null){isoCube(c,x+w/2,y+hh/2,Math.min(w,hh)*.32f,type.color,0xff755637,0xff463d39);return;}
        int u=chestAtlas.getWidth()/3,v=chestAtlas.getHeight()/3,col=type.ordinal()%3,row=type.ordinal()/3;
        float size=Math.min(w,hh);color(WHITE);
        c.drawBitmap(chestAtlas,new Rect(col*u,row*v,(col+1)*u,(row+1)*v),new RectF(x+(w-size)/2,y+(hh-size)/2,x+(w+size)/2,y+(hh+size)/2),p);
    }
    private void drawEarthShortcut(Canvas c,float y,float time){
        boolean ready=profile.chestAvailable(ChestLoot.Type.EARTH,System.currentTimeMillis());
        panel(c,9,y-8,80,78,8,0xf0223f4d,ready?MINT:0xff9cc0cb);
        chestArt(c,ChestLoot.Type.EARTH,16,y-18,66,61);
        text(c,"ERDE",49,y+43,11,WHITE,heavy,Paint.Align.CENTER);
        text(c,earthTimer(),49,y+60,11,ready?MINT:MUTED,heavy,Paint.Align.CENTER);
        if(ready){float pulse=(float)(.6+.4*Math.sin(time*3));circle(c,79,y-2,4+1.5f*pulse,MINT);}
    }
    private float chestFrame(Canvas c,String title,String subtitle){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xdd07172a);
        float y=modalY(),bottom=modalBottom();
        panel(c,12,y,376,bottom-y,13,0xf0183443,0xff80bcb8);
        text(c,title,27,y+30,22,GOLD,heavy,Paint.Align.LEFT);
        closeButton(c,345,y+10);
        if(!subtitle.isEmpty())text(c,subtitle,28,y+53,12,MUTED,bold,Paint.Align.LEFT);
        return y;
    }
    private void drawChestCatalog(Canvas c){
        float y=chestFrame(c,"KISTEN",profile.development?"Development · Testkisten ohne Kosten":"Kostenlose Erde-Kiste alle 3 Stunden");
        float bottom=modalBottom();float top=y+69;float tileH=Math.min(168,(bottom-top-65-16)/3);
        for(ChestLoot.Type type:ChestLoot.Type.values()){
            int i=type.ordinal();float x=24+(i%3)*119,ty=top+(i/3)*(tileH+6);
            boolean ready=profile.chestAvailable(type,System.currentTimeMillis());
            panel(c,x,ty,114,tileH,8,0xff203d4d,ready?type.color:0xff637c88);
            chestArt(c,type,x+6,ty+3,102,Math.max(30,tileH-49));
            boundedText(c,type.title,x+4,ty+tileH-47,x+110,ty+tileH-29,13,WHITE,heavy,Paint.Align.CENTER);
            text(c,type.min==type.max?"1 Belohnung":type.min+"–"+type.max+" Beute",x+57,ty+tileH-16,10,type.color,bold,Paint.Align.CENTER);
            text(c,chestStatus(type),x+57,ty+tileH-4,9,ready?MINT:MUTED,bold,Paint.Align.CENTER);
            modalHits.add(new Hit(x,ty,x+114,ty+tileH,CHEST_TYPE+i));
        }
        actionButton(c,26,bottom-51,348,39,"Beute-Inventar",CHEST_BAG,true,0xff305c60,MINT);
    }
    private void drawChestDetail(Canvas c){
        ChestLoot.Type t=selectedChest;float y=chestFrame(c,"KISTENARCHIV",t==ChestLoot.Type.EARTH?"Alle 3 Stunden kostenlos":"Ausbildungslager · Beutetabelle");
        float bottom=modalBottom(),artH=Math.min(262,(bottom-y)*.40f);
        chestArt(c,t,54,y+65,292,artH);
        float nameY=y+70+artH;
        text(c,t.title,200,nameY+24,25,t.color,heavy,Paint.Align.CENTER);
        text(c,t.range(),200,nameY+45,15,WHITE,bold,Paint.Align.CENTER);
        float boxY=nameY+58;float boxH=Math.max(68,Math.min(118,bottom-boxY-125));
        panel(c,29,boxY,342,boxH,8,0xff224650,t.color);
        text(c,"MÖGLICHE BEUTE",200,boxY+22,13,t.color,heavy,Paint.Align.CENTER);
        wrap(c,t.contents(),200,boxY+42,313,14,WHITE,bold,Paint.Align.CENTER,4,17);
        boolean ready=profile.chestAvailable(t,System.currentTimeMillis());
        String desc=t==ChestLoot.Type.EARTH?(ready?"Deine Kiste ist bereit!":"Nächste Kiste in "+earthTimer()):
                t==ChestLoot.Type.LEAGUE?"Liga-Stages noch nicht verfügbar":t==ChestLoot.Type.CLAN?"Clan-System noch nicht verfügbar":ready?"Nur im Development · kostenlos testen":"Erwerbsquelle folgt in einem späteren Update";
        boundedText(c,notice.isEmpty()?desc:notice,30,bottom-116,370,bottom-91,13,ready?MINT:MUTED,bold,Paint.Align.CENTER);
        actionButton(c,29,bottom-88,342,43,ready?"Kiste öffnen":t==ChestLoot.Type.EARTH?earthTimer():"Gesperrt",CHEST_OPEN,ready,0xff28776b,MINT);
        actionButton(c,29,bottom-38,342,29,"Alle Kisten",CHEST_ALL,true,0xff354b61,0xff9fb7ce);
    }
    private void lootIcon(Canvas c,ChestLoot.Item item,float x,float y,float r){
        switch(item.kind){
            case GOLD:coin(c,x,y,r);break;case RUBIES:ruby(c,x,y,r);break;
            case CARD:drawArt(c,item.id,x-r,y-r,r*2,r*2);break;
            case BANNER:banner(c,x,y,r);break;case ICON:shieldIcon(c,x,y,r,0xff81e6ca);break;
            case CHAMPION:crown(c,x,y,r);break;
            case CHAMPION_TOKEN:case TOKEN:octagon(c,x,y,r,0xffdfbd6b);isoCube(c,x,y,r*.58f,0xffffefb2,0xffb18a3d,0xff75562d);break;
            case EMOTE:circle(c,x,y,r,0xffffd66b);circle(c,x-r*.28f,y-r*.18f,r*.1f,INK);circle(c,x+r*.28f,y-r*.18f,r*.1f,INK);line(c,x-r*.28f,y+r*.25f,x+r*.28f,y+r*.25f,2,INK);break;
            default:isoCube(c,x,y,r, item.kind==ChestLoot.Kind.MUTATION?0xffccfa77:0xff94d8ff,0xff449d8f,0xff356078);
        }
    }
    private String lootName(ChestLoot.Item item){return item.kind==ChestLoot.Kind.CARD?CardCatalog.ALL[item.id].name:item.name();}
    private void drawChestReveal(Canvas c){
        if(chestRoll==null){openChestCatalog();return;}
        long age=SystemClock.uptimeMillis()-chestStarted;
        float y=chestFrame(c,"BEUTE",chestRoll.type.title);
        // No dismiss during opening; the transaction has already safely persisted.
        modalHits.clear();
        float bottom=modalBottom();
        if(age<1100){
            float cx=200,cy=(y+bottom)/2;float shake=(float)Math.sin(age*.055)*Math.max(0,12*(1-age/1200f));
            for(int i=0;i<12;i++){float a=(float)(i*Math.PI/6+age*.001);line(c,cx,cy,cx+(float)Math.cos(a)*170,cy+(float)Math.sin(a)*170,4,0x3370f5d0);}
            chestArt(c,chestRoll.type,55+shake,cy-145,290,290);
            text(c,"Kiste öffnet sich …",200,cy+166,19,GOLD,heavy,Paint.Align.CENTER);
            return;
        }
        if(!rewardSoundPlayed){rewardSoundPlayed=true;sound(3);}
        int n=chestRoll.items.size(),rows=(n+2)/3;
        float top=y+83;float tileH=Math.min(116,(bottom-top-68-(rows-1)*6)/rows);
        text(c,n+" verschiedene Belohnungen erhalten",200,y+74,13,MINT,bold,Paint.Align.CENTER);
        for(int i=0;i<n;i++){
            ChestLoot.Item item=chestRoll.items.get(i);float x=25+(i%3)*118,ty=top+(i/3)*(tileH+6);
            panel(c,x,ty,112,tileH,7,0xff234958,chestRoll.type.color);
            float r=Math.min(21,Math.max(11,(tileH-43)*.45f));
            lootIcon(c,item,x+56,ty+(tileH-42)/2,r);
            text(c,"+"+pointsText(item.amount),x+56,ty+tileH-32,15,GOLD,heavy,Paint.Align.CENTER);
            boundedText(c,lootName(item),x+4,ty+tileH-30,x+108,ty+tileH-5,11,WHITE,bold,Paint.Align.CENTER);
        }
        actionButton(c,29,bottom-53,342,40,"Einsammeln",CHEST_DONE,true,0xff28776b,MINT);
    }
    private void drawChestInventory(Canvas c){
        float y=chestFrame(c,"BEUTE-INVENTAR","Kosmetik, Splitter, Marken und Champions");
        ArrayList<ChestLoot.Item> owned=new ArrayList<>();for(ChestLoot.Item item:ChestLoot.collectibles())if(profile.lootCount(item)>0)owned.add(item);
        float bottom=modalBottom(),top=y+70;int pageSize=Math.max(1,(int)((bottom-top-62)/57));
        int pages=Math.max(1,(owned.size()+pageSize-1)/pageSize);inventoryPage=Math.min(inventoryPage,pages-1);
        if(owned.isEmpty()){
            boundedText(c,"Noch keine Sammlerstücke. Gold, Rubine und Karten erscheinen direkt in deinem Spielstand.",35,top+45,365,bottom-85,17,MUTED,bold,Paint.Align.CENTER);
        }
        for(int i=inventoryPage*pageSize;i<Math.min(owned.size(),(inventoryPage+1)*pageSize);i++){
            ChestLoot.Item item=owned.get(i);float ty=top+(i-inventoryPage*pageSize)*57;
            panel(c,27,ty,346,52,7,0xff244652,0xff638e93);lootIcon(c,item,53,ty+26,17);
            boundedText(c,item.name(),82,ty+5,302,ty+27,15,WHITE,heavy,Paint.Align.LEFT);
            text(c,item.category(),83,ty+43,11,MUTED,bold,Paint.Align.LEFT);
            text(c,"×"+pointsText(profile.lootCount(item)),353,ty+32,15,GOLD,heavy,Paint.Align.RIGHT);
        }
        actionButton(c,29,bottom-48,84,36,"‹",BAG_PREV,inventoryPage>0,0xff345766,MINT);
        text(c,(inventoryPage+1)+" / "+pages,200,bottom-25,14,MUTED,bold,Paint.Align.CENTER);
        actionButton(c,287,bottom-48,84,36,"›",BAG_NEXT,inventoryPage+1<pages,0xff345766,MINT);
    }
    private void drawAudioSettings(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        float y=h*.5f-130;panel(c,18,y,364,260,12,0xff193642,0xff74c6b8);
        text(c,"MUSIK & SOUNDS",34,y+33,21,WHITE,heavy,Paint.Align.LEFT);closeButton(c,340,y+8);
        boolean music=audio!=null&&audio.musicOn(),fx=audio!=null&&audio.effectsOn();
        modeButton(c,34,y+62,332,64,"Hintergrundmusik · "+(music?"AN":"AUS"),"Eigenes Fantasy-Menu-Theme",TOGGLE_MUSIC,music?0xff28665c:0xff3d4b61,music?MINT:MUTED);
        modeButton(c,34,y+137,332,64,"Soundeffekte · "+(fx?"AN":"AUS"),"Klicks, Wechsel und Kisten",TOGGLE_EFFECTS,fx?0xff28665c:0xff3d4b61,fx?MINT:MUTED);
        text(c,"Audio pausiert beim Verlassen der App.",200,y+235,12,MUTED,bold,Paint.Align.CENTER);
    }
    // Real local battle mode. The lobby is not drawn or interactive while a match is active.
    private void startCombat(){
        if(profile.deckCount()<4){overlay=BATTLE_HELP;modalHits.clear();invalidate();return;}
        combat=new CombatEngine(profile.deck,profile.levels,profile.forestUnlocked(),System.nanoTime());
        combatId=java.util.UUID.randomUUID().toString();combatFrame=SystemClock.uptimeMillis();
        combatPaused=false;combatConfirmSurrender=false;combatSelected=-1;combatDragging=false;
        combatSaveAttempted=false;combatResultSound=false;battleResult=null;combatHits.clear();
        combatNotice="Wähle eine Karte und tippe auf deine Spielfeldhälfte.";combatNoticeUntil=combatFrame+4800;
        overlay=NONE;sound(1);
        setContentDescription("Cube Clash Kampf. Fünf Minuten. Offline gegen KI.");
        Log.i("CubeClash","Battle started: "+profile.stageName()+" deck "+profile.deckCount());
        invalidate();
    }
    void pauseCombat(){
        if(combat!=null&&combat.phase!=CombatEngine.Phase.FINISHED){
            combatPaused=true;combatConfirmSurrender=false;combatDragging=false;combatSelected=-1;invalidate();
        }
    }
    private void resumeCombat(){combatPaused=false;combatConfirmSurrender=false;combatFrame=SystemClock.uptimeMillis();combatHits.clear();invalidate();}
    private void saveBattle(){
        if(combat==null||combat.phase!=CombatEngine.Phase.FINISHED||battleResult!=null)return;
        combatSaveAttempted=true;
        battleResult=profile.applyBattleResult(combatId,combat.resultPlayer,combat.resultEnemy);
        if(battleResult!=null){
            Log.i("CubeClash","Battle result saved: "+combat.resultPlayer+":"+combat.resultEnemy+" delta "+battleResult.delta+" points "+profile.victoryPoints);
            if(!combatResultSound){sound(combat.winner==CombatEngine.PLAYER?3:1);combatResultSound=true;}
        }
    }
    private void exitCombat(){
        if(battleResult==null)return;
        combat=null;combatPaused=false;combatSelected=-1;combatDragging=false;combatHits.clear();overlay=NONE;
        page=HOME;previousPage=HOME;switching=false;announcePage();
        if(profile.pendingStageCelebration)showStageUnlock();
        invalidate();
    }
    private void battleHint(String hint){combatNotice=hint;combatNoticeUntil=SystemClock.uptimeMillis()+2150;invalidate();}
    private boolean combatTouch(int action,float x,float y){
        if(combat==null)return true;
        if(action==MotionEvent.ACTION_CANCEL){combatDragging=false;invalidate();return true;}
        if(action==MotionEvent.ACTION_DOWN){
            downX=x;downY=y;dragX=x;dragY=y;combatDragging=false;
            if(!combatPaused&&combat.playable()){
                int slot=handSlot(x,y);
                if(slot>=0){combatSelected=slot;combatDragging=true;performClick();invalidate();}
            }
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE){dragX=x;dragY=y;if(combatDragging||combatSelected>=0)invalidate();return true;}
        if(action!=MotionEvent.ACTION_UP)return true;
        boolean tap=Math.abs(x-downX)<20&&Math.abs(y-downY)<20;dragX=x;dragY=y;
        if(tap)for(Hit hit:new ArrayList<>(combatHits))if(hit.rect.contains(x,y)){
            switch(hit.action){
                case PAUSE_BATTLE:pauseCombat();break;
                case RESUME_BATTLE:resumeCombat();break;
                case SURRENDER_BATTLE:combatConfirmSurrender=true;invalidate();break;
                case CONFIRM_SURRENDER:combat.surrender();combatPaused=false;saveBattle();invalidate();break;
                case RETURN_BATTLE:exitCombat();break;
                case RETRY_BATTLE_SAVE:saveBattle();invalidate();break;
            }
            combatDragging=false;performClick();return true;
        }
        if(combatPaused||!combat.playable()){combatDragging=false;return true;}
        if(combatSelected>=0&&x>=fieldLeft&&x<=fieldRight&&y>=fieldTop&&y<=fieldBottom){
            float wx=(x-fieldLeft)/(fieldRight-fieldLeft)*CombatEngine.W,wy=(y-fieldTop)/(fieldBottom-fieldTop)*CombatEngine.H;
            int id=combat.sides[CombatEngine.PLAYER].hand[combatSelected];
            CombatEngine.Placement result=combat.deploy(CombatEngine.PLAYER,combatSelected,wx,wy);
            if(result==CombatEngine.Placement.OK){sound(1);combatSelected=-1;combatNotice="";Log.i("CubeClash","Battle deployed: "+CardCatalog.ALL[id].id);}
            else {
                switch(result){
                    case NOT_ENOUGH:battleHint("Nicht genug Kampfessenz.");break;
                    case OUTSIDE:battleHint("Einheiten nur auf deiner Seite platzieren.");break;
                    case OCCUPIED:battleHint("Dieser Platz ist besetzt.");break;
                    case LIMIT:battleHint("Zu viele Einheiten auf dem Feld.");break;
                    default:battleHint("Karte kann gerade nicht eingesetzt werden.");
                }
            }
        }
        combatDragging=false;invalidate();return true;
    }
    private int handSlot(float x,float y){
        if(combat==null||y<handTop+38||y>handTop+110||x<11||x>389)return -1;
        int n=combat.sides[0].hand.length;float width=72,gap=5,start=(400-(n*width+(n-1)*gap))/2;
        for(int i=0;i<n;i++)if(x>=start+i*(width+gap)&&x<=start+i*(width+gap)+width)return i;
        return -1;
    }
    private void drawBattleDeckHelp(Canvas c){
        modalHits.clear();fill(c,0,0,400,h,0xc006102b);float y=h*.5f-112;
        panel(c,20,y,360,224,10,0xff193642,0xff74c6b8);closeButton(c,343,y+9);
        text(c,"DECK VORBEREITEN",37,y+35,20,GOLD,heavy,Paint.Align.LEFT);
        wrap(c,"Du benötigst mindestens 4 freigeschaltete Karten im aktiven Deck. Dein Startdeck hat 8.",200,y+82,316,15,WHITE,bold,Paint.Align.CENTER,3,21);
        actionButton(c,35,y+166,330,40,"Deck bearbeiten",906,true,0xff28776b,MINT);
    }
    private float bx(float x){return fieldLeft+x/CombatEngine.W*(fieldRight-fieldLeft);}
    private float by(float y){return fieldTop+y/CombatEngine.H*(fieldBottom-fieldTop);}
    private float boardScale(){return Math.min((fieldRight-fieldLeft)/CombatEngine.W,(fieldBottom-fieldTop)/CombatEngine.H);}
    private int teamColor(int team){return team==CombatEngine.PLAYER?0xff61e6ec:0xffff8c72;}
    private String matchClock(long ms){long secs=(ms+999)/1000;return String.format(Locale.GERMANY,"%02d:%02d",secs/60,secs%60);}
    private void combatButton(Canvas c,float x,float y,float w,float hh,String label,int id,int base,int edge){
        panel(c,x,y,w,hh,7,base,edge);
        outlined(c,label,x+w/2,y+hh*.64f,fitText(label,w-12,16,heavy),WHITE,INK,1.3f,heavy,Paint.Align.CENTER);
        combatHits.add(new Hit(x,y,x+w,y+hh,id));
    }
    private void drawCombat(Canvas c){
        long now=SystemClock.uptimeMillis();
        if(!combatPaused&&combat.phase!=CombatEngine.Phase.FINISHED){
            CombatEngine.Phase old=combat.phase;
            combat.advance(Math.max(0,now-combatFrame));combatFrame=now;
            if(old!=combat.phase){
                if(combat.phase==CombatEngine.Phase.BOOST){battleHint("Kampf-Boost! Kampfessenz regeneriert doppelt so schnell.");sound(1);Log.i("CubeClash","Battle phase: BOOST");}
                if(combat.phase==CombatEngine.Phase.DRAIN){battleHint("Turm-Entscheidung! Alle Türme verlieren LP.");combatSelected=-1;sound(1);Log.i("CubeClash","Battle phase: DRAIN");}
            }
        }else combatFrame=now;
        if(combat.phase==CombatEngine.Phase.FINISHED&&!combatSaveAttempted)saveBattle();
        combatHits.clear();
        fill(c,0,0,400,h,0xff102736);gradientRect(c,0,0,400,h,0xff152d40,0xff081a2b);
        float top=headerY(),bottom=h-Math.max(bottomSafe,10);
        handTop=bottom-132;
        fieldTop=top+77;fieldBottom=handTop-5;fieldLeft=9;fieldRight=391;
        panel(c,8,top,384,69,9,0xff1d3948,0xff75b9bc);
        text(c,profile.stageName().toUpperCase(Locale.GERMANY),19,top+14,11,GOLD,heavy,Paint.Align.LEFT);
        text(c,"DU",23,top+35,11,MINT,heavy,Paint.Align.LEFT);
        text(c,String.valueOf(combat.score(0)),63,top+55,29,teamColor(0),heavy,Paint.Align.CENTER);
        crown(c,28,top+51,12);
        text(c,"KI-GEGNER",292,top+14,10,0xffffad9f,bold,Paint.Align.CENTER);
        text(c,String.valueOf(combat.score(1)),292,top+55,29,teamColor(1),heavy,Paint.Align.CENTER);
        crown(c,322,top+49,10);
        String clock=combat.phase==CombatEngine.Phase.DRAIN?"LP":combat.phase==CombatEngine.Phase.FINISHED?"ENDE":matchClock(combat.remaining());
        int clockColor=combat.phase==CombatEngine.Phase.BOOST?GOLD:combat.phase==CombatEngine.Phase.DRAIN?RUBY:WHITE;
        panel(c,129,top+18,142,38,7,0xff0c202a,combat.phase==CombatEngine.Phase.ROUND?0xff637f85:clockColor);
        outlined(c,clock,200,top+44,27,clockColor,INK,1.5f,heavy,Paint.Align.CENTER);
        String phase=combat.phase==CombatEngine.Phase.BOOST?"KAMPF-BOOST ×2":combat.phase==CombatEngine.Phase.DRAIN?"TURM-ENTSCHEIDUNG":combat.phase==CombatEngine.Phase.FINISHED?"MATCH BEENDET":"5-MINUTEN-MATCH";
        text(c,phase,200,top+65,10,clockColor,heavy,Paint.Align.CENTER);
        if(combat.phase!=CombatEngine.Phase.FINISHED)combatButton(c,346,top+25,36,32,"Ⅱ",PAUSE_BATTLE,0xff315366,0xff96c2ce);
        drawBattlefield(c);
        drawBattleHand(c,bottom);
        if(combat.phase==CombatEngine.Phase.FINISHED)drawBattleResult(c);
        else if(combatPaused)drawBattlePause(c);
    }
    private void drawBattlefield(Canvas c){
        panel(c,5,fieldTop-3,390,fieldBottom-fieldTop+6,7,0xff644c37,0xffb7a074);
        c.save();c.clipRect(fieldLeft,fieldTop,fieldRight,fieldBottom);
        Bitmap art=combat.forest?combatForestBoard:combatBoard;
        if(art!=null){color(WHITE);c.drawBitmap(art,null,new RectF(fieldLeft,fieldTop,fieldRight,fieldBottom),p);}
        else fill(c,fieldLeft,fieldTop,fieldRight,fieldBottom,0xff4c8b49);
        float middle=by(CombatEngine.MID);
        // Faint team borders and a placement overlay while a troop card is selected.
        gradientRect(c,fieldLeft,fieldTop,fieldRight,by(2.2f),0x38ff5e3b,0x00ff5e3b);
        gradientRect(c,fieldLeft,by(17.8f),fieldRight,fieldBottom,0x0000e0ec,0x3800e0ec);
        if(combat.playable()&&combatSelected>=0&&combatSelected<combat.sides[0].hand.length){
            CardCatalog.Card card=CardCatalog.ALL[combat.sides[0].hand[combatSelected]];
            if(!card.spell()){
                fill(c,fieldLeft,fieldTop,fieldRight,by(10.75f),0x348b152a);
                fill(c,fieldLeft,by(10.75f),fieldRight,fieldBottom,0x1c32ffcc);
                line(c,fieldLeft,by(10.75f),fieldRight,by(10.75f),2,0xa0b0ffff);
            }
            if(combatDragging&&dragX>=fieldLeft&&dragX<=fieldRight&&dragY>=fieldTop&&dragY<=fieldBottom){
                float wx=(dragX-fieldLeft)/(fieldRight-fieldLeft)*CombatEngine.W,wy=(dragY-fieldTop)/(fieldBottom-fieldTop)*CombatEngine.H;
                boolean valid=combat.placement(0,combatSelected,wx,wy)==CombatEngine.Placement.OK;
                float r=boardScale()*(card.spell()?1.75f:.65f);
                circle(c,dragX,dragY,r,valid?0x6070f5d0:0x70ff5673);
                p.setStyle(Paint.Style.STROKE);p.setColor(valid?MINT:RUBY);p.setStrokeWidth(2);c.drawCircle(dragX,dragY,r,p);p.setStyle(Paint.Style.FILL);
                atlasCombat(c,combatUnitArt,4,combat.sides[0].hand[combatSelected],dragX-22,dragY-31,44,44);
            }
        }
        if(combat.phase==CombatEngine.Phase.DRAIN){fill(c,fieldLeft,fieldTop,fieldRight,fieldBottom,0x20ff3030);}
        // Sort by field depth so front miniatures are drawn over those behind them.
        ArrayList<CombatEngine.Actor> actors=new ArrayList<>();
        for(CombatEngine.Tower[] team:combat.towers)for(CombatEngine.Tower t:team)actors.add(t);
        actors.addAll(combat.units);actors.sort((a,b)->Float.compare(a.y,b.y));
        for(CombatEngine.Actor a:actors){
            if(a instanceof CombatEngine.Tower)drawCombatTower(c,(CombatEngine.Tower)a);
            else if(a.alive())drawCombatUnit(c,(CombatEngine.Unit)a);
        }
        for(CombatEngine.Fx fx:combat.effects)drawCombatFx(c,fx);
        if(combat.phase==CombatEngine.Phase.DRAIN){
            panel(c,81,middle-15,238,30,7,0xe6462030,0xffffaa8b);
            text(c,"−120 LP/S AN ALLEN TÜRMEN",200,middle+5,12,WHITE,heavy,Paint.Align.CENTER);
        }else if(combat.phase==CombatEngine.Phase.BOOST){
            line(c,fieldLeft+2,fieldTop+2,fieldRight-2,fieldTop+2,3,GOLD);
            line(c,fieldLeft+2,fieldBottom-2,fieldRight-2,fieldBottom-2,3,GOLD);
        }
        c.restore();
    }
    private void atlasCombat(Canvas c,Bitmap atlas,int columns,int index,float x,float y,float w,float hh){
        if(atlas==null)return;
        int u=atlas.getWidth()/columns,v=atlas.getHeight()/columns,xx=index%columns,yy=index/columns;
        color(WHITE);c.drawBitmap(atlas,new Rect(xx*u,yy*v,(xx+1)*u,(yy+1)*v),new RectF(x,y,x+w,y+hh),p);
    }
    private void hpBar(Canvas c,float x,float y,float w,float hh,float hp,float max,int team,boolean number){
        round(c,x-w/2-1,y-1,x+w/2+1,y+hh+1,2,0xe9142226);
        float fraction=CombatEngine.clamp(hp/max,0,1);
        if(fraction>0)round(c,x-w/2,y,x-w/2+w*fraction,y+hh,2,teamColor(team));
        if(number)outlined(c,Integer.toString((int)Math.ceil(hp)),x,y+hh+12,12,WHITE,INK,2,heavy,Paint.Align.CENTER);
    }
    private void drawCombatTower(Canvas c,CombatEngine.Tower t){
        float x=bx(t.x),y=by(t.y),size=boardScale()*(t.core?3.30f:2.95f);
        if(!t.alive()){
            panel(c,x-size*.33f,y-size*.17f,size*.66f,size*.37f,4,0xff77716b,0xffa7a29b);
            isoCube(c,x-10,y+3,9,0xffaaa497,0xff70695f,0xff4f4a44);
            isoCube(c,x+10,y-2,11,0xffaba49a,0xff746b62,0xff534b43);
            return;
        }
        color(0x6006131b);c.drawOval(new RectF(x-size*.39f,y-size*.12f,x+size*.39f,y+size*.27f),p);
        circle(c,x,y+size*.12f,size*.25f,t.team==0?0x8866e4ff:0x88ff8065);
        int sprite=t.core?2+t.team:t.team;
        float spriteY=Math.max(fieldTop+2,Math.min(y-size*.71f,fieldBottom-size-17));
        if(combatTowerArt!=null)atlasCombat(c,combatTowerArt,2,sprite,x-size/2,spriteY,size,size);
        else fort(c,x,y-size*.14f,size*.35f,teamColor(t.team));
        if(t.flash>0)circle(c,x,y-size*.12f,size*.19f,0x55ffffff);
        hpBar(c,x,Math.min(fieldBottom-19,spriteY+size-3),Math.min(72,size*.78f),5,t.hp,t.maxHp,t.team,true);
    }
    private void drawCombatUnit(Canvas c,CombatEngine.Unit u){
        float sc=boardScale(),size=sc*(u.card.count>1?1.12f:u.building?1.72f:u.card.type.equals("Tank Einheit")?1.82f:1.55f);
        float x=bx(u.x),base=by(u.y),y=base-(u.flying?sc*.42f:0);
        if(u.flying)y+=(float)Math.sin(combat.elapsed*.005+u.x)*2.3f;
        color(0x80091425);c.drawOval(new RectF(x-size*.3f,base-size*.07f,x+size*.3f,base+size*.17f),p);
        circle(c,x,base+size*.06f,size*.22f,u.team==0?0xac24c8e8:0xacff5c4c);
        if(combatUnitArt!=null)atlasCombat(c,combatUnitArt,4,u.id,x-size*.5f,y-size*.69f,size,size);
        else {circle(c,x,y-5,size*.31f,teamColor(u.team));drawArt(c,u.id,x-size*.30f,y-size*.50f,size*.60f,size*.63f);}
        if(u.flash>0)circle(c,x,y-size*.15f,size*.15f,0x70ffffff);
        hpBar(c,x,y-size*.67f,Math.max(14,size*.64f),3,u.hp,u.maxHp,u.team,false);
    }
    private void drawCombatFx(Canvas c,CombatEngine.Fx f){
        float a=CombatEngine.clamp(f.age/f.duration,0,1),x=bx(f.x),y=by(f.y),tx=bx(f.tx),ty=by(f.ty),r=boardScale()*f.radius;
        int clr=f.kind==CombatEngine.Fx.HEAL?0xff8affaa:f.kind==CombatEngine.Fx.SPELL?GOLD:teamColor(f.team);
        int alpha=(int)((1-a)*170);int translucent=(alpha<<24)|(clr&0xffffff);
        if(f.kind==CombatEngine.Fx.SHOT){
            float xx=x+(tx-x)*a,yy=y+(ty-y)*a;
            line(c,x,y,xx,yy,1.5f,translucent);circle(c,xx,yy,3.2f,clr);
        }else if(f.kind==CombatEngine.Fx.HEAL){
            line(c,x,y,tx,ty,3,translucent);text(c,"+",tx,ty-6-a*16,18,0xffc2ffb3,heavy,Paint.Align.CENTER);
        }else {
            float rr=Math.max(2,r*(.5f+.5f*a));circle(c,tx,ty,rr,(alpha/4<<24)|(clr&0xffffff));
            p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(translucent);c.drawCircle(tx,ty,rr,p);p.setStyle(Paint.Style.FILL);
            if(f.kind==CombatEngine.Fx.FALL)for(int i=0;i<8;i++){double ang=i*Math.PI/4;float px=tx+(float)Math.cos(ang)*rr,py=ty+(float)Math.sin(ang)*rr;round(c,px-3,py-3,px+3,py+3,1,translucent);}
        }
    }
    private void drawBattleHand(Canvas c,float bottom){
        CombatEngine.Side side=combat.sides[0];float y=handTop;
        panel(c,7,y,386,bottom-y,8,0xff173343,0xff77c4c5);
        text(c,"KAMPFESSENZ",18,y+15,11,MINT,heavy,Paint.Align.LEFT);
        int energy=side.essence.balance();
        text(c,energy+" / 12",379,y+15,13,WHITE,heavy,Paint.Align.RIGHT);
        for(int i=0;i<BattleEssence.CAP;i++){
            float xx=18+i*30.5f;round(c,xx,y+20,xx+27.5f,y+32,3,0xff30485b);
            if(i<energy)round(c,xx,y+20,xx+27.5f,y+32,3,0xffa17cf0);
            else if(i==energy&&combat.playable()&&side.essence.progress()>0)round(c,xx,y+20,xx+27.5f*side.essence.progress(),y+32,3,0xff7048a7);
        }
        int n=side.hand.length;float w=72,gap=5,start=(400-(n*w+(n-1)*gap))/2;
        for(int i=0;i<n;i++){
            int id=side.hand[i];CardCatalog.Card card=CardCatalog.ALL[id];float x=start+i*(w+gap),cy=y+38;
            boolean selected=combatSelected==i,affordable=energy>=card.cost&&combat.playable();
            panel(c,x,cy,w,72,6,selected?0xff216b62:0xff254250,selected?MINT:card.rarity.color);
            drawArt(c,id,x+4,cy+4,w-8,43);
            if(!affordable)round(c,x+4,cy+4,x+w-4,cy+47,3,0x86051725);
            octagon(c,x+12,cy+12,11,0xff7048bb);
            outlined(c,Integer.toString(card.cost),x+12,cy+16,13,WHITE,INK,1.2f,heavy,Paint.Align.CENTER);
            text(c,"Lv. "+side.level[id],x+w-5,cy+42,9,WHITE,heavy,Paint.Align.RIGHT);
            boundedText(c,card.name,x+3,cy+48,x+w-3,cy+70,10,affordable?WHITE:MUTED,bold,Paint.Align.CENTER);
        }
        String hint=combatNoticeUntil>SystemClock.uptimeMillis()&&!combatNotice.isEmpty()?combatNotice:
                combatSelected>=0?"Karte platzieren · "+CardCatalog.ALL[side.hand[combatSelected]].name:
                combat.playable()?"Nächste: "+(side.next()<0?"—":CardCatalog.ALL[side.next()].name)+"  ·  +1 / "+decimalOne(side.essence.secondsPerUnit()/(combat.phase==CombatEngine.Phase.BOOST?2:1))+" s":
                "Entscheidung läuft";
        boundedText(c,hint,15,y+112,385,bottom-3,11,MUTED,bold,Paint.Align.CENTER);
    }
    private void drawBattlePause(Canvas c){
        combatHits.clear();fill(c,0,0,400,h,0xbc071728);
        float y=h*.5f-120;panel(c,24,y,352,240,12,0xff173747,0xff87d2c8);
        text(c,combatConfirmSurrender?"MATCH AUFGEBEN?":"KAMPF PAUSIERT",200,y+36,23,GOLD,heavy,Paint.Align.CENTER);
        if(combatConfirmSurrender){
            wrap(c,"Aufgeben zählt als 0:3-Niederlage und kostet bis zu 32 Siegespunkte.",200,y+76,300,15,WHITE,bold,Paint.Align.CENTER,3,20);
            combatButton(c,40,y+138,320,43,"Aufgeben bestätigen",CONFIRM_SURRENDER,0xff823e49,0xffffaa9d);
            combatButton(c,40,y+190,320,36,"Weiterkämpfen",RESUME_BATTLE,0xff2b6f64,MINT);
        }else{
            text(c,"Offline-Match · Zeit angehalten",200,y+70,15,MUTED,bold,Paint.Align.CENTER);
            combatButton(c,40,y+100,320,48,"Weiterkämpfen",RESUME_BATTLE,0xff28776b,MINT);
            combatButton(c,40,y+163,320,48,"Aufgeben",SURRENDER_BATTLE,0xff643f50,0xffdf8c99);
        }
    }
    private void drawBattleResult(Canvas c){
        combatHits.clear();fill(c,0,0,400,h,0xca071827);
        boolean won=combat.winner==0,draw=combat.winner==2;int edge=won?GOLD:draw?MINT:0xffff9a99;
        float y=h*.5f-180;panel(c,19,y,362,360,13,0xff173747,edge);
        crown(c,200,y+40,28);
        outlined(c,won?"SIEG!":draw?"UNENTSCHIEDEN":"NIEDERLAGE",200,y+93,32,edge,INK,3,heavy,Paint.Align.CENTER);
        text(c,combat.reason,200,y+116,13,MUTED,bold,Paint.Align.CENTER);
        panel(c,40,y+133,320,61,8,0xff102939,0xff638a93);
        text(c,"DU",82,y+149,11,MINT,heavy,Paint.Align.CENTER);text(c,"KI",318,y+149,11,0xffffa99c,heavy,Paint.Align.CENTER);
        text(c,combat.resultPlayer+" : "+combat.resultEnemy,200,y+177,33,WHITE,heavy,Paint.Align.CENTER);
        if(battleResult!=null){
            int delta=battleResult.actualDelta;String sign=delta>0?"+":"";
            text(c,sign+delta+" Siegespunkte",200,y+221,22,delta>0?MINT:delta<0?RUBY:MUTED,heavy,Paint.Align.CENTER);
            text(c,"Gesamt: "+profile.victoryPoints+" SP",200,y+246,13,WHITE,bold,Paint.Align.CENTER);
            if(battleResult.gold>0||battleResult.rubies>0)text(c,"Stage-Belohnung: +"+battleResult.gold+" Gold · +"+battleResult.rubies+" Rubine",200,y+270,11,GOLD,bold,Paint.Align.CENTER);
            else text(c,combat.deployedPlayer+" Karten eingesetzt",200,y+270,12,MUTED,bold,Paint.Align.CENTER);
            combatButton(c,40,y+294,320,47,"Zurück zum Start",RETURN_BATTLE,0xff28776b,MINT);
        }else{
            text(c,"Ergebnis konnte nicht gespeichert werden.",200,y+231,13,RUBY,bold,Paint.Align.CENTER);
            combatButton(c,40,y+294,320,47,"Erneut speichern",RETRY_BATTLE_SAVE,0xff28776b,MINT);
        }
    }
    private void filterOption(Canvas c,int index,float x,float y,float w,float hh){
        boolean checked=(filters&(1<<index))!=0;
        panel(c,x,y,w,hh,6,checked?0xff28675d:0xff243f50,checked?MINT:0xff527b88);
        panel(c,x+8,y+(hh-20)/2,20,20,4,checked?0xff58c1a8:INK,checked?MINT:LINE);
        if(checked)text(c,"✓",x+18,y+hh/2+5,15,INK,heavy,Paint.Align.CENTER);
        boundedText(c,filterLabels[index],x+34,y+3,x+w-5,y+hh-3,13,WHITE,bold,Paint.Align.LEFT);
        modalHits.add(new Hit(x,y,x+w,y+hh,FILTER_TOGGLE+index));
    }
    private void drawFilters(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        float height=440,y=h*.5f-height/2;
        panel(c,18,y,364,height,12,0xff193642,0xff74c6b8);
        text(c,"SAMMLUNGSFILTER",34,y+29,20,WHITE,heavy,Paint.Align.LEFT);
        closeButton(c,340,y+8);
        text(c,"Besitz",34,y+60,13,MINT,heavy,Paint.Align.LEFT);
        filterOption(c,0,34,y+68,160,40);filterOption(c,1,206,y+68,160,40);
        text(c,"Kartentyp",34,y+131,13,MINT,heavy,Paint.Align.LEFT);
        for(int i=0;i<3;i++)filterOption(c,i+2,34+i*112,y+139,106,38);
        text(c,"Seltenheit",34,y+200,13,MINT,heavy,Paint.Align.LEFT);
        for(int i=0;i<3;i++)filterOption(c,i+5,34+i*112,y+208,106,38);
        text(c,"Weitere Filter",34,y+268,13,MINT,heavy,Paint.Align.LEFT);
        filterOption(c,8,34,y+276,332,38);filterOption(c,9,34,y+320,332,38);
        text(c,filteredCount()+" von "+CardCatalog.ALL.length+" Karten",200,y+380,13,MUTED,bold,Paint.Align.CENTER);
        actionButton(c,34,y+391,160,36,"Zurücksetzen",CLEAR_FILTER,true,0xff40586a,LINE);
        actionButton(c,206,y+391,160,36,"Fertig",CLOSE,true,0xff28665c,MINT);
    }
    private void drawEssencePreview(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        if(preview==null||profile.deckCount()==0){overlay=NONE;return;}
        preview.update(SystemClock.uptimeMillis());
        float y=h*.5f-196;
        panel(c,18,y,364,392,12,0xff193642,0xff74c6b8);
        text(c,"KAMPFESSENZ-TEST",34,y+30,20,WHITE,heavy,Paint.Align.LEFT);
        closeButton(c,340,y+8);
        text(c,"Vorschau – noch kein Kampf",34,y+54,13,MUTED,bold,Paint.Align.LEFT);
        text(c,preview.balance()+" / "+BattleEssence.CAP,34,y+88,25,WHITE,heavy,Paint.Align.LEFT);
        text(c,preview.balance()==BattleEssence.CAP?"Voll":"Nächste Essenz: "+decimalOne((1-preview.progress())*preview.secondsPerUnit())+" s",366,y+86,13,MINT,bold,Paint.Align.RIGHT);
        for(int i=0;i<BattleEssence.CAP;i++){
            float x=34+i*28;
            panel(c,x,y+100,23,27,4,0xff192838,0xff537d90);
            float f=i<preview.balance()?1:i==preview.balance()?preview.progress():0;
            if(f>0)round(c,x+3,y+124-21*f,x+20,y+124,2,0xff55c8a9);
        }
        text(c,"Tippe auf eine Karte, um Essenz zu verbrauchen.",34,y+150,12,MUTED,bold,Paint.Align.LEFT);
        for(int i=0;i<10;i++){
            int id=profile.deck[i];float x=29+(i%5)*69,yy=y+163+(i/5)*103;
            if(profile.owned(id)){
                drawCard(c,id,x,yy,64,92,true);
                if(preview.balance()>=CardCatalog.ALL[id].cost)modalHits.add(new Hit(x,yy,x+64,yy+92,TEST_CARD+id));
                else fill(c,x+3,yy+3,x+61,yy+89,0xa5112430);
            }else{
                panel(c,x,yy,64,92,6,0xff203747,LINE);
                text(c,"—",x+32,yy+51,17,MUTED,bold,Paint.Align.CENTER);
            }
        }
        text(c,"Deck "+(profile.activeDeck+1)+" · 1 Essenz alle "+decimalTwo(preview.secondsPerUnit())+" s",200,y+378,13,MINT,bold,Paint.Align.CENTER);
    }
    private void drawDevTools(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        if(!BuildConfig.DEBUG||!profile.development)return;
        float y=h*.5f-177;
        panel(c,18,y,364,407,12,0xff193642,0xffd7b4ff);
        text(c,"DEVELOPMENT",34,y+29,20,0xffeddbff,heavy,Paint.Align.LEFT);
        closeButton(c,340,y+8);
        text(c,"Nur Test-Spielstand · getrennt vom Startmodus",34,y+51,12,MUTED,bold,Paint.Align.LEFT);
        coin(c,48,y+82,13);
        text(c,"Gold",70,y+80,13,GOLD,bold,Paint.Align.LEFT);
        text(c,String.format(Locale.GERMANY,"%,d",profile.gold),358,y+91,23,WHITE,heavy,Paint.Align.RIGHT);
        actionButton(c,34,y+104,158,43,"+ 1.000",GOLD_SMALL,true,0xff816126,GOLD);
        actionButton(c,208,y+104,158,43,"+ 10.000",GOLD_LARGE,true,0xff816126,GOLD);
        ruby(c,48,y+175,13);
        text(c,"Rubine",70,y+174,13,0xffffb3ca,bold,Paint.Align.LEFT);
        text(c,String.format(Locale.GERMANY,"%,d",profile.rubies),358,y+185,23,WHITE,heavy,Paint.Align.RIGHT);
        actionButton(c,34,y+198,158,43,"+ 50",RUBY_SMALL,true,0xff7f3b59,0xffff9fb7);
        actionButton(c,208,y+198,158,43,"+ 250",RUBY_LARGE,true,0xff7f3b59,0xffff9fb7);
        text(c,notice.isEmpty()?"Änderungen werden nur hier gespeichert.":notice,200,y+264,12,MINT,bold,Paint.Align.CENTER);
        actionButton(c,34,y+284,332,47,"Modus wechseln",MODE_SWITCH,true,0xff3f536b,0xffc7d9f3);
        actionButton(c,34,y+341,332,46,"Stage-Test · Spielergebnis",OPEN_STAGE_TEST,true,0xff505075,0xffd7b4ff);
    }
    private void stageImage(Canvas c,Bitmap image,float x,float y,float w,float hh){
        if(image==null){isoCube(c,x+w/2,y+hh/2,Math.min(w,hh)*.24f,0xffe6c876,0xff63c49b,0xff2e816b);return;}
        float k=Math.min(w/image.getWidth(),hh/image.getHeight());
        float dw=image.getWidth()*k,dh=image.getHeight()*k;
        color(0xffffffff);c.drawBitmap(image,null,new RectF(x+(w-dw)/2,y+(hh-dh)/2,x+(w+dw)/2,y+(hh+dh)/2),p);
    }
    private String pointsText(int points){return String.format(Locale.GERMANY,"%,d",points);}
    private void roadNode(Canvas c,float yy,int points,boolean claimed){
        circle(c,40,yy,22,0xff173b42);circle(c,40,yy,19,claimed?0xff367d59:0xff254956);
        octagon(c,40,yy,15,claimed?0xff9fdfaa:0xff85a6b0);
        octagon(c,40,yy,12,0xff193b43);
        text(c,pointsText(points),40,yy+5,fitText(pointsText(points),26,14,heavy),claimed?MINT:WHITE,heavy,Paint.Align.CENTER);
    }
    private void roadReward(Canvas c,int index,float y){
        boolean got=(profile.rewardedMilestones&(1<<index))!=0;
        panel(c,78,y,295,89,10,got?0xff294e43:0xff1a3645,got?0xff8adaae:0xff648b91);
        // Chunky mineral trail tile and reward marker, not a copied ladder UI.
        float ix=114,iy=y+44;
        isoCube(c,ix,iy+11,24,0xff83a75a,0xff5a6943,0xff374c36);
        if(StageProgress.GOLD[index]>0)coin(c,ix,iy-10,15);else ruby(c,ix,iy-10,15);
        String amount=StageProgress.GOLD[index]>0?pointsText(StageProgress.GOLD[index])+" Gold":pointsText(StageProgress.RUBIES[index])+" Rubine";
        text(c,amount,154,y+32,20,StageProgress.GOLD[index]>0?GOLD:0xffffb3ca,heavy,Paint.Align.LEFT);
        text(c,got?"Erhalten":"Bei "+StageProgress.MILESTONES[index]+" Siegespunkten",154,y+55,12,got?MINT:MUTED,bold,Paint.Align.LEFT);
        if(got){circle(c,351,y+19,10,0xff4b9d6a);text(c,"✓",351,y+24,13,WHITE,heavy,Paint.Align.CENTER);}
        else lock(c,350,y+21,8,MUTED);
        roadNode(c,y+44,StageProgress.MILESTONES[index],got);
    }
    private void stageCards(Canvas c,float x,float y,float w,float height){
        float gap=6,cw=(w-3*gap)/4;
        for(int i=0;i<4;i++){
            int id=CardCatalog.FOREST_START+i;
            float xx=x+i*(cw+gap);
            panel(c,xx,y,cw,height,6,0xff15343b,CardCatalog.ALL[id].rarity.color);
            drawArt(c,id,xx+4,y+4,cw-8,height-34);
            if(!profile.owned(id)){
                fill(c,xx+4,y+4,xx+cw-4,y+height-30,0x8512202b);
                lock(c,xx+cw/2,y+(height-30)/2,10,WHITE);
            }
            String name=CardCatalog.ALL[id].name;
            if(i==3){
                text(c,"Kronenwacht",xx+cw/2,y+height-17,fitText("Kronenwacht",cw-7,10,bold),WHITE,bold,Paint.Align.CENTER);
                text(c,"Turm",xx+cw/2,y+height-6,10,WHITE,bold,Paint.Align.CENTER);
            }else text(c,name,xx+cw/2,y+height-11,fitText(name,cw-7,11,bold),WHITE,bold,Paint.Align.CENTER);
        }
    }
    private void drawStageRoad(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xf009202e);
        float y=modalY(),bottom=modalBottom();
        panel(c,12,y,376,91,11,0xff193b48,0xff6ba5a2);
        text(c,"STAGE-PFAD",28,y+28,21,WHITE,heavy,Paint.Align.LEFT);
        closeButton(c,342,y+8);
        text(c,profile.stageName(),28,y+52,14,MINT,bold,Paint.Align.LEFT);
        crown(c,296,y+50,12);
        text(c,pointsText(profile.victoryPoints)+" SP",369,y+54,fitText(pointsText(profile.victoryPoints)+" SP",67,17,heavy),GOLD,heavy,Paint.Align.RIGHT);
        round(c,28,y+65,372,y+81,5,0xff0a2432);
        float f=Math.min(1f,profile.victoryPoints/(float)StageProgress.FOREST_THRESHOLD);
        if(f>0)round(c,30,y+67,30+340*f,y+79,4,0xff69c893);
        outlined(c,profile.forestUnlocked()?"Stage 1 erreicht":profile.victoryPoints+" / 250 SP",200,y+77,11,WHITE,INK,1.3f,bold,Paint.Align.CENTER);

        roadTop=y+102;roadBottom=bottom-53;
        float contentH=960;
        stageMaxScroll=Math.max(0,contentH-(roadBottom-roadTop));
        if(stageScroll<0)stageScroll=profile.forestUnlocked()?0:stageMaxScroll*(1-f);
        stageScroll=Math.max(0,Math.min(stageMaxScroll,stageScroll));
        c.save();c.clipRect(0,roadTop,400,roadBottom);c.translate(0,roadTop-stageScroll);
        gradientRect(c,0,0,400,contentH,0xff193d36,0xff122c40);
        line(c,40,40,40,902,8,0xff3d716e);
        line(c,40,40,40,902,3,0xff9cc6aa);
        // Current score marker interpolates between thresholds and remains visible on the trail.
        float marker=roadScoreY(Math.min(250,profile.victoryPoints));
        circle(c,40,marker,28,0xffb7e9bc);circle(c,40,marker,24,0xff387963);
        panel(c,78,8,295,337,11,0xff234b40,profile.forestUnlocked()?MINT:0xff6d9887);
        text(c,"STAGE 1",95,32,12,GOLD,heavy,Paint.Align.LEFT);
        text(c,profile.forestUnlocked()?"FREIGESCHALTET":"250 SP",359,32,12,MINT,heavy,Paint.Align.RIGHT);
        stageImage(c,forestArt,94,34,265,185);
        outlined(c,"Waldlichtung",225,218,23,WHITE,INK,1.6f,heavy,Paint.Align.CENTER);
        text(c,"+ 2.000 Gold  ·  + 100 Rubine",225,240,13,GOLD,bold,Paint.Align.CENTER);
        text(c,profile.forestUnlocked()?"Neue Karten erhältlich":"Neue Karten ab Stage 1",225,258,12,MUTED,bold,Paint.Align.CENTER);
        stageCards(c,90,265,271,70);
        roadNode(c,215,250,profile.forestUnlocked());
        for(int i=3;i>=0;i--)roadReward(c,i,360+(3-i)*102);
        panel(c,78,778,295,172,11,0xff243e4b,0xff7595b5);
        stageImage(c,arenaArt,93,790,265,105);
        text(c,"Ausbildungs Lager",225,914,19,WHITE,heavy,Paint.Align.CENTER);
        text(c,"START · 0 SP",225,935,12,GOLD,bold,Paint.Align.CENTER);
        roadNode(c,864,0,true);
        // A separate score pointer avoids covering threshold labels.
        poly(c,new float[]{9,marker,21,marker-8,21,marker+8},MINT);
        c.restore();
        if(stageMaxScroll>0){
            float track=roadBottom-roadTop,thumb=Math.max(22,track*track/(track+stageMaxScroll));
            round(c,391,roadTop,395,roadBottom,2,0xff233a45);
            float yy=roadTop+(track-thumb)*stageScroll/stageMaxScroll;
            round(c,391,yy,395,yy+thumb,2,0xff8acbb4);
        }
        actionButton(c,104,bottom-45,192,42,"Zurück",CLOSE,true,0xff305b64,0xff96c2bd);
    }
    private float roadScoreY(int points){
        int[] ps={0,50,100,150,200,250};
        float[] ys={864,710,608,506,404,215};
        for(int i=1;i<ps.length;i++)if(points<=ps[i]){
            float f=(points-ps[i-1])/(float)(ps[i]-ps[i-1]);return ys[i-1]+f*(ys[i]-ys[i-1]);
        }
        return ys[5];
    }
    private void drawStageTest(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        if(!BuildConfig.DEBUG||!profile.development)return;
        float y=h*.5f-210;
        panel(c,18,y,364,420,12,0xff193642,0xffd7b4ff);
        text(c,"STAGE-TEST",34,y+30,22,WHITE,heavy,Paint.Align.LEFT);
        closeButton(c,340,y+8);
        text(c,"Nur Development · kein echter Kampf",34,y+54,13,MUTED,bold,Paint.Align.LEFT);
        text(c,profile.stageName()+"  ·  "+pointsText(profile.victoryPoints)+" SP",34,y+84,15,GOLD,heavy,Paint.Align.LEFT);
        text(c,"Von dir zerstörte Türme",34,y+113,14,MINT,bold,Paint.Align.LEFT);
        for(int i=0;i<4;i++)actionButton(c,34+i*84,y+123,78,43,String.valueOf(i),MY_TOWERS+i,true,myTowers==i?0xff2f8063:0xff344a5c,myTowers==i?MINT:LINE);
        text(c,"Vom Gegner zerstörte Türme",34,y+194,14,0xffffa7a5,bold,Paint.Align.LEFT);
        for(int i=0;i<4;i++)actionButton(c,34+i*84,y+204,78,43,String.valueOf(i),THEIR_TOWERS+i,true,theirTowers==i?0xff8a4c55:0xff344a5c,theirTowers==i?0xffffa7a5:LINE);
        int delta=StageProgress.delta(myTowers,theirTowers);
        text(c,(delta>0?"+":"")+delta+" Siegespunkte",200,y+278,23,delta>=0?MINT:0xffffa7a5,heavy,Paint.Align.CENTER);
        actionButton(c,34,y+291,332,47,"Ergebnis übernehmen",APPLY_MATCH,true,0xff2b7663,MINT);
        if(!notice.isEmpty())wrap(c,notice,200,y+365,319,13,WHITE,bold,Paint.Align.CENTER,2,19);
        text(c,"25 / 28 / 32 SP · Unentschieden 0",200,y+405,11,MUTED,bold,Paint.Align.CENTER);
    }
    private void drawStageUnlock(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xef071e28);
        float y=Math.max(modalY(),h*.5f-270);
        float end=Math.min(modalBottom(),y+535),sec=(SystemClock.uptimeMillis()-unlockStarted)/1000f;
        panel(c,15,y,370,end-y,13,0xff1c463b,0xffb9e4a0);
        for(int i=0;i<25;i++){
            float xx=22+(i*83%354),yy=y+8+(i*57+sec*(42+i%5*11))%Math.max(1,end-y-24);
            square(c,xx,yy,2+i%3,i%3==0?GOLD:i%3==1?MINT:0xffe3c2ff,sec*84+i*31);
        }
        outlined(c,"GLÜCKWUNSCH!",200,y+43,29,GOLD,INK,2,heavy,Paint.Align.CENTER);
        text(c,"STAGE 1 FREIGESCHALTET",200,y+66,14,MINT,heavy,Paint.Align.CENTER);
        float bob=3*(float)Math.sin(sec*3);
        stageImage(c,forestArt,47,y+72+bob,306,211);
        outlined(c,"Waldlichtung",200,y+278,26,WHITE,INK,2,heavy,Paint.Align.CENTER);
        panel(c,33,y+290,163,57,7,0xff3d5437,0xffdfc56d);
        coin(c,56,y+318,14);text(c,"+ 2.000 Gold",119,y+323,15,GOLD,heavy,Paint.Align.CENTER);
        panel(c,204,y+290,163,57,7,0xff3e4655,0xffffa2bc);
        ruby(c,227,y+318,14);text(c,"+ 100 Rubine",290,y+323,15,0xffffb3ca,heavy,Paint.Align.CENTER);
        text(c,"Neue Karten im Belohnungspool",200,y+367,13,MINT,bold,Paint.Align.CENTER);
        stageCards(c,28,y+379,344,85);
        text(c,profile.development?"Development: Testkarten bereits verfügbar":"Karten bleiben gesperrt, bis du sie erhältst.",200,y+479,12,MUTED,bold,Paint.Align.CENTER);
        actionButton(c,33,end-49,334,39,"Weiter zum Stage-Pfad",CLOSE,true,0xff356d55,MINT);
    }

    private void drawDeckPicker(Canvas c){
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        float y=Math.max(modalY(),h*.5f-(overlay==SLOTS?160:220));
        float bottom=Math.min(modalBottom(),y+(overlay==SLOTS?320:440));
        panel(c,18,y,364,bottom-y,12,0xff193642,0xff74c6b8);
        closeButton(c,340,y+8);
        if(overlay==SLOTS){
            text(c,"DECKPLATZ WÄHLEN",34,y+29,19,WHITE,heavy,Paint.Align.LEFT);
            text(c,CardCatalog.ALL[selectedCard].name,34,y+54,13,MINT,bold,Paint.Align.LEFT);
            for(int i=0;i<10;i++){
                float xx=28+(i%5)*69,yy=y+78+(i/5)*103;
                int id=profile.deck[i];
                if(id>=0){drawCard(c,id,xx,yy,64,87,true);}
                else{
                    panel(c,xx,yy,64,87,6,0xff236255,0xff80e7c2);
                    text(c,"+",xx+32,yy+43,29,WHITE,heavy,Paint.Align.CENTER);
                    text(c,"Platz "+(i+1),xx+32,yy+69,11,WHITE,bold,Paint.Align.CENTER);
                    modalHits.add(new Hit(xx,yy,xx+64,yy+87,ADD_SLOT+i));
                }
            }
            text(c,"Wähle einen freien Platz.",200,bottom-18,13,MUTED,bold,Paint.Align.CENTER);
        }else{
            text(c,"PLATZ "+(selectedSlot+1)+" BESETZEN",34,y+29,19,WHITE,heavy,Paint.Align.LEFT);
            text(c,"Wähle eine freigeschaltete Karte.",34,y+54,13,MUTED,bold,Paint.Align.LEFT);
            int n=0,available=0;
            for(int id=0;id<CardCatalog.ALL.length;id++)if(profile.owned(id)&&profile.deckSlot(id)<0)available++;
            float cellH=Math.min(108,(bottom-y-86)/Math.max(3,(available+3)/4));
            for(int id=0;id<CardCatalog.ALL.length;id++)if(profile.owned(id)&&profile.deckSlot(id)<0){
                float xx=29+(n%4)*86,yy=y+71+(n/4)*(cellH+2);
                panel(c,xx,yy,80,cellH,6,0xff244653,CardCatalog.ALL[id].rarity.color);
                drawArt(c,id,xx+4,yy+4,72,cellH-35);
                wrap(c,CardCatalog.ALL[id].name,xx+40,yy+cellH-18,74,10,WHITE,bold,Paint.Align.CENTER,2,11);
                modalHits.add(new Hit(xx,yy,xx+80,yy+cellH,PICK_ID+id));n++;
            }
            if(n==0){
                cardsIcon(c,200,y+126,29,MUTED);
                wrap(c,"Alle freigeschalteten Karten sind bereits im Deck.",200,y+179,290,16,WHITE,bold,Paint.Align.CENTER,3,21);
                wrap(c,"Entferne zuerst eine Karte oder sammle neue Karten.",200,y+239,290,13,MUTED,regular,Paint.Align.CENTER,2,18);
            }
        }
    }

    private void drawCardOverlay(Canvas c){
        if(selectedCard<0||selectedCard>=CardCatalog.ALL.length)return;
        modalHits.clear();fill(c,0,0,WIDTH,h,0xc006102b);
        CardCatalog.Card card=CardCatalog.ALL[selectedCard];
        boolean owned=profile.owned(selectedCard);int lv=profile.levels[selectedCard];
        float y=modalY(),bottom=modalBottom(),hh=bottom-y;
        float heroTop=y+37,heroH=Math.min(242,Math.max(105,hh-483)),heroBottom=heroTop+heroH;
        panel(c,13,y,374,hh,12,0xff143745,card.rarity.color);
        text(c,overlay==UPGRADE?"KARTE VERBESSERN":"KARTENARCHIV",28,y+25,14,GOLD,heavy,Paint.Align.LEFT);
        closeButton(c,344,y+5);

        // A wide, original voxel-art gallery with a crisp mineral frame.
        panel(c,24,heroTop,352,heroH,8,0xff0a242d,card.rarity.color);
        drawHeroArt(c,selectedCard,29,heroTop+5,342,heroH-10);
        gradientRect(c,29,heroBottom-67,371,heroBottom-5,0x00051420,0xf2081926);
        octagon(c,50,heroTop+27,15,0xff372553);octagon(c,50,heroTop+27,12,0xff9065d5);
        outlined(c,String.valueOf(card.cost),50,heroTop+32,17,WHITE,INK,1.8f,heavy,Paint.Align.CENTER);
        if(!owned){panel(c,255,heroTop+11,107,25,5,0xe5232937,0xffb6bec7);text(c,"GESPERRT",308,heroTop+28,11,WHITE,heavy,Paint.Align.CENTER);}
        outlined(c,card.name,200,heroBottom-27,fitText(card.name,325,24,heavy),WHITE,INK,2.4f,heavy,Paint.Align.CENTER);
        outlined(c,owned?"LEVEL "+lv:"LEVEL 1 · VORSCHAU",200,heroBottom-10,13,card.rarity.color,INK,1.7f,heavy,Paint.Align.CENTER);

        float metaY=heroBottom+8;
        propertyBox(c,25,metaY,101,38,"SELTENHEIT",card.rarity.label,card.rarity.color);
        propertyBox(c,132,metaY,132,38,"KARTENTYP",card.type,WHITE);
        propertyBox(c,270,metaY,105,38,"LEBENSPUNKTE",card.health(Math.max(1,lv)),card.hp>0?MINT:MUTED);
        float essenceY=metaY+46;
        panel(c,25,essenceY,350,28,5,0xff091f2c,0xff53978f);
        text(c,"KARTENESSENZ",34,essenceY+18,11,MUTED,heavy,Paint.Align.LEFT);
        float bx=151,bw=151,frac=owned?(lv>=20?1f:Math.min(1f,profile.essence[selectedCard]/(float)card.upgradeEssence(lv))):0;
        round(c,bx,essenceY+8,bx+bw,essenceY+20,3,0xff263c49);
        if(frac>0)round(c,bx,essenceY+8,bx+bw*frac,essenceY+20,3,0xff68c4a4);
        outlined(c,owned?essenceLabel(selectedCard):"0 / "+card.upgradeEssence(1),364,essenceY+19,13,WHITE,INK,1.3f,bold,Paint.Align.RIGHT);

        float tabsY=essenceY+36,bodyY=tabsY+41,footerY=bottom-53,bodyBottom=footerY-24;
        if(overlay==UPGRADE){
            // Preview remains available at every level; confirmation is separate.
            panel(c,25,tabsY,350,Math.max(60,bodyBottom-tabsY),8,0xffe1e9e3,0xffa4beb4);
            int dark=0xff20363f,sub=0xff4a666a;
            if(!owned||lv>=20){
                text(c,owned?"MAXIMUM ERREICHT":"NOCH GESPERRT",200,tabsY+43,21,dark,heavy,Paint.Align.CENTER);
                wrap(c,owned?"Diese Karte hat Level 20 erreicht.":"Sammle die Karte, um sie später zu verbessern.",200,tabsY+72,295,14,sub,bold,Paint.Align.CENTER,3,19);
            }else{
                int need=card.upgradeEssence(lv),cost=card.upgradeGold(lv);
                text(c,"Level "+lv+"  →  "+(lv+1),200,tabsY+32,22,dark,heavy,Paint.Align.CENTER);
                float rY=tabsY+46,step=Math.min(51,Math.max(31,(bodyBottom-rY-8)/3));
                upgradeMetric(c,rY,step,"Kartenessenz",profile.essence[selectedCard]+" / "+need,profile.essence[selectedCard]>=need);
                upgradeMetric(c,rY+step,step,"Goldkosten",String.format(Locale.GERMANY,"%,d",cost),profile.gold>=cost);
                text(c,"Dein Gold: "+String.format(Locale.GERMANY,"%,d",profile.gold),200,rY+2*step+17,13,sub,bold,Paint.Align.CENTER);
            }
            String status=!notice.isEmpty()?notice:!owned?"Karte nicht freigeschaltet":lv>=20?"Levelmaximum":profile.canUpgrade(selectedCard)?"Upgrade verfügbar":"Sammle mehr Kartenessenz oder Gold.";
            text(c,status,200,footerY-8,fitText(status,340,12,bold),profile.canUpgrade(selectedCard)?MINT:0xffffcd9e,bold,Paint.Align.CENTER);
            actionButton(c,25,footerY,350,42,lv>=20?"Maximum":!owned?"Gesperrt":"Bestätigen",CONFIRM,profile.canUpgrade(selectedCard),0xff8a6424,GOLD);
            return;
        }
        actionButton(c,25,tabsY,169,35,"Info",TAB_GENERAL,true,infoTab==0?0xff34776e:0xff263f53,infoTab==0?MINT:0xff668698);
        actionButton(c,206,tabsY,169,35,"Werteblatt",TAB_STATS,true,infoTab==1?0xff34776e:0xff263f53,infoTab==1?MINT:0xff668698);
        float contentH=Math.max(55,bodyBottom-bodyY);
        panel(c,25,bodyY,350,contentH,8,0xffe1e9e3,0xffa4beb4);
        int dark=0xff20363f,sub=0xff4a666a;
        if(infoTab==0){
            text(c,"HINTERGRUND",39,bodyY+23,12,0xff48776c,heavy,Paint.Align.LEFT);
            float lineAfter=wrap(c,card.lore,39,bodyY+44,322,14,dark,regular,Paint.Align.LEFT,4,18);
            float rY=lineAfter+22;
            line(c,39,rY-11,361,rY-11,1,0xffaac5bc);
            text(c,"Einsatz-Essenz",39,rY+6,12,sub,bold,Paint.Align.LEFT);
            text(c,String.valueOf(card.cost),361,rY+6,16,dark,heavy,Paint.Align.RIGHT);
            text(c,"ROLLE IM DECK",39,rY+31,12,0xff48776c,heavy,Paint.Align.LEFT);
            wrap(c,card.role,39,rY+50,322,15,dark,bold,Paint.Align.LEFT,2,18);
        }else{
            String[][] stats=card.stats(Math.max(1,lv));
            // Use real font bounds, not guessed baselines; preserve padding above,
            // below and on both sides of each label/value in every rounded tile.
            float gap=5,cellW=165,cellH=(contentH-14-6*gap)/7f;
            for(int i=0;i<stats.length;i++){
                float xx=32+(i%2)*(cellW+6),yy=bodyY+7+(i/2)*(cellH+gap);
                boolean health=stats[i][0].startsWith("Lebenspunkte");
                round(c,xx,yy,xx+cellW,yy+cellH,5,health?0xffbadfd0:i%4<2?0xffc7dad2:0xffd4e2db);
                float pad=Math.min(4,cellH*.09f),split=yy+cellH*.47f;
                boundedText(c,stats[i][0],xx+8,yy+pad,xx+cellW-8,split-1,11,sub,bold,Paint.Align.LEFT);
                boundedText(c,stats[i][1],xx+8,split+1,xx+cellW-8,yy+cellH-pad,15,health?0xff175f49:dark,heavy,Paint.Align.LEFT);
            }
        }
        int slot=profile.deckSlot(selectedCard);
        String status=!notice.isEmpty()?notice:slot>=0?"Im Deck · Platz "+(slot+1):owned?"Nicht im Deck":!profile.cardAvailable(selectedCard)?"Erhältlich ab Waldlichtung":"Noch nicht erhalten";
        text(c,status,200,footerY-8,12,slot>=0||!notice.isEmpty()?MINT:MUTED,bold,Paint.Align.CENTER);
        actionButton(c,25,footerY,169,42,"Upgrade",OPEN_UPGRADE,true,0xff80612b,GOLD);
        boolean deckEnabled=owned&&(slot>=0||profile.deckCount()<10);
        actionButton(c,206,footerY,169,42,slot>=0?"− Aus Deck":"+ Ins Deck",DECK_ACTION,deckEnabled,slot>=0?0xff7f4951:0xff2e775f,slot>=0?0xffffb6ac:MINT);
    }

    private void propertyBox(Canvas c,float x,float y,float w,float hh,String label,String value,int ink){
        panel(c,x,y,w,hh,5,0xff244b55,0xff52888d);
        boundedText(c,label,x+6,y+4,x+w-6,y+16,10,MUTED,heavy,Paint.Align.CENTER);
        boundedText(c,value,x+6,y+18,x+w-6,y+hh-4,16,ink,heavy,Paint.Align.CENTER);
    }

    /** Fit text by both width and measured glyph bounds, centering the baseline.
     * Each text region is clipped independently as a final safety margin. */
    private void boundedText(Canvas c,String label,float l,float t,float r,float b,float maxSize,int ink,Typeface font,Paint.Align align){
        float width=r-l,height=b-t;
        if(width<=1||height<=1)return;
        p.setTypeface(font);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(maxSize);
        Rect glyph=new Rect();p.getTextBounds(label,0,label.length(),glyph);
        float textWidth=Math.max(.01f,Math.max(p.measureText(label),glyph.width()));
        float glyphHeight=Math.max(1f,glyph.height());
        float size=maxSize*Math.min(1f,Math.min(width/textWidth,height/glyphHeight));
        p.setTextSize(size);p.getTextBounds(label,0,label.length(),glyph);
        // Pixel rounding can change the bounds after rescaling.
        while(size>2&&(glyph.height()>height||Math.max(glyph.width(),p.measureText(label))>width)){
            size-=.25f;p.setTextSize(size);p.getTextBounds(label,0,label.length(),glyph);
        }
        float baseline=(t+b-glyph.top-glyph.bottom)*.5f;
        float x=align==Paint.Align.CENTER?(l+r)*.5f:align==Paint.Align.RIGHT?r:l;
        c.save();c.clipRect(l,t,r,b);text(c,label,x,baseline,size,ink,font,align);c.restore();
    }
    private void upgradeMetric(Canvas c,float y,float hh,String label,String value,boolean enough){
        round(c,35,y,365,y+hh-5,5,0xffc7d9d0);
        text(c,label,45,y+hh*.53f,13,0xff476267,bold,Paint.Align.LEFT);
        text(c,value,354,y+hh*.60f,19,enough?0xff247552:0xffa34644,heavy,Paint.Align.RIGHT);
    }
    private void closeButton(Canvas c,float x,float y){
        panel(c,x,y,31,31,6,0xff3a5961,0xffb3d2cb);
        line(c,x+9,y+9,x+22,y+22,2.5f,WHITE);line(c,x+22,y+9,x+9,y+22,2.5f,WHITE);
        modalHits.add(new Hit(x,y,x+31,y+31,CLOSE));
    }
    private void actionButton(Canvas c,float x,float y,float w,float hh,String label,int action,boolean enabled,int bg,int edge){
        panel(c,x,y,w,hh,7,enabled?bg:0xff43515a,enabled?edge:0xff72838a);
        outlined(c,label,x+w/2,y+hh*.64f,fitText(label,w-14,16,heavy),enabled?WHITE:0xffa9b5be,INK,1.5f,heavy,Paint.Align.CENTER);
        if(enabled)modalHits.add(new Hit(x,y,x+w,y+hh,action));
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
        String number=String.format(Locale.GERMANY,"%,d",amount);
        outlined(c,number,x+36,y+37,fitText(number,w-40,number.length()>4?16:19,heavy),WHITE,0xff0c183d,1.6f,heavy,Paint.Align.LEFT);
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
        if(profile.development&&BuildConfig.DEBUG)circle(c,365,y+30,4,0xffe8b3ff);
    }
    private void arena(Canvas c,float y) {
        // Original sign beneath the floating collectible arena model.
        panel(c,47,y,306,65,11,0xf0232d55,0xffcba75d);
        line(c,66,y+4,334,y+4,2,0xfff7ce75);
        text(c,profile.forestUnlocked()?"STAGE 1 · WALD":"STAGE · TRAINING",WIDTH/2,y+17,10,0xfff5ce78,heavy,Paint.Align.CENTER);
        outlined(c,profile.stageName(),WIDTH/2,y+39,22,WHITE,0xff101d37,2.0f,heavy,Paint.Align.CENTER);
        String ptext=profile.victoryPoints+" SP"+(profile.forestUnlocked()?"":" / 250");
        text(c,ptext+"  ·  Stage-Pfad ›",200,y+56,12,0xffefcf81,bold,Paint.Align.CENTER);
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
