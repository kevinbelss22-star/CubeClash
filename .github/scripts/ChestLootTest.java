package com.cubeclash.game;
import java.util.*;
public class ChestLootTest {
 static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
 public static void main(String[] args){
  Random r=new Random(827);int[] eligible={0,1,2,3,4,5,6,7,8,9,10,11};
  for(ChestLoot.Type t:ChestLoot.Type.values()){
   Set<Integer> sizes=new HashSet<>();
   for(int n=0;n<1000;n++){
    ChestLoot.Roll roll=ChestLoot.roll(t,eligible,r);sizes.add(roll.items.size());Set<String> keys=new HashSet<>();int cards=0;
    check(roll.items.size()>=t.min&&roll.items.size()<=t.max,"range "+t);
    for(ChestLoot.Item i:roll.items){
     check(i.amount>0&&keys.add(i.key()),"positive distinct");
     if(i.kind==ChestLoot.Kind.CARD){cards++;check(i.id>=0&&i.id<12,"eligible only");}
     if(t==ChestLoot.Type.MUTATION)check(i.kind==ChestLoot.Kind.MUTATION&&i.amount==1,"mutation");
     if(t==ChestLoot.Type.CHAMPION)check((i.kind==ChestLoot.Kind.CHAMPION||i.kind==ChestLoot.Kind.CHAMPION_TOKEN)&&i.amount==1,"champion");
     if(t==ChestLoot.Type.EARTH)check(i.kind==ChestLoot.Kind.GOLD||i.kind==ChestLoot.Kind.CARD,"earth contents");
     if(t==ChestLoot.Type.DWARF)check(i.kind==ChestLoot.Kind.GOLD||i.kind==ChestLoot.Kind.CARD||i.kind==ChestLoot.Kind.EMOTE||i.kind==ChestLoot.Kind.BANNER||i.kind==ChestLoot.Kind.ICON,"dwarf contents");
     if(t==ChestLoot.Type.WAR)check(i.kind!=ChestLoot.Kind.RUBIES&&i.kind!=ChestLoot.Kind.TOKEN&&i.kind!=ChestLoot.Kind.MUTATION&&i.kind!=ChestLoot.Kind.CHAMPION&&i.kind!=ChestLoot.Kind.CHAMPION_TOKEN,"war contents");
    }
    if(t==ChestLoot.Type.LEAGUE||t==ChestLoot.Type.CLAN)check(cards>=2,"multiple different cards");
    check(ChestLoot.Roll.decode(roll.encode()).encode().equals(roll.encode()),"round trip");
   }
   check(sizes.size()==t.max-t.min+1,"all counts "+t);
  }
  long now=1000000000L;check(ChestLoot.Type.EARTH.accessible(false,false,false,now,now),"ready");
  check(!ChestLoot.Type.EARTH.accessible(false,false,false,now,now+1),"cooldown");
  for(ChestLoot.Type t:ChestLoot.Type.values())if(t!=ChestLoot.Type.EARTH)check(!t.accessible(false,false,false,now,0),"normal gates");
  check(!ChestLoot.Type.LEAGUE.accessible(true,false,true,now,0)&&ChestLoot.Type.LEAGUE.accessible(false,true,false,now,0),"league gate");
  check(!ChestLoot.Type.CLAN.accessible(true,true,false,now,0)&&ChestLoot.Type.CLAN.accessible(false,false,true,now,0),"clan gate");
  System.out.println("PASS: 9000 random rolls, unique rewards, ranges, stage eligibility, special chest rules and access gates");
 }
}
