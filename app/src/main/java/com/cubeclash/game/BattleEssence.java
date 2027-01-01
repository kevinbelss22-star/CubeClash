package com.cubeclash.game;

/** Time-based fight energy, separate from collectible upgrade essence. */
final class BattleEssence {
    static final int CAP=12;
    static final long STEP_MS=3000;
    private int balance;
    private long clock, carry;
    BattleEssence(int initial,long now){balance=Math.max(0,Math.min(CAP,initial));clock=now;}
    void update(long now){
        if(now<=clock)return;
        long elapsed=now-clock;clock=now;
        if(balance==CAP){carry=0;return;}
        long total=carry+Math.min(elapsed,STEP_MS*CAP);
        long recovered=total/STEP_MS;
        balance=(int)Math.min(CAP,balance+recovered);
        carry=balance==CAP?0:total%STEP_MS;
    }
    boolean spend(int cost,long now){
        update(now);
        if(cost<=0||cost>balance)return false;
        balance-=cost;return true;
    }
    int balance(){return balance;}
    float progress(){return carry/(float)STEP_MS;}
    static double secondsPerUnit(){return STEP_MS/1000.0;}
}
