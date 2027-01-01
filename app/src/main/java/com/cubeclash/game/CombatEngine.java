package com.cubeclash.game;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

/** Deterministic local battle simulation. Rendering, input and persistence are separate. */
final class CombatEngine {
    static final float W=12f,H=20f,LEFT=3.0f,RIGHT=9.0f,MID=10f;
    static final long ROUND_MS=300_000L,BOOST_MS=180_000L,STEP_MS=50L;
    static final int HAND_SIZE=5,MAX_UNITS=100;
    static final int PLAYER=0,ENEMY=1;
    static final float DRAIN_PER_SECOND=120f;
    enum Phase { ROUND, BOOST, DRAIN, FINISHED }
    enum Placement { OK, BAD_SLOT, NOT_ENOUGH, OUTSIDE, OCCUPIED, LIMIT, FINISHED }
    static class Actor {
        final int team;float x,y,hp;final float maxHp;float cooldown,damage,healing,flash;
        Actor(int team,float x,float y,float hp){this.team=team;this.x=x;this.y=y;this.hp=hp;maxHp=hp;}
        boolean alive(){return hp>0;}
        boolean air(){return false;}
    }
    static final class Tower extends Actor {
        final int index;final boolean core;
        Tower(int team,int index,float x,float y){super(team,x,y,index==2?3500:2200);this.index=index;core=index==2;}
    }
    static final class Unit extends Actor {
        final CardCatalog.Card card;final int id,level,lane;
        final boolean flying,building;float life=40f,heading;
        Unit(int team,int id,int level,float x,float y){
            super(team,x,y,CardCatalog.ALL[id].scaled(CardCatalog.ALL[id].hp,level));
            this.id=id;this.level=level;this.card=CardCatalog.ALL[id];flying=card.type.equals("Luft Einheit");building=card.type.equals("Gebäude");lane=x<W/2?0:1;heading=team==PLAYER?-1:1;
        }
        @Override boolean air(){return flying;}
    }
    static final class Spell {
        final int team,id,level;final float x,y,radius,interval;float next=0;int remaining;
        Spell(int team,int id,int level,float x,float y){
            CardCatalog.Card c=CardCatalog.ALL[id];this.team=team;this.id=id;this.level=level;this.x=x;this.y=y;
            radius=id==14?1.8f:1.75f;interval=(float)(c.duration/c.spellHits);remaining=c.spellHits;
        }
    }
    static final class Fx {
        static final int SHOT=0,SMASH=1,HEAL=2,SPELL=3,DEPLOY=4,FALL=5;
        final int kind,team;final float x,y,tx,ty,radius,duration;float age;
        Fx(int kind,int team,float x,float y,float tx,float ty,float radius,float duration){this.kind=kind;this.team=team;this.x=x;this.y=y;this.tx=tx;this.ty=ty;this.radius=radius;this.duration=duration;}
    }
    static final class Side {
        final int team;final int[] level,hand;final ArrayDeque<Integer> queue=new ArrayDeque<>();
        final BattleEssence essence;long energyClock;
        Side(int team,int[] deck,int[] levels){
            this.team=team;level=levels.clone();
            ArrayList<Integer> ids=new ArrayList<>();boolean[] seen=new boolean[CardCatalog.ALL.length];int cost=0;
            for(int id:deck)if(id>=0&&id<level.length&&level[id]>0&&!seen[id]){ids.add(id);seen[id]=true;cost+=CardCatalog.ALL[id].cost;}
            if(ids.size()<2)throw new IllegalArgumentException("Need at least two distinct cards");
            hand=new int[Math.min(HAND_SIZE,ids.size()-1)];for(int i=0;i<ids.size();i++){if(i<hand.length)hand[i]=ids.get(i);else queue.addLast(ids.get(i));}
            essence=new BattleEssence(5,0,cost/(double)ids.size());
        }
        void rotate(int slot){int used=hand[slot];queue.addLast(used);hand[slot]=queue.removeFirst();}
        int next(){return queue.isEmpty()?-1:queue.peekFirst();}
    }
    final Tower[][] towers=new Tower[2][3];
    final Side[] sides=new Side[2];
    final ArrayList<Unit> units=new ArrayList<>();
    final ArrayList<Spell> spells=new ArrayList<>();
    final ArrayList<Fx> effects=new ArrayList<>();
    final boolean forest;
    final Random random;
    final boolean aiEnabled;
    Phase phase=Phase.ROUND;
    long elapsed=0,phaseElapsed=0,remainder=0;
    int winner=-1; // 0 player, 1 enemy, 2 draw
    int resultPlayer,resultEnemy,deployedPlayer,deployedEnemy;
    String reason="";
    private float aiWait=1.2f;
    CombatEngine(int[] deck,int[] levels,boolean forest,long seed){this(deck,levels,forest,seed,true);}
    CombatEngine(int[] deck,int[] levels,boolean forest,long seed,boolean ai){
        this.forest=forest;random=new Random(seed);aiEnabled=ai;
        sides[PLAYER]=new Side(PLAYER,deck,levels);
        int[] botDeck=forest?new int[]{12,5,14,13,9,15,2,6,8,1}:new int[]{2,5,0,4,8,10,3,6};
        int total=0,count=0;for(int id:deck)if(id>=0&&id<levels.length&&levels[id]>0){total+=levels[id];count++;}
        int level=Math.max(1,Math.min(20,Math.round(total/(float)Math.max(1,count))));
        int[] botLevels=new int[CardCatalog.ALL.length];Arrays.fill(botLevels,level);
        sides[ENEMY]=new Side(ENEMY,botDeck,botLevels);
        for(int t=0;t<2;t++){
            float y=t==PLAYER?15.6f:4.4f,coreY=t==PLAYER?18.45f:1.55f;
            towers[t][0]=new Tower(t,0,LEFT,y);towers[t][1]=new Tower(t,1,RIGHT,y);towers[t][2]=new Tower(t,2,6,coreY);
        }
    }
    long remaining(){return phase==Phase.ROUND?Math.max(0,ROUND_MS-phaseElapsed):phase==Phase.BOOST?Math.max(0,BOOST_MS-phaseElapsed):0;}
    int score(int team){
        Tower[] opponent=towers[1-team];if(!opponent[2].alive())return 3;
        return (opponent[0].alive()?0:1)+(opponent[1].alive()?0:1);
    }
    boolean playable(){return phase==Phase.ROUND||phase==Phase.BOOST;}
    Placement placement(int team,int slot,float x,float y){
        if(!playable())return Placement.FINISHED;
        if(team<0||team>1||slot<0||slot>=sides[team].hand.length)return Placement.BAD_SLOT;
        if(!Float.isFinite(x)||!Float.isFinite(y)||x<.45f||x>W-.45f||y<.45f||y>H-.45f)return Placement.OUTSIDE;
        CardCatalog.Card card=CardCatalog.ALL[sides[team].hand[slot]];
        if(!card.spell()){
            if(team==PLAYER?y<10.75f:y>9.25f)return Placement.OUTSIDE;
            for(Tower[] group:towers)for(Tower tower:group)if(tower.alive()&&dist(x,y,tower.x,tower.y)<1.02f)return Placement.OCCUPIED;
            for(Unit u:units)if(u.alive()&&u.building&&dist(x,y,u.x,u.y)<.8f)return Placement.OCCUPIED;
            if(units.size()+card.count>MAX_UNITS)return Placement.LIMIT;
        }
        if(sides[team].essence.balance()<card.cost)return Placement.NOT_ENOUGH;
        return Placement.OK;
    }
    Placement deploy(int team,int slot,float x,float y){
        Placement allowed=placement(team,slot,x,y);if(allowed!=Placement.OK)return allowed;
        Side side=sides[team];int id=side.hand[slot];CardCatalog.Card c=CardCatalog.ALL[id];
        if(!side.essence.spend(c.cost,side.energyClock))return Placement.NOT_ENOUGH;
        if(c.spell()){
            spells.add(new Spell(team,id,side.level[id],x,y));addFx(new Fx(Fx.SPELL,team,x,y,x,y,1.75f,.6f));
        }else{
            for(int i=0;i<c.count;i++){
                float sx=clamp(x+(i-(c.count-1)/2f)*.40f,.45f,W-.45f);
                float sy=clamp(y+(c.count>1?(i%2)*.34f*(team==PLAYER?1:-1):0),.45f,H-.45f);
                units.add(new Unit(team,id,side.level[id],sx,sy));
            }
            addFx(new Fx(Fx.DEPLOY,team,x,y,x,y,.75f,.6f));
        }
        side.rotate(slot);if(team==PLAYER)deployedPlayer++;else deployedEnemy++;return Placement.OK;
    }
    void advance(long ms){
        if(ms<=0||phase==Phase.FINISHED)return;
        // External caller limits resume/frame jumps. Pure simulation supports accelerated tests.
        remainder+=ms;
        while(remainder>=STEP_MS&&phase!=Phase.FINISHED){remainder-=STEP_MS;step(STEP_MS);}
    }
    private void step(long ms){
        float dt=ms/1000f;elapsed+=ms;phaseElapsed+=ms;
        effects.removeIf(f->{f.age+=dt;return f.age>=f.duration;});
        if(phase==Phase.DRAIN){drain(dt);return;}
        for(Side side:sides){side.energyClock+=ms*(phase==Phase.BOOST?2:1);side.essence.update(side.energyClock);}
        if(aiEnabled){aiWait-=dt;if(aiWait<=0){botTurn();aiWait=.95f+random.nextFloat()*1.25f;}}
        for(Tower[] group:towers)for(Tower t:group)if(t.alive())towerTick(t,dt);
        for(Unit u:units)if(u.alive())unitTick(u,dt);
        for(Spell s:spells){
            s.next-=dt;
            if(s.remaining>0&&s.next<=0){
                CardCatalog.Card c=CardCatalog.ALL[s.id];
                areaDamage(s.team,c,s.level,s.x,s.y,s.radius,1f);
                addFx(new Fx(Fx.SPELL,s.team,s.x,s.y,s.x,s.y,s.radius,.32f));s.remaining--;s.next+=s.interval;
            }
        }
        spells.removeIf(s->s.remaining<=0);
        for(Tower[] group:towers)for(Tower t:group)resolve(t,dt);
        for(Unit u:units)resolve(u,dt);
        units.removeIf(u->!u.alive());
        boolean pc=!towers[PLAYER][2].alive(),ec=!towers[ENEMY][2].alive();
        if(pc||ec){finish(pc&&ec?2:ec?PLAYER:ENEMY,"Hauptfestung zerstört");return;}
        long limit=phase==Phase.ROUND?ROUND_MS:BOOST_MS;
        if(phaseElapsed>=limit){
            int a=score(PLAYER),b=score(ENEMY);
            if(a!=b){finish(a>b?PLAYER:ENEMY,phase==Phase.ROUND?"Spielzeit abgelaufen":"Kampf-Boost beendet");return;}
            phase=phase==Phase.ROUND?Phase.BOOST:Phase.DRAIN;phaseElapsed=0;
            if(phase==Phase.DRAIN){units.clear();spells.clear();effects.clear();}
        }
    }
    private void drain(float dt){
        float a=Float.MAX_VALUE,b=Float.MAX_VALUE;
        for(Tower t:towers[PLAYER])if(t.alive())a=Math.min(a,t.hp);
        for(Tower t:towers[ENEMY])if(t.alive())b=Math.min(b,t.hp);
        float minimum=Math.min(a,b),loss=Math.min(DRAIN_PER_SECOND*dt,minimum);
        for(Tower[] group:towers)for(Tower t:group)if(t.alive())t.hp=Math.max(0,t.hp-loss);
        if(minimum<=DRAIN_PER_SECOND*dt){
            int win=Math.abs(a-b)<.0001f?2:a<b?ENEMY:PLAYER;
            for(Tower[] group:towers)for(Tower t:group)if(!t.alive())addFx(new Fx(Fx.FALL,t.team,t.x,t.y,t.x,t.y,1.1f,1f));
            finish(win,"Turm-Entscheidung");
        }
    }
    void surrender(){
        if(phase==Phase.FINISHED)return;
        winner=ENEMY;resultPlayer=0;resultEnemy=3;reason="Aufgegeben";phase=Phase.FINISHED;
    }
    private void finish(int win,String why){
        if(phase==Phase.FINISHED)return;
        winner=win;resultPlayer=score(PLAYER);resultEnemy=score(ENEMY);reason=why;
        if(win==2){int same=Math.min(resultPlayer,resultEnemy);resultPlayer=same;resultEnemy=same;}
        // Core and drain normally provide decisive tower scores; simultaneous elimination is a draw.
        phase=Phase.FINISHED;
    }
    private void resolve(Actor a,float dt){
        boolean was=a.alive();a.flash=Math.max(0,a.flash-dt);
        if(!was){a.damage=0;a.healing=0;return;}
        if(a.damage>0)a.flash=.18f;
        a.hp=Math.max(0,Math.min(a.maxHp,a.hp+a.healing-a.damage));
        a.damage=0;a.healing=0;
        if(!a.alive()&&a instanceof Tower)addFx(new Fx(Fx.FALL,a.team,a.x,a.y,a.x,a.y,1.1f,1f));
    }
    private void towerTick(Tower t,float dt){
        t.cooldown=Math.max(0,t.cooldown-dt);
        if(t.cooldown>0)return;
        Unit nearest=null;float best=t.core?4.25f:3.85f;
        for(Unit u:units)if(u.team!=t.team&&u.alive()){
            float d=dist(t.x,t.y,u.x,u.y);if(d<=best){nearest=u;best=d;}
        }
        if(nearest!=null){nearest.damage+=t.core?89:65;t.cooldown=t.core?.95f:1.05f;addFx(new Fx(Fx.SHOT,t.team,t.x,t.y,nearest.x,nearest.y,.2f,.25f));}
    }
    private void unitTick(Unit u,float dt){
        u.cooldown=Math.max(0,u.cooldown-dt);
        CardCatalog.Card c=u.card;
        if(u.building){u.life-=dt;if(u.life<=0){u.damage+=u.hp;return;}}
        if(c.heal>0){healTick(u,dt);return;}
        float range=c.ranged>0?(u.building?3.5f:2.65f):c.area>0?1.1f:.86f;
        Actor target=targetFor(u,Math.max(4.0f,range+.65f));
        if(target==null)return;
        float effective=range+(target instanceof Tower?.47f:0);
        float d=dist(u.x,u.y,target.x,target.y);
        if(d<=effective){
            if(u.cooldown<=0){
                u.cooldown=(float)(1.0/Math.max(.05,c.attackRate));
                int damage=c.scaled(Math.max(c.area,Math.max(c.ranged,c.melee)),u.level);
                if(random.nextInt(100)<c.hitRate){
                    if(c.area>0)areaDamage(u.team,c,u.level,target.x,target.y,1.05f,1f);
                    else target.damage+=damage;
                    addFx(new Fx(c.area>0?Fx.SMASH:c.ranged>0?Fx.SHOT:Fx.SMASH,u.team,u.x,u.y,target.x,target.y,c.area>0?1.05f:.36f,.25f));
                }
            }
        }else if(!u.building)move(u,target.x,target.y,dt);
    }
    private Actor targetFor(Unit u,float aggro){
        Actor nearest=null;float best=aggro;
        for(Unit v:units)if(v.team!=u.team&&v.alive()&&canHit(u.card,v)){
            float d=dist(u.x,u.y,v.x,v.y);if(d<best){nearest=v;best=d;}
        }
        for(Tower t:towers[1-u.team])if(t.alive()){
            if(t.core&&towers[1-u.team][0].alive()&&towers[1-u.team][1].alive())continue;
            float d=dist(u.x,u.y,t.x,t.y);if(d<best){nearest=t;best=d;}
        }
        if(nearest!=null)return nearest;
        Tower lane=towers[1-u.team][u.lane];
        if(lane.alive())return lane;
        if(towers[1-u.team][2].alive())return towers[1-u.team][2];
        return towers[1-u.team][1-u.lane].alive()?towers[1-u.team][1-u.lane]:null;
    }
    private void healTick(Unit u,float dt){
        Unit injured=null,follow=null;float best=5f,followD=5f;
        for(Unit v:units)if(v!=u&&v.team==u.team&&v.alive()&&v.card.heal==0){
            float d=dist(u.x,u.y,v.x,v.y);
            if(d<best&&v.hp<v.maxHp-1){injured=v;best=d;}
            if(d<followD&&!v.building){follow=v;followD=d;}
        }
        if(injured!=null){
            if(best<=2.4f){if(u.cooldown<=0){injured.healing+=u.card.scaled(u.card.heal,u.level);u.cooldown=1f;addFx(new Fx(Fx.HEAL,u.team,u.x,u.y,injured.x,injured.y,.5f,.45f));}}
            else move(u,injured.x,injured.y,dt);
        }else if(follow!=null){if(followD>1.3f)move(u,follow.x,follow.y,dt);}
        else if(u.team==PLAYER?u.y>11.2f:u.y<8.8f)move(u,u.lane==0?LEFT:RIGHT,u.team==PLAYER?11.2f:8.8f,dt);
        else {
            // Support without a nearby ally holds the front instead of dealing invented damage.
        }
    }
    private boolean canHit(CardCatalog.Card c,Actor target){return !target.air()||c.target.contains("Luft");}
    private void areaDamage(int team,CardCatalog.Card c,int lv,float x,float y,float radius,float multiplier){
        float damage=c.scaled(c.area,lv)*multiplier;
        for(Unit u:units)if(u.team!=team&&u.alive()&&canHit(c,u)&&dist(x,y,u.x,u.y)<=radius+.15f)u.damage+=damage;
        for(Tower t:towers[1-team])if(t.alive()&&dist(x,y,t.x,t.y)<=radius+.35f){
            // Spells may target towers, but structure damage is reduced to discourage spell-only play.
            t.damage+=damage*(c.spell()?.45f:1f);
        }
    }
    private void move(Unit u,float x,float y,float dt){
        float tx=x,ty=y,lane=u.lane==0?LEFT:RIGHT;
        // Ground units crossing the central stream route through their assigned bridge.
        if(!u.flying){
            if(u.y>10.55f&&y<9.5f){tx=lane;ty=9.30f;if(Math.abs(u.x-lane)>.36f)ty=10.72f;}
            else if(u.y<9.45f&&y>10.5f){tx=lane;ty=10.70f;if(Math.abs(u.x-lane)>.36f)ty=9.28f;}
            else if(u.y>=9.45f&&u.y<=10.55f){tx=lane;ty=u.team==PLAYER?9.24f:10.76f;if(y>=9.45f&&y<=10.55f)ty=y;}
        }
        float dx=tx-u.x,dy=ty-u.y,d=(float)Math.hypot(dx,dy);
        if(d>.03f){float step=Math.min(d,(float)u.card.speed*dt);u.x+=dx/d*step;u.y+=dy/d*step;u.heading=dy<0?-1:1;}
        if(Math.abs(u.y-MID)>1.0f)for(Unit v:units)if(v!=u&&v.team==u.team&&v.alive()&&v.air()==u.air()){
            float dx2=u.x-v.x,dy2=u.y-v.y;float separation=(float)Math.hypot(dx2,dy2);
            if(separation<.36f&&separation>.005f){u.x+=dx2/separation*.12f*dt;u.y+=dy2/separation*.12f*dt;}
        }
        u.x=clamp(u.x,.35f,W-.35f);u.y=clamp(u.y,.35f,H-.35f);
    }
    private void botTurn(){
        Side bot=sides[ENEMY];int[] order=new int[bot.hand.length];for(int i=0;i<order.length;i++)order[i]=i;
        for(int i=order.length-1;i>0;i--){int j=random.nextInt(i+1),tmp=order[i];order[i]=order[j];order[j]=tmp;}
        Unit threat=null;float threatY=Float.MAX_VALUE;
        for(Unit u:units)if(u.team==PLAYER&&u.alive()&&u.y<10.9f&&u.y<threatY){threat=u;threatY=u.y;}
        int lane=threat!=null?(threat.x<6?0:1):random.nextFloat()<.72f?(towers[PLAYER][0].hp<=towers[PLAYER][1].hp?0:1):random.nextInt(2);
        float lx=lane==0?LEFT:RIGHT;
        for(int slot:order){
            CardCatalog.Card c=CardCatalog.ALL[bot.hand[slot]];
            if(c.cost>bot.essence.balance())continue;
            if(c.spell()){
                Unit target=threat;
                if(target==null)for(Unit u:units)if(u.team==PLAYER&&u.alive()&&canHit(c,u)){target=u;break;}
                if(target!=null&&canHit(c,target)&&deploy(ENEMY,slot,target.x,target.y)==Placement.OK)return;
                // Occasionally hit the weaker guard tower rather than wasting all spells.
                if(random.nextFloat()<.23f){Tower t=towers[PLAYER][lane];if(!t.alive())t=towers[PLAYER][2];if(deploy(ENEMY,slot,t.x,t.y)==Placement.OK)return;}
                continue;
            }
            if(c.heal>0){boolean ally=false;for(Unit u:units)if(u.team==ENEMY&&!u.building&&u.card.heal==0){ally=true;break;}if(!ally)continue;}
            if(c.type.equals("Gebäude")&&threat==null&&random.nextFloat()<.75f)continue;
            for(int tries=0;tries<4;tries++){
                float x=clamp(lx+(random.nextFloat()-.5f)*1.6f,.6f,W-.6f),y=threat!=null?6.6f:7.7f+random.nextFloat()*.8f;
                if(deploy(ENEMY,slot,x,y)==Placement.OK)return;
            }
        }
    }
    private void addFx(Fx f){if(effects.size()<180)effects.add(f);}
    static float dist(float x,float y,float xx,float yy){return (float)Math.hypot(x-xx,y-yy);}
    static float clamp(float x,float low,float high){return Math.max(low,Math.min(high,x));}
}
