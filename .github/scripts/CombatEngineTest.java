package com.cubeclash.game;
import java.util.Arrays;
import java.util.Random;
public final class CombatEngineTest {
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    static int[] levels(int lv){int[] arr=new int[CardCatalog.ALL.length];Arrays.fill(arr,lv);return arr;}
    static CombatEngine game(){return new CombatEngine(CardCatalog.initialDeck(),levels(1),false,7,false);}
    static int slot(CombatEngine b,int id){for(int i=0;i<b.sides[0].hand.length;i++)if(b.sides[0].hand[i]==id)return i;return -1;}
    public static void main(String[] args){
        CombatEngine b=game();check(b.phase==CombatEngine.Phase.ROUND&&b.remaining()==300000,"5-minute round");
        check(b.towers[0].length==3&&b.towers[1].length==3&&b.towers[0][2].hp==3500,"six towers");
        b.advance(299950);check(b.phase==CombatEngine.Phase.ROUND&&b.remaining()==50,"exact round boundary");
        b.advance(50);check(b.phase==CombatEngine.Phase.BOOST&&b.remaining()==180000,"3-minute boost");
        check(b.sides[0].essence.spend(12,b.sides[0].energyClock),"empty essence");
        long step=BattleEssence.stepForAverage(b.sides[0].essence.secondsPerUnit());
        b.advance(step/2-50);check(b.sides[0].essence.balance()==0,"no early boost point");
        b.advance(50);check(b.sides[0].essence.balance()==1,"doubled boost regen");
        b.advance(180000-step/2);check(b.phase==CombatEngine.Phase.DRAIN,"exact drain boundary");
        b.towers[0][0].hp=24;b.towers[1][0].hp=50;
        b.advance(150);check(b.phase==CombatEngine.Phase.DRAIN&&b.towers[0][0].hp==6,"120 HP/s");
        b.advance(50);check(b.winner==1&&b.resultPlayer==0&&b.resultEnemy==1,"first tower at zero loses");
        b.advance(50000);check(b.winner==1&&b.towers[1][0].hp==26,"finish stops simulation");
        b=game();b.towers[1][0].hp=0;b.advance(300000);check(b.winner==0&&b.resultPlayer==1&&b.resultEnemy==0,"normal lead");
        b=game();b.advance(300000);b.towers[1][1].hp=0;b.advance(179950);check(b.phase==CombatEngine.Phase.BOOST,"full boost duration");b.advance(50);check(b.winner==0&&b.resultPlayer==1,"boost lead");
        b=game();b.towers[1][2].hp=0;b.advance(50);check(b.winner==0&&b.resultPlayer==3,"core destruction");
        b=game();b.advance(480000);b.towers[0][0].hp=6;b.towers[1][0].hp=6;b.advance(50);check(b.winner==2&&b.resultPlayer==b.resultEnemy,"simultaneous drain draw");
        b=game();int recruit=slot(b,2),oldEnergy=b.sides[0].essence.balance(),next=b.sides[0].next();
        check(recruit>=0&&b.deploy(0,recruit,3,7)==CombatEngine.Placement.OUTSIDE,"enemy side forbidden");check(b.sides[0].essence.balance()==oldEnergy,"reject is free");
        check(b.deploy(0,recruit,3,15.6f)==CombatEngine.Placement.OCCUPIED,"can't place on tower");
        check(b.deploy(0,recruit,3,12)==CombatEngine.Placement.OK&&b.units.size()==1,"deploy unit");
        check(b.sides[0].hand[recruit]==next&&b.sides[0].essence.balance()==oldEnergy-2,"cycle and cost");
        float initial=b.units.get(0).y;b.advance(1000);check(b.units.get(0).y<initial,"movement");
        b=game();int spell=slot(b,0);check(b.deploy(0,spell,3,4.4f)==CombatEngine.Placement.OK,"spell in enemy territory");b.advance(1600);
        check(b.towers[1][0].hp<2200&&b.towers[0][0].hp==2200,"spell damages enemy only");
        b=new CombatEngine(new int[]{10,5,6,2,8,4,0,3},levels(5),true,11,false);
        int building=slot(b,10);check(b.deploy(0,building,4.5f,14)==CombatEngine.Placement.OK,"building");CombatEngine.Unit u=b.units.get(0);check(u.hp==CardCatalog.ALL[10].scaled(820,5),"level scaling");b.advance(3000);check(u.y==14&&u.x==4.5f,"stationary");b.advance(40000);check(!b.units.contains(u),"building expires");
        b=game();CombatEngine.Unit ground=new CombatEngine.Unit(0,2,1,3,12),air=new CombatEngine.Unit(1,8,1,3,11.5f);
        b.units.add(ground);b.units.add(air);float hp=air.hp;b.advance(1000);check(air.hp==hp,"ground-only attack does not hit air");
        b=game();CombatEngine.Unit friend=new CombatEngine.Unit(0,2,1,6,13),healer=new CombatEngine.Unit(0,6,1,6,14);
        friend.hp=170;b.units.add(friend);b.units.add(healer);b.advance(1000);check(friend.hp>170,"healer");
        b=game();b.surrender();check(b.winner==1&&b.resultPlayer==0&&b.resultEnemy==3,"surrender");
        for(int seed=0;seed<12;seed++){
            b=new CombatEngine(CardCatalog.initialDeck(),levels(1),seed%2==0,seed);
            Random rng=new Random(seed);
            for(int i=0;i<1200&&b.phase!=CombatEngine.Phase.FINISHED;i++){
                if(i%4==0&&b.playable()){
                    int idx=rng.nextInt(b.sides[0].hand.length);CardCatalog.Card c=CardCatalog.ALL[b.sides[0].hand[idx]];
                    b.deploy(0,idx,rng.nextBoolean()?3:9,c.spell()?4.4f:12.4f);
                }
                b.advance(500);
                check(b.units.size()<=CombatEngine.MAX_UNITS,"unit cap");check(b.sides[0].essence.balance()<=12&&b.sides[1].essence.balance()<=12,"energy cap");
                for(CombatEngine.Unit actor:b.units)check(Float.isFinite(actor.x)&&Float.isFinite(actor.y)&&actor.x>=0&&actor.x<=12&&actor.y>=0&&actor.y<=20,"finite location");
            }
            check(b.phase==CombatEngine.Phase.FINISHED&&b.deployedEnemy>0,"AI match terminates");
            check((b.winner==0&&b.resultPlayer>b.resultEnemy)||(b.winner==1&&b.resultEnemy>b.resultPlayer)||(b.winner==2&&b.resultPlayer==b.resultEnemy),"winner score consistent");
            System.out.println("Seed "+seed+": "+b.resultPlayer+":"+b.resultEnemy+" at "+b.elapsed+"ms, "+b.deployedPlayer+"/"+b.deployedEnemy+" plays, "+b.reason);
        }
        System.out.println("PASS: live simulation, both timers, 2x boost, drain, tie, tower scoring, placement, cycling, level stats, AI, spells, healing and unit types");
    }
}
