package com.cubeclash.game;

import android.content.Context;
import android.content.SharedPreferences;

/** Separate local saves; only debug builds may open the development economy. */
final class PlayerProfile {
    static final int MAX_LEVEL=20;
    static final int START_ESSENCE=1;
    static final int MAX_CURRENCY=999999999;
    final boolean development;
    String name="Spieler";
    int level=1,xp=0,xpRequired=100,gold=10000,rubies=250,wins=0;
    int victoryPoints=0, rewardedMilestones=0;
    boolean pendingStageCelebration;
    final int[] levels=new int[CardCatalog.ALL.length];
    final int[] essence=new int[CardCatalog.ALL.length];
    static final int MAX_DECKS=5, DECK_SIZE=10;
    final int[][] decks=new int[MAX_DECKS][DECK_SIZE];
    int activeDeck;
    int[] deck;
    private final SharedPreferences preferences;

    PlayerProfile(Context context){this(context,false);}
    PlayerProfile(Context context,boolean testMode) {
        development=BuildConfig.DEBUG&&testMode;
        preferences=context.getSharedPreferences(development?"cubeclash_development":"cubeclash_profile",Context.MODE_PRIVATE);
        gold=Math.max(0,Math.min(MAX_CURRENCY,preferences.getInt("gold",10000)));
        rubies=Math.max(0,Math.min(MAX_CURRENCY,preferences.getInt("rubies",250)));
        wins=Math.max(0,preferences.getInt("wins",0));
        victoryPoints=Math.max(0,preferences.getInt("victory_points",0));
        rewardedMilestones=preferences.getInt("rewarded_milestones",0)&31;
        pendingStageCelebration=preferences.getInt("stage_celebration",0)==1;
        boolean migrate=preferences.getInt("economy_version",0)<4;
        SharedPreferences.Editor initial=preferences.edit().putInt("economy_version",4).putInt("gold",gold).putInt("rubies",rubies);
        for(int i=0;i<CardCatalog.ALL.length;i++){
            CardCatalog.Card card=CardCatalog.ALL[i];
            levels[i]=Math.max(0,Math.min(MAX_LEVEL,preferences.getInt("level_"+card.id,card.starter?1:0)));
            // Development unlocks the complete catalog, including existing test saves.
            // Never reset the level/essence of already-owned cards.
            boolean newlyUnlocked=development&&levels[i]==0;
            if(newlyUnlocked)levels[i]=1;
            // Replace the previous temporary 12-copy allowance only on migration.
            essence[i]=levels[i]==0?0:(migrate||newlyUnlocked)?START_ESSENCE:Math.max(0,preferences.getInt("essence_"+card.id,START_ESSENCE));
            initial.putInt("level_"+card.id,levels[i]).putInt("essence_"+card.id,essence[i]);
        }
        activeDeck=Math.max(0,Math.min(MAX_DECKS-1,preferences.getInt("active_deck",0)));
        for(int d=0;d<MAX_DECKS;d++){
            int[] defaults=d==0?CardCatalog.initialDeck():new int[DECK_SIZE];
            if(d!=0)java.util.Arrays.fill(defaults,-1);
            boolean[] seen=new boolean[levels.length];
            for(int i=0;i<DECK_SIZE;i++){
                int id=preferences.getInt(deckKey(d,i),defaults[i]);
                decks[d][i]=id>=0&&id<levels.length&&owned(id)&&!seen[id]?id:-1;
                if(decks[d][i]>=0)seen[decks[d][i]]=true;
                initial.putInt(deckKey(d,i),decks[d][i]);
            }
        }
        deck=decks[activeDeck];
        initial.putInt("active_deck",activeDeck);
        initial.putInt("wins",wins).putInt("victory_points",victoryPoints)
                .putInt("rewarded_milestones",rewardedMilestones).putInt("stage_celebration",pendingStageCelebration?1:0);
        initial.commit();
    }
    long earthNext(){return preferences.getLong("earth_next",0L);}
    ChestLoot.Roll pendingChest(){return ChestLoot.Roll.decode(preferences.getString("pending_chest",""));}
    boolean chestAvailable(ChestLoot.Type type,long now){
        // No league stages or clan memberships exist yet. Never bypass these gates in normal or dev.
        return type.accessible(development,false,false,now,earthNext());
    }
    int lootCount(ChestLoot.Item item){return Math.max(0,preferences.getInt("loot_"+item.key(),0));}
    private static int cappedAdd(int a,int b){return (int)Math.min(MAX_CURRENCY,(long)a+b);}
    synchronized ChestLoot.Roll openChest(ChestLoot.Type type,long now,java.util.Random random){
        if(pendingChest()!=null||!chestAvailable(type,now))return null;
        int n=0;for(int i=0;i<levels.length;i++)if(cardAvailable(i))n++;
        int[] eligible=new int[n];n=0;for(int i=0;i<levels.length;i++)if(cardAvailable(i))eligible[n++]=i;
        ChestLoot.Roll roll=ChestLoot.roll(type,eligible,random);
        int nextGold=gold,nextRubies=rubies;int[] nextLevels=levels.clone(),nextEssence=essence.clone();
        SharedPreferences.Editor edit=preferences.edit();
        for(ChestLoot.Item item:roll.items){
            switch(item.kind){
                case GOLD:nextGold=cappedAdd(nextGold,item.amount);break;
                case RUBIES:nextRubies=cappedAdd(nextRubies,item.amount);break;
                case CARD:
                    int i=item.id;nextLevels[i]=Math.max(1,nextLevels[i]);
                    nextEssence[i]=cappedAdd(nextEssence[i],item.amount);
                    edit.putInt("level_"+CardCatalog.ALL[i].id,nextLevels[i]).putInt("essence_"+CardCatalog.ALL[i].id,nextEssence[i]);break;
                default:edit.putInt("loot_"+item.key(),cappedAdd(lootCount(item),item.amount));
            }
        }
        edit.putInt("gold",nextGold).putInt("rubies",nextRubies).putString("pending_chest",roll.encode());
        if(type==ChestLoot.Type.EARTH)edit.putLong("earth_next",now+ChestLoot.EARTH_COOLDOWN);
        if(!edit.commit())return null;
        gold=nextGold;rubies=nextRubies;System.arraycopy(nextLevels,0,levels,0,levels.length);System.arraycopy(nextEssence,0,essence,0,essence.length);
        return roll;
    }
    boolean acknowledgeChest(){return preferences.edit().putString("pending_chest","").commit();}
    boolean owned(int id){return id>=0&&id<levels.length&&levels[id]>0;}
    int ownedCount(){int n=0;for(int l:levels)if(l>0)n++;return n;}
    private String deckKey(int d,int slot){return d==0?"deck_"+slot:"deck_"+d+"_slot_"+slot;}
    boolean selectDeck(int index){
        if(index<0||index>=MAX_DECKS)return false;
        if(!preferences.edit().putInt("active_deck",index).commit())return false;
        activeDeck=index;deck=decks[index];return true;
    }
    int deckCount(){return deckCount(activeDeck);}
    int deckCount(int index){int n=0;for(int i:decks[index])if(owned(i))n++;return n;}
    int deckTotalCost(){int sum=0;for(int id:deck)if(owned(id))sum+=CardCatalog.ALL[id].cost;return sum;}
    double averageDeckCost(){int count=deckCount();return count==0?0:deckTotalCost()/(double)count;}
    boolean forestUnlocked(){return StageProgress.forestUnlocked(rewardedMilestones);}
    String stageName(){return StageProgress.name(forestUnlocked());}
    boolean cardAvailable(int id){return id>=0&&id<CardCatalog.ALL.length&&(id<CardCatalog.FOREST_START||forestUnlocked());}
    static final class MatchResult{
        final int delta,actualDelta,gold,rubies;final boolean newStage;
        MatchResult(int delta,int actualDelta,int gold,int rubies,boolean newStage){
            this.delta=delta;this.actualDelta=actualDelta;this.gold=gold;this.rubies=rubies;this.newStage=newStage;
        }
    }
    /** Normal match completion is idempotent and saves points and milestone rewards in one commit. */
    synchronized MatchResult applyBattleResult(String matchId,int myTowers,int theirTowers){
        if(matchId==null||matchId.isEmpty())return null;
        if(matchId.equals(preferences.getString("last_battle_id",""))){
            return new MatchResult(preferences.getInt("last_battle_delta",0),preferences.getInt("last_battle_actual",0),
                    preferences.getInt("last_battle_gold",0),preferences.getInt("last_battle_rubies",0),preferences.getInt("last_battle_stage",0)==1);
        }
        return applyMatchResultInternal(myTowers,theirTowers,matchId);
    }
    synchronized MatchResult applyMatchResult(int myTowers,int theirTowers){return applyMatchResultInternal(myTowers,theirTowers,null);}
    private MatchResult applyMatchResultInternal(int myTowers,int theirTowers,String battleId){
        int delta=StageProgress.delta(myTowers,theirTowers);
        int next=StageProgress.pointsAfter(victoryPoints,delta);
        int newBits=StageProgress.reachedMask(next)&~rewardedMilestones;
        int nextMask=rewardedMilestones|newBits;
        int nextGold=(int)Math.min(MAX_CURRENCY,(long)gold+StageProgress.reward(newBits,StageProgress.GOLD));
        int nextRubies=(int)Math.min(MAX_CURRENCY,(long)rubies+StageProgress.reward(newBits,StageProgress.RUBIES));
        boolean unlock=!forestUnlocked()&&StageProgress.forestUnlocked(nextMask);
        int nextWins=delta>0&&wins<Integer.MAX_VALUE?wins+1:wins;
        boolean pending=pendingStageCelebration||unlock;
        SharedPreferences.Editor transaction=preferences.edit().putInt("victory_points",next).putInt("rewarded_milestones",nextMask)
                .putInt("wins",nextWins).putInt("gold",nextGold).putInt("rubies",nextRubies)
                .putInt("stage_celebration",pending?1:0);
        if(battleId!=null)transaction.putString("last_battle_id",battleId).putInt("last_battle_delta",delta)
                .putInt("last_battle_actual",next-victoryPoints).putInt("last_battle_gold",nextGold-gold)
                .putInt("last_battle_rubies",nextRubies-rubies).putInt("last_battle_stage",unlock?1:0);
        if(!transaction.commit())return null;
        MatchResult result=new MatchResult(delta,next-victoryPoints,nextGold-gold,nextRubies-rubies,unlock);
        victoryPoints=next;rewardedMilestones=nextMask;wins=nextWins;gold=nextGold;rubies=nextRubies;pendingStageCelebration=pending;
        return result;
    }
    MatchResult testMatch(int myTowers,int theirTowers){return BuildConfig.DEBUG&&development?applyMatchResult(myTowers,theirTowers):null;}
    void acknowledgeStage(){if(preferences.edit().putInt("stage_celebration",0).commit())pendingStageCelebration=false;}
    int deckSlot(int id){for(int i=0;i<deck.length;i++)if(deck[i]==id&&id>=0)return i;return -1;}
    boolean addToDeck(int id,int slot){
        if(!owned(id)||slot<0||slot>=deck.length||deck[slot]!=-1||deckSlot(id)>=0)return false;
        if(!preferences.edit().putInt(deckKey(activeDeck,slot),id).commit())return false;
        deck[slot]=id;return true;
    }
    boolean removeFromDeck(int id){
        int slot=deckSlot(id);
        if(slot<0||!preferences.edit().putInt(deckKey(activeDeck,slot),-1).commit())return false;
        deck[slot]=-1;return true;
    }
    boolean canUpgrade(int id){
        if(!owned(id)||levels[id]>=MAX_LEVEL)return false;
        CardCatalog.Card card=CardCatalog.ALL[id];
        return essence[id]>=card.upgradeEssence(levels[id])&&gold>=card.upgradeGold(levels[id]);
    }
    boolean upgrade(int id){
        if(!canUpgrade(id))return false;
        CardCatalog.Card card=CardCatalog.ALL[id];
        int lv=levels[id], newGold=gold-card.upgradeGold(lv), newEssence=essence[id]-card.upgradeEssence(lv);
        if(!preferences.edit().putInt("gold",newGold).putInt("level_"+card.id,lv+1)
                .putInt("essence_"+card.id,newEssence).commit()) return false;
        gold=newGold; essence[id]=newEssence; levels[id]=lv+1;
        return true;
    }
    // Never writes normal-account preferences, even if called outside the UI.
    boolean addTestCurrency(boolean goldCurrency,int amount){
        if(!BuildConfig.DEBUG||!development||amount<=0)return false;
        int old=goldCurrency?gold:rubies;
        int next=(int)Math.min(MAX_CURRENCY,(long)old+amount);
        if(next==old||!preferences.edit().putInt(goldCurrency?"gold":"rubies",next).commit())return false;
        if(goldCurrency)gold=next;else rubies=next;
        return true;
    }
}
