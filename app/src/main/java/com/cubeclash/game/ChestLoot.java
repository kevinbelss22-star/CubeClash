package com.cubeclash.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Pure loot table. Every roll contains distinct item identities; no stage-locked cards. */
final class ChestLoot {
    static final long EARTH_COOLDOWN=3*60*60*1000L;
    enum Type {
        EARTH("Erde-Kiste",2,3,0xffa4be76),
        DWARF("Zwergen-Kiste",4,6,0xffdca879),
        WAR("Kriegs-Kiste",6,9,0xffe69186),
        EMERALD("Smaragd-Kiste",8,10,0xff6ceac2),
        MYSTIC("Mystische Kiste",8,12,0xffd3a0ff),
        MUTATION("Mutation-Kiste",1,1,0xffb7e96b),
        CHAMPION("Champion-Kiste",1,1,0xffffd66b),
        LEAGUE("Liga-Kiste",8,15,0xffc7b5ff),
        CLAN("Clan-Kiste",6,10,0xff81d8f6);
        final String title;final int min,max,color;
        Type(String title,int min,int max,int color){this.title=title;this.min=min;this.max=max;this.color=color;}
        String range(){return min==max?min+" Belohnung":min+"–"+max+" verschiedene Belohnungen";}
        String contents(){
            switch(this){
                case EARTH:return "Gold und Karten deiner freigeschalteten Stages";
                case DWARF:return "Gold, Karten, Emotes, Banner, Banner-Icons";
                case WAR:return "Gold, Karten, Splitter, Emotes, Banner, Banner-Icons";
                case EMERALD:case MYSTIC:return "Gold, Rubine, Karten, Splitter, Marken, Emotes, Banner, Banner-Icons";
                case MUTATION:return "Genau ein zufälliger Mutationssplitter";
                case CHAMPION:return "Genau eine Champion-Karte oder eine Champion-Marke";
                default:return "Alle Beutearten, einschließlich mehrerer unterschiedlicher Karten";
            }
        }
        boolean accessible(boolean dev,boolean league,boolean clan,long now,long next) {
            switch(this){case EARTH:return now>=next;case LEAGUE:return league;case CLAN:return clan;default:return dev;}
        }
    }
    enum Kind {GOLD,RUBIES,CARD,FRAGMENT,TOKEN,EMOTE,BANNER,ICON,MUTATION,CHAMPION,CHAMPION_TOKEN}
    static final String[] EMOTES={"Winken","Jubel","Steinface","Lachen","Daumen hoch","Siegertanz","Staunen","Kampfgeist"};
    static final String[] BANNERS={"Waldwacht","Goldschmiede","Mondlicht","Feuerfels","Smaragdpfad","Nebelwald","Sternenwacht","Bergfeste"};
    static final String[] ICONS={"Eichenblatt","Amboss","Schild","Kristall","Flamme","Stern","Krone","Würfel"};
    static final String[] FRAGMENTS={"Erdsplitter","Goldsplitter","Saphirsplitter","Runensplitter"};
    static final String[] TOKENS={"Erdmarke","Goldmarke","Saphirmarke","Runenmarke"};
    static final String[] MUTATIONS={"Dornenkern","Kristallkern","Glutkern","Sturmkern"};
    static final String[] CHAMPIONS={"Runenmeister","Bergwächter","Dämmerjäger"};
    static final class Item {
        final Kind kind;final int id,amount;
        Item(Kind kind,int id,int amount){this.kind=kind;this.id=id;this.amount=amount;}
        String key(){return kind.name()+"_"+id;}
        String name(){
            switch(kind){
                case GOLD:return "Gold";case RUBIES:return "Rubine";case CARD:return "Karte";
                case FRAGMENT:return FRAGMENTS[id];case TOKEN:return TOKENS[id];case EMOTE:return EMOTES[id];
                case BANNER:return BANNERS[id];case ICON:return ICONS[id];case MUTATION:return MUTATIONS[id];
                case CHAMPION:return CHAMPIONS[id];case CHAMPION_TOKEN:return "Champion-Marke";
                default:throw new AssertionError(kind);
            }
        }
        String category(){
            switch(kind){case GOLD:case RUBIES:return "Währung";case CARD:return "Karte";case FRAGMENT:return "Splitter";
                case TOKEN:return "Marke";case EMOTE:return "Emote";case BANNER:return "Banner";case ICON:return "Banner-Icon";
                case MUTATION:return "Mutationssplitter";case CHAMPION:return "Champion-Karte";default:return "Champion-Marke";}
        }
    }
    static final class Roll {
        final Type type;final List<Item> items;
        Roll(Type t,List<Item> items){type=t;this.items=Collections.unmodifiableList(new ArrayList<>(items));}
        String encode(){StringBuilder s=new StringBuilder(type.name());for(Item i:items)s.append(';').append(i.kind.name()).append(',').append(i.id).append(',').append(i.amount);return s.toString();}
        static Roll decode(String encoded){
            if(encoded==null||encoded.isEmpty())return null;
            try{
                String[] parts=encoded.split(";");Type t=Type.valueOf(parts[0]);ArrayList<Item> items=new ArrayList<>();
                for(int n=1;n<parts.length;n++){String[] p=parts[n].split(",");Item i=new Item(Kind.valueOf(p[0]),Integer.parseInt(p[1]),Integer.parseInt(p[2]));if(i.id<0||i.amount<=0)return null;items.add(i);}
                if(items.size()<t.min||items.size()>t.max)return null;return new Roll(t,items);
            }catch(RuntimeException e){return null;}
        }
    }
    static List<Item> collectibles(){
        ArrayList<Item> pool=new ArrayList<>();
        add(pool,Kind.EMOTE,EMOTES.length,1);add(pool,Kind.BANNER,BANNERS.length,1);add(pool,Kind.ICON,ICONS.length,1);
        add(pool,Kind.FRAGMENT,FRAGMENTS.length,1);add(pool,Kind.TOKEN,TOKENS.length,1);add(pool,Kind.MUTATION,MUTATIONS.length,1);
        add(pool,Kind.CHAMPION,CHAMPIONS.length,1);add(pool,Kind.CHAMPION_TOKEN,1,1);
        return pool;
    }
    private static void add(List<Item> list,Kind k,int count,int amount){for(int i=0;i<count;i++)list.add(new Item(k,i,amount));}
    static Roll roll(Type t,int[] eligible,Random rng){
        ArrayList<Item> result=new ArrayList<>(), pool=new ArrayList<>();
        if(t==Type.MUTATION){result.add(new Item(Kind.MUTATION,rng.nextInt(MUTATIONS.length),1));return new Roll(t,result);}
        if(t==Type.CHAMPION){result.add(rng.nextBoolean()?new Item(Kind.CHAMPION,rng.nextInt(CHAMPIONS.length),1):new Item(Kind.CHAMPION_TOKEN,0,1));return new Roll(t,result);}
        int factor=t==Type.EARTH?1:t==Type.DWARF?2:t==Type.WAR?3:t==Type.EMERALD?4:t==Type.MYSTIC?5:t==Type.CLAN?5:6;
        result.add(new Item(Kind.GOLD,0,60*factor+rng.nextInt(91*factor)));
        for(int id:eligible)pool.add(new Item(Kind.CARD,id,1+rng.nextInt(factor)));
        if(pool.isEmpty())throw new IllegalArgumentException("Need eligible cards");
        result.add(pool.remove(rng.nextInt(pool.size())));
        if(t!=Type.EARTH){
            add(pool,Kind.EMOTE,EMOTES.length,1);add(pool,Kind.BANNER,BANNERS.length,1);add(pool,Kind.ICON,ICONS.length,1);
            if(t!=Type.DWARF)add(pool,Kind.FRAGMENT,FRAGMENTS.length,1);
            if(t==Type.EMERALD||t==Type.MYSTIC||t==Type.LEAGUE||t==Type.CLAN){
                pool.add(new Item(Kind.RUBIES,0,2+rng.nextInt(4*factor)));
                add(pool,Kind.TOKEN,TOKENS.length,1);
            }
            if(t==Type.LEAGUE||t==Type.CLAN){
                add(pool,Kind.MUTATION,MUTATIONS.length,1);add(pool,Kind.CHAMPION,CHAMPIONS.length,1);add(pool,Kind.CHAMPION_TOKEN,1,1);
                // Rich chests always contain multiple distinct cards when possible.
                ArrayList<Item> cards=new ArrayList<>();for(Item item:pool)if(item.kind==Kind.CARD)cards.add(item);
                if(!cards.isEmpty()){Item second=cards.get(rng.nextInt(cards.size()));result.add(second);pool.remove(second);}
            }
        }
        int count=t.min+rng.nextInt(t.max-t.min+1);
        Collections.shuffle(pool,rng);
        for(Item item:pool){if(result.size()>=count)break;result.add(item);}
        if(result.size()<count)throw new IllegalStateException("Insufficient unique reward pool");
        return new Roll(t,result);
    }
    static long remaining(long now,long next){return Math.max(0,next-now);}
}
