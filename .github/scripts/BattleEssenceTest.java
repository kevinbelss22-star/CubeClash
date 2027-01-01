package com.cubeclash.game;
public final class BattleEssenceTest {
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    public static void main(String[] args){
        check(BattleEssence.stepForAverage(0)==0,"empty deck");
        check(BattleEssence.stepForAverage(2)==2500,"cheap deck");
        check(BattleEssence.stepForAverage(3)==3000,"baseline deck");
        check(BattleEssence.stepForAverage(4)==3500,"heavy deck");
        check(BattleEssence.stepForAverage(5)==4000,"very heavy deck");
        check(BattleEssence.stepForAverage(2.75)==2900,"rounding");
        BattleEssence cheap=new BattleEssence(12,0,2);
        BattleEssence heavy=new BattleEssence(12,0,4);
        cheap.update(100000);heavy.update(100000);
        check(cheap.spend(4,100000)&&heavy.spend(4,100000),"spend after cap");
        cheap.update(102500);heavy.update(102500);
        check(cheap.balance()==9&&heavy.balance()==8,"actual rates differ");
        heavy.update(103500);check(heavy.balance()==9,"heavy recovery");
        check(!cheap.spend(10,102500)&&cheap.balance()==9,"reject unaffordable");
        cheap.update(200000);check(cheap.balance()==12&&cheap.progress()==0,"no excess banked");
        check(cheap.spend(2,200000),"spend at cap");
        cheap.update(201250);check(cheap.balance()==10&&cheap.progress()==.5f,"partial progress");
        cheap.spend(1,201250);cheap.update(202500);check(cheap.balance()==10,"spend retains phase");
        System.out.println("PASS: dynamic interval, actual regeneration, cap, spend and partial energy.");
    }
}
