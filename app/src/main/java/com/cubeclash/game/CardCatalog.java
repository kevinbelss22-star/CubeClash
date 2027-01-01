package com.cubeclash.game;

import java.util.Locale;

/** Original Cube Clash card definitions and the first, adjustable balance table. */
final class CardCatalog {
    enum Rarity {
        EARTH("Erde",0xffc19b73,0), GOLD("Gold",0xffffd063,1), SAPPHIRE("Saphir",0xff58a6ff,2);
        final String label; final int color; final int rank;
        Rarity(String label,int color,int rank){this.label=label;this.color=color;this.rank=rank;}
    }

    static final class Card {
        final String id,name,type,lore,role,target;
        final Rarity rarity;
        final int art;
        final boolean starter;
        final int cost, area, ranged, melee, hp, hitRate, count, spellHits, heal;
        final double speed, attackRate, duration;
        Card(String id,String name,String type,Rarity rarity,int art,boolean starter,int cost,
             String lore,String role,int area,int ranged,int melee,int hp,int hitRate,double speed,
             double attackRate,int count,int spellHits,double duration,int heal,String target) {
            this.id=id;this.name=name;this.type=type;this.rarity=rarity;this.art=art;
            this.starter=starter;this.cost=cost;this.lore=lore;this.role=role;this.area=area;
            this.ranged=ranged;this.melee=melee;this.hp=hp;this.hitRate=hitRate;this.speed=speed;
            this.attackRate=attackRate;this.count=count;this.spellHits=spellHits;
            this.duration=duration;this.heal=heal;this.target=target;
        }
        boolean spell(){return spellHits>0;}
        int scaled(int value,int level) {
            return value==0?0:(int)Math.round(value*Math.pow(1.075,Math.max(1,level)-1));
        }
        int upgradeEssence(int level){return 3+rarity.rank*2+Math.max(0,level-1)*2;}
        int upgradeGold(int level){return (120+rarity.rank*80)*level*level;}
        String val(int n,int level){return n==0?"—":String.valueOf(scaled(n,level));}
        String decimal(double v){return String.format(Locale.GERMANY,"%.2f",v);}
        String health(int level){return hp==0?"—":String.format(Locale.GERMANY,"%,d",scaled(hp,level));}
        String[][] stats(int level){
            double damage=scaled(Math.max(area,Math.max(ranged,melee)),level);
            double dps=spell()?damage*spellHits/duration:damage*attackRate;
            return new String[][]{
                {"Flächenschaden / Treffer",val(area,level)},
                {"Distanzschaden / Treffer",val(ranged,level)},
                {"Nahkampfschaden / Treffer",val(melee,level)},
                {"Lebenspunkte je Einheit",health(level)},
                {"Trefferrate",hitRate+" %"},
                {"Geschwindigkeit",speed==0?"—":decimal(speed)+" B/s"},
                {"Schaden/s je Einheit",damage==0?"—":decimal(dps)},
                {"Angriffstempo",attackRate==0?"—":decimal(attackRate)+" Angr./s"},
                {"Einheitenanzahl",spell()?"—":String.valueOf(count)},
                {"Zauber-Treffer",spell()?String.valueOf(spellHits):"—"},
                {"Zauber-Schaden/s",spell()?decimal(dps):"—"},
                {"Heilung/s",heal==0?"—":String.valueOf(scaled(heal,level))},
                {"Angriffsziel",target}
            };
        }
    }

    static final int FOREST_START=12;
    static final Card[] ALL = {
        new Card("holzpfahl","Holzpfahl-Salve","Zauber",Rarity.EARTH,R.drawable.card_holzpfahl,true,2,
            "Ein Hagel zugespitzter Trainingspfähle schlägt in einen kleinen Bereich des Lagers ein.",
            "Günstige Flächenkontrolle",42,0,0,0,100,0,0,0,3,1.5,0,"Boden"),
        new Card("funken","Funken-Schriftrolle","Zauber",Rarity.GOLD,R.drawable.card_funken,false,3,
            "Eine aufgerollte Rune setzt vier Funkenstöße frei und trifft Gegner in ihrem Wirkungsfeld.",
            "Zauberkontrolle gegen Schwärme",32,0,0,0,100,0,0,0,4,2.0,0,"Boden & Luft"),
        new Card("rekrut","Rekrut mit Holzschwert","Boden Einheit",Rarity.EARTH,R.drawable.card_rekrut,true,2,
            "Der erste Kämpfer des Ausbildungslagers trägt ein Holzschwert und viel Mut.",
            "Günstiger Nahkämpfer",0,0,75,520,95,1.6,1.0,1,0,0,0,"Boden"),
        new Card("speer","Steinspeer-Läufer","Boden Einheit",Rarity.EARTH,R.drawable.card_speer,true,3,
            "Der flinke Läufer hält mit seinem Steinspieß Abstand und jagt über die Übungswege.",
            "Mobiler Einzelziel-Angreifer",0,93,0,370,94,2.2,0.8,1,0,0,0,"Boden & Luft"),
        new Card("hammer","Kriegshammer-Lehrling","Boden Einheit",Rarity.GOLD,R.drawable.card_hammer,true,4,
            "Mit dem schweren Lehrlingshammer erschüttert er den Boden rund um sein Ziel.",
            "Flächenschaden an der Front",125,0,0,840,95,1.0,0.65,1,0,0,0,"Boden"),
        new Card("bogen","Flinke Bogenschützin","Boden Einheit",Rarity.EARTH,R.drawable.card_bogen,true,3,
            "Sie trainiert zwischen den hölzernen Zielscheiben und trifft auch bewegliche Ziele.",
            "Fernkampf und Luftabwehr",0,78,0,320,97,1.8,1.25,1,0,0,0,"Boden & Luft"),
        new Card("heiler","Lager-Heiler","Supporter",Rarity.SAPPHIRE,R.drawable.card_heiler,true,4,
            "Mit seiner Kristalllaterne stärkt er verwundete Kameraden im Ausbildungslager.",
            "Heilender Support",0,0,0,460,100,1.3,1.0,1,0,0,62,"Verbündete"),
        new Card("golem","Eisenplatten-Golem","Tank Einheit",Rarity.SAPPHIRE,R.drawable.card_golem,false,5,
            "Geschmiedete Eisenplatten schützen den schwerfälligen Wächter vor gegnerischen Treffern.",
            "Robuster Tank",0,0,112,1850,94,0.7,0.7,1,0,0,0,"Boden"),
        new Card("segel","Segel-Gleitschütze","Luft Einheit",Rarity.GOLD,R.drawable.card_segel,true,3,
            "Über den Lagerflaggen gleitet ein Schütze am Holzsegel und beschießt Bodenziele.",
            "Mobiler Luftdruck",0,98,0,450,94,1.85,0.9,1,0,0,0,"Boden"),
        new Card("drohnen","Schwarm-Drohnen","Luft Einheit",Rarity.GOLD,R.drawable.card_drohnen,false,3,
            "Drei kleine Werkstatt-Drohnen summen über das Trainingsfeld und greifen gemeinsam an.",
            "Schneller Luftschwarm",0,37,0,145,92,2.5,1.5,3,0,0,0,"Boden & Luft"),
        new Card("puppe","Übungspuppen-Turm","Gebäude",Rarity.EARTH,R.drawable.card_puppe,true,3,
            "Ein befestigter Übungsturm schützt die Laufwege mit seiner hölzernen Schussmechanik.",
            "Defensive Einzelziel-Abwehr",0,89,0,820,96,0,1.0,1,0,0,0,"Boden & Luft"),
        new Card("barrikade","Pfeilstand-Barrikade","Gebäude",Rarity.SAPPHIRE,R.drawable.card_barrikade,false,4,
            "Ein mit Saphiren verstärkter Schützenstand hält das Lager gegen anrückende Truppen.",
            "Stabile Fernkampfverteidigung",0,112,0,1250,98,0,1.15,1,0,0,0,"Boden & Luft"),
        new Card("waldhueter","Waldhüter","Boden Einheit",Rarity.GOLD,R.drawable.card_waldhueter,false,3,
            "Ein flinker Wächter mit blattförmiger Speerspitze schützt die verborgenen Pfade der Lichtung.",
            "Mobiler Einzelziel-Angreifer",0,0,118,510,96,2.1,1.05,1,0,0,0,"Boden"),
        new Card("mooswacht","Mooswacht","Tank Einheit",Rarity.SAPPHIRE,R.drawable.card_mooswacht,false,6,
            "Der uralte Steinwächter trägt einen leuchtenden Waldkern und ist von Moos und Wurzeln umgeben.",
            "Schwerer Tank mit Flächendruck",140,0,0,2350,92,.65,.6,1,0,0,0,"Boden"),
        new Card("dornenwirbel","Dornenwirbel","Zauber",Rarity.EARTH,R.drawable.card_dornenwirbel,false,2,
            "Verzauberte Ranken wirbeln um ein Zielgebiet und treffen alles am Boden.",
            "Günstige Flächenkontrolle",48,0,0,0,100,0,0,0,3,1.8,0,"Boden"),
        new Card("waldturm","Kronenwacht-Turm","Gebäude",Rarity.GOLD,R.drawable.card_waldturm,false,4,
            "Ein in den Wald gebauter Wachturm feuert Bolzen aus seinem geschützten Nest.",
            "Defensive Fernkampf-Abwehr",0,116,0,1120,96,0,1.2,1,0,0,0,"Boden & Luft")
    };
    static int[] initialDeck() {
        int[] deck=new int[10];java.util.Arrays.fill(deck,-1);
        int i=0;for(int n=0;n<ALL.length;n++)if(ALL[n].starter)deck[i++]=n;
        return deck;
    }
}
