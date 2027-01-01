package com.cubeclash.game;
public final class StageProgressTest {
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    public static void main(String[] args){
        int[] score={0,25,28,32};
        for(int p=0;p<=3;p++)for(int e=0;e<=3;e++)
            check(StageProgress.delta(p,e)==(p==e?0:p>e?score[p]:-score[e]),"match score "+p+":"+e);
        check(StageProgress.pointsAfter(10,-32)==0,"no negative rank");
        check(StageProgress.pointsAfter(100,-28)==72,"loss");
        check(StageProgress.reachedMask(249)==15&&!StageProgress.forestUnlocked(15),"stage locked at 249");
        check(StageProgress.reachedMask(250)==31&&StageProgress.forestUnlocked(31),"stage at 250");
        check(StageProgress.reward(31,StageProgress.GOLD)==3500&&StageProgress.reward(31,StageProgress.RUBIES)==175,"total currency");
        check((StageProgress.reachedMask(256)&~31)==0,"cannot repeat rewards");
        check(StageProgress.forestUnlocked(31|StageProgress.reachedMask(228)),"keep stage after losses");
        System.out.println("PASS: all 16 scores, permanent milestone claims, point floor and stage threshold.");
    }
}
