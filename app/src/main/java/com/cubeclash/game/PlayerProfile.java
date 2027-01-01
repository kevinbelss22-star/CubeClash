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
    final int[] levels=new int[CardCatalog.ALL.length];
    final int[] essence=new int[CardCatalog.ALL.length];
    final int[] deck=CardCatalog.initialDeck();
    private final SharedPreferences preferences;

    PlayerProfile(Context context){this(context,false);}
    PlayerProfile(Context context,boolean testMode) {
        development=BuildConfig.DEBUG&&testMode;
        preferences=context.getSharedPreferences(development?"cubeclash_development":"cubeclash_profile",Context.MODE_PRIVATE);
        gold=Math.max(0,Math.min(MAX_CURRENCY,preferences.getInt("gold",10000)));
        rubies=Math.max(0,Math.min(MAX_CURRENCY,preferences.getInt("rubies",250)));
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
        boolean[] seen=new boolean[levels.length];
        for(int i=0;i<deck.length;i++){
            int id=preferences.getInt("deck_"+i,deck[i]);
            deck[i]=id>=0&&id<levels.length&&owned(id)&&!seen[id]?id:-1;
            if(deck[i]>=0)seen[deck[i]]=true;
            initial.putInt("deck_"+i,deck[i]);
        }
        initial.commit();
    }
    boolean owned(int id){return id>=0&&id<levels.length&&levels[id]>0;}
    int ownedCount(){int n=0;for(int l:levels)if(l>0)n++;return n;}
    int deckCount(){int n=0;for(int i:deck)if(owned(i))n++;return n;}
    int deckSlot(int id){for(int i=0;i<deck.length;i++)if(deck[i]==id&&id>=0)return i;return -1;}
    boolean addToDeck(int id,int slot){
        if(!owned(id)||slot<0||slot>=deck.length||deck[slot]!=-1||deckSlot(id)>=0)return false;
        if(!preferences.edit().putInt("deck_"+slot,id).commit())return false;
        deck[slot]=id;return true;
    }
    boolean removeFromDeck(int id){
        int slot=deckSlot(id);
        if(slot<0||!preferences.edit().putInt("deck_"+slot,-1).commit())return false;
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
