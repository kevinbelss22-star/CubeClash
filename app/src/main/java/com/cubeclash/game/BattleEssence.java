package com.cubeclash.game;

/** Time-based fight energy, separate from collectible upgrade essence.
 * A match snapshots the active deck's regeneration interval at its start. */
final class BattleEssence {
    static final int CAP=12;
    private final long stepMs;
    private int balance;
    private long clock, carry;

    /** Average of the costs of every occupied deck slot; 0 means no cards. */
    static long stepForAverage(double average){
        if(!Double.isFinite(average)||average<=0)return 0;
        // A 3.2-cost deck takes precisely 3.2 s per regenerated point.
        // Millisecond precision preserves meaningful differences even for ten-card decks.
        return Math.max(100L,Math.round(average*1000.0));
    }
    BattleEssence(int initial,long now,double average){
        stepMs=stepForAverage(average);
        if(stepMs==0)throw new IllegalArgumentException("Empty deck");
        balance=Math.max(0,Math.min(CAP,initial));clock=now;
    }
    void update(long now){
        if(now<=clock)return;
        long elapsed=now-clock;clock=now;
        if(balance==CAP){carry=0;return;}
        long total=carry+Math.min(elapsed,stepMs*CAP);
        long recovered=total/stepMs;
        balance=(int)Math.min(CAP,balance+recovered);
        carry=balance==CAP?0:total%stepMs;
    }
    boolean spend(int cost,long now){
        update(now);
        if(cost<=0||cost>balance)return false;
        balance-=cost;return true;
    }
    int balance(){return balance;}
    float progress(){return carry/(float)stepMs;}
    double secondsPerUnit(){return stepMs/1000.0;}
}
