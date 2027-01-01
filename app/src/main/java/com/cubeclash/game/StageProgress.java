package com.cubeclash.game;

/** Pure milestone and match-scoring rules for the two current stages. */
final class StageProgress {
    static final int FOREST_THRESHOLD=250;
    static final int[] MILESTONES={50,100,150,200,250};
    static final int[] GOLD={500,0,1000,0,2000};
    static final int[] RUBIES={0,25,0,50,100};
    private static final int[] TOWER_POINTS={0,25,28,32};
    static int delta(int playerTowers,int opponentTowers){
        if(playerTowers<0||playerTowers>3||opponentTowers<0||opponentTowers>3)
            throw new IllegalArgumentException("Invalid tower count");
        if(playerTowers==opponentTowers)return 0;
        return playerTowers>opponentTowers?TOWER_POINTS[playerTowers]:-TOWER_POINTS[opponentTowers];
    }
    static int pointsAfter(int current,int delta){
        return (int)Math.max(0,Math.min(Integer.MAX_VALUE,(long)current+delta));
    }
    static int reachedMask(int points){
        int result=0;
        for(int i=0;i<MILESTONES.length;i++)if(points>=MILESTONES[i])result|=1<<i;
        return result;
    }
    static int reward(int mask,int[] amounts){
        int amount=0;
        for(int i=0;i<MILESTONES.length;i++)if((mask&(1<<i))!=0)amount+=amounts[i];
        return amount;
    }
    static boolean forestUnlocked(int mask){return (mask&(1<<(MILESTONES.length-1)))!=0;}
    static String name(boolean forest){return forest?"Waldlichtung":"Ausbildungs Lager";}
}
