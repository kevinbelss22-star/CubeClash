package com.cubeclash.game;

import android.content.Context;
import android.content.SharedPreferences;

/** Saved local economy: levels, essence copies, and gold are committed together. */
final class PlayerProfile {
    static final int MAX_LEVEL=20;
    static final int START_ESSENCE=12;
    String name="Spieler";
    int level=1,xp=0,xpRequired=100,gold=10000,rubies=250,wins=0;
    final int[] levels=new int[CardCatalog.ALL.length];
    final int[] essence=new int[CardCatalog.ALL.length];
    final int[] deck=CardCatalog.initialDeck();
    private final SharedPreferences preferences;

    PlayerProfile(Context context) {
        preferences=context.getSharedPreferences("cubeclash_profile",Context.MODE_PRIVATE);
        gold=Math.max(0,preferences.getInt("gold",10000));
        rubies=Math.max(0,preferences.getInt("rubies",250));
        for(int i=0;i<CardCatalog.ALL.length;i++){
            CardCatalog.Card card=CardCatalog.ALL[i];
            levels[i]=Math.max(0,Math.min(MAX_LEVEL,preferences.getInt("level_"+card.id,card.starter?1:0)));
            essence[i]=Math.max(0,preferences.getInt("essence_"+card.id,card.starter?START_ESSENCE:0));
        }
    }
    boolean owned(int id){return levels[id]>0;}
    int ownedCount(){int n=0;for(int l:levels)if(l>0)n++;return n;}
    int deckCount(){int n=0;for(int i:deck)if(i>=0&&owned(i))n++;return n;}
    boolean canUpgrade(int id){
        if(!owned(id)||levels[id]>=MAX_LEVEL)return false;
        CardCatalog.Card card=CardCatalog.ALL[id];
        return essence[id]>=card.upgradeEssence(levels[id])&&gold>=card.upgradeGold(levels[id]);
    }
    boolean upgrade(int id){
        if(!canUpgrade(id))return false;
        CardCatalog.Card card=CardCatalog.ALL[id];
        int lv=levels[id], newGold=gold-card.upgradeGold(lv), newEssence=essence[id]-card.upgradeEssence(lv);
        // A single commit is atomic; only update the live profile on success.
        if(!preferences.edit().putInt("gold",newGold).putInt("level_"+card.id,lv+1)
                .putInt("essence_"+card.id,newEssence).commit()) return false;
        gold=newGold; essence[id]=newEssence; levels[id]=lv+1;
        return true;
    }
}
