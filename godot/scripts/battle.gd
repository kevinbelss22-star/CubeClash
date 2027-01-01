extends RefCounted
class_name CubeBattle
const C=preload("res://scripts/catalog.gd")
const CAP=12.0
const WIDTH=12.0
const HEIGHT=20.0
const STEP=0.05
const DRAIN=120.0
var units=[]
var towers=[]
var spells=[]
var effects=[]
var teams=[]
var rng=RandomNumberGenerator.new()
var phase="round"
var elapsed=0.0
var phase_time=0.0
var remainder=0.0
var winner=-1
var score_a=0
var score_b=0
var reason=""
var deploys=0
var enemy_deploys=0
var ai_timer=1.5
var serial=0
var stage_id=0
var event_id="ranked"
var round_time=300.0
var boost_time=180.0
var speed_multiplier=1.0
var ai_enabled=true
var test_id=""
func _init(ids:Array, cards:Dictionary, stage_index:int, mode="ranked",fast=false,seed_value=0,ai=true):
 stage_id=stage_index;event_id=mode;ai_enabled=ai
 if seed_value==0:rng.randomize()
 else:rng.seed=seed_value
 test_id=str(Time.get_ticks_usec())+"-"+str(rng.randi())
 for e in C.EVENTS:
  if mode==e.id:round_time=e.round;boost_time=e.boost;speed_multiplier=e.speed
 if fast:round_time=30.0;boost_time=15.0
 var bot_deck=["rekrut","bogen","holzpfahl","hammer","segel","puppe","speer","heiler"] if stage_id==0 else ["waldhueter","bogen","dornenwirbel","mooswacht","drohnen","waldturm","rekrut","heiler","segel","funken"]
 if stage_id>=2:bot_deck[0]="runenmeister"
 if stage_id>=3:bot_deck[3]="bergwaechter"
 if stage_id>=4:bot_deck[6]="daemmerjaeger"
 var level=0
 for id in ids:level+=int(cards.get(id,{}).get("level",1))
 level=clampi(roundi(level/float(maxi(1,ids.size()))),1,20)
 var bot_cards={}
 for id in bot_deck:bot_cards[id]={"level":level,"essence":1,"mutation":false}
 teams=[make_team(ids,cards),make_team(bot_deck,bot_cards)]
 for team in range(2):
  var y=15.5 if team==0 else 4.5
  towers.append(make_actor(team,"tower",Vector2(3,y),2200,0,false,0))
  towers.append(make_actor(team,"tower",Vector2(9,y),2200,1,false,0))
  towers.append(make_actor(team,"tower",Vector2(6,18.3 if team==0 else 1.7),3500,2,false,0))
func make_team(ids:Array, cards:Dictionary)->Dictionary:
 var deck=ids.duplicate()
 var hand=[]
 var queue=[]
 var n=mini(5,maxi(1,deck.size()-1))
 var total=0
 for i in range(deck.size()):
  var id=deck[i];total+=C.CARDS[C.card_index(id)].cost
  if i<n:hand.append(id)
  else:queue.append(id)
 return {"hand":hand,"queue":queue,"cards":cards.duplicate(true),"energy":5.0,"interval":total/float(maxi(1,deck.size()))}
func make_actor(team:int,id:String,pos:Vector2,hp:float,tower_index:int,mutated:bool,level:int)->Dictionary:
 serial+=1
 return {"key":serial,"team":team,"id":id,"pos":pos,"hp":hp,"max_hp":hp,"tower":tower_index,"level":level,"mutation":mutated,"cooldown":0.0,"flash":0.0,"damage":0.0,"healing":0.0,"life":40.0,"lane":0 if pos.x<6 else 1,"heading":Vector2(0,-1 if team==0 else 1)}
func get_card(a:Dictionary)->Dictionary:return C.CARDS[C.card_index(a.id)]
func score(team:int)->int:
 var base=(1-team)*3
 if towers[base+2].hp<=0:return 3
 return (1 if towers[base].hp<=0 else 0)+(1 if towers[base+1].hp<=0 else 0)
func remaining()->float:
 if phase=="round":return maxf(0,round_time-phase_time)
 if phase=="boost":return maxf(0,boost_time-phase_time)
 return 0
func playable()->bool:return phase in ["round","boost"]
func energy(team:int)->int:return mini(12,int(floor(teams[team].energy+0.00001)))
func valid(team:int,slot:int,p:Vector2)->String:
 if not playable():return "Match beendet"
 if slot<0 or slot>=teams[team].hand.size():return "Karte wählen"
 if p.x<0.45 or p.x>11.55 or p.y<0.45 or p.y>19.55:return "Außerhalb des Feldes"
 var c=C.CARDS[C.card_index(teams[team].hand[slot])]
 if energy(team)<c.cost:return "Nicht genug Kampfessenz"
 if c.kind!="spell":
  if (team==0 and p.y<10.75) or (team==1 and p.y>9.25):return "Nur eigene Spielfeldhälfte"
  for a in towers:
   if a.hp>0 and a.pos.distance_to(p)<1.02:return "Position besetzt"
  for a in units:
   if a.hp>0 and get_card(a).kind=="building" and a.pos.distance_to(p)<0.8:return "Position besetzt"
  if units.size()+int(c.count)>90:return "Einheitenlimit"
 return ""
func deploy(team:int,slot:int,p:Vector2)->String:
 var why=valid(team,slot,p)
 if why!="":return why
 var t=teams[team];var id=t.hand[slot];var c=C.CARDS[C.card_index(id)];var info=t.cards[id]
 t.energy-=float(c.cost)
 if c.kind=="spell":
  spells.append({"team":team,"card":c,"pos":p,"level":int(info.level),"next":0.0,"hits":int(c.hits),"interval":float(c.time)/float(c.hits)})
  fx("spell",team,p,p,float(c.area),0.55)
 else:
  for i in range(int(c.count)):
   var pos=p+Vector2((i-(int(c.count)-1)/2.0)*0.43,0.2*(i%2))
   var a=make_actor(team,id,pos,C.attr(c,"hp",int(info.level),info.get("mutation",false)),-1,info.get("mutation",false),int(info.level))
   units.append(a)
  fx("deploy",team,p,p,0.7,0.6)
 t.queue.append(id);t.hand[slot]=t.queue.pop_front()
 if team==0:deploys+=1
 else:enemy_deploys+=1
 return ""
func advance(seconds:float):
 if phase=="finished" or seconds<=0:return
 remainder+=seconds
 while remainder>=STEP-0.000001 and phase!="finished":
  remainder-=STEP;step()
func fx(kind:String,team:int,p:Vector2,target:Vector2,radius:float,duration:float):
 if effects.size()<100:
  serial+=1;effects.append({"key":serial,"kind":kind,"team":team,"pos":p,"target":target,"radius":radius,"life":duration,"age":0.0})
func step():
 elapsed+=STEP;phase_time+=STEP
 for e in effects:e.age+=STEP
 effects=effects.filter(func(e):return e.age<e.life)
 if phase=="drain":
  drain();return
 var multiplier=speed_multiplier*(2.0 if phase=="boost" else 1.0)
 for t in teams:t.energy=minf(CAP,t.energy+STEP*multiplier/maxf(0.1,t.interval))
 if ai_enabled:
  ai_timer-=STEP
  if ai_timer<=0:bot_turn();ai_timer=rng.randf_range(1.0,2.1)
 for a in towers:
  if a.hp>0:tower_tick(a)
 for a in units:
  if a.hp>0:unit_tick(a)
 for s in spells:
  s.next-=STEP
  if s.hits>0 and s.next<=0:
   area_damage(s.team,s.card,s.level,false,s.pos,s.card.area,true)
   fx("spell",s.team,s.pos,s.pos,s.card.area,0.32);s.hits-=1;s.next+=s.interval
 spells=spells.filter(func(s):return s.hits>0)
 for a in towers+units:
  a.flash=maxf(0,a.flash-STEP)
  if a.hp<=0:continue
  if a.damage>0:a.flash=0.16
  a.hp=clampf(a.hp+a.healing-a.damage,0,a.max_hp);a.damage=0.0;a.healing=0.0
  if a.hp<=0 and a.tower>=0:fx("fall",a.team,a.pos,a.pos,1.3,1.0)
 units=units.filter(func(a):return a.hp>0)
 if towers[2].hp<=0 or towers[5].hp<=0:
  finish(2 if towers[2].hp<=0 and towers[5].hp<=0 else 1 if towers[2].hp<=0 else 0,"Hauptfestung zerstört");return
 if phase_time+0.00001 >= (round_time if phase=="round" else boost_time):
  var a=score(0);var b=score(1)
  if a!=b:finish(0 if a>b else 1,"Spielzeit abgelaufen" if phase=="round" else "Kampf-Boost beendet");return
  phase="boost" if phase=="round" else "drain";phase_time=0.0
  if phase=="drain":units.clear();spells.clear();effects.clear()
func drain():
 var a=INF;var b=INF
 for t in towers:
  if t.hp>0:
   if t.team==0:a=minf(a,t.hp)
   else:b=minf(b,t.hp)
 var min_hp=minf(a,b);var loss=minf(DRAIN*STEP,min_hp)
 for t in towers:
  if t.hp>0:t.hp=maxf(0,t.hp-loss)
 if min_hp<=DRAIN*STEP:
  finish(2 if absf(a-b)<0.001 else 1 if a<b else 0,"Turm-Entscheidung")
func finish(win:int,why:String):
 if phase=="finished":return
 winner=win;reason=why;score_a=score(0);score_b=score(1)
 if win==2:score_a=mini(score_a,score_b);score_b=score_a
 phase="finished"
func surrender():
 if phase=="finished":return
 winner=1;reason="Aufgegeben";score_a=0;score_b=3;phase="finished"
func air(a:Dictionary)->bool:return a.tower<0 and get_card(a).kind=="flight"
func can_hit(c:Dictionary,a:Dictionary)->bool:return not air(a) or c.air
func tower_tick(a:Dictionary):
 a.cooldown=maxf(0,a.cooldown-STEP)
 if a.cooldown>0:return
 var target={};var best=4.2 if a.tower==2 else 3.85
 for u in units:
  var d=a.pos.distance_to(u.pos)
  if u.team!=a.team and u.hp>0 and d<best:target=u;best=d
 if not target.is_empty():
  target.damage+=89 if a.tower==2 else 65
  a.cooldown=0.95 if a.tower==2 else 1.05
  fx("shot",a.team,a.pos,target.pos,0.15,0.27)
func unit_tick(a:Dictionary):
 var c=get_card(a);a.cooldown=maxf(0,a.cooldown-STEP)
 if c.kind=="building":
  a.life-=STEP
  if a.life<=0:a.damage+=a.hp;return
 if c.kind=="heal":
  var target={};var follow={};var best=5.0;var fd=5.0
  for u in units:
   if u.key==a.key or u.team!=a.team or get_card(u).kind=="heal":continue
   var d=a.pos.distance_to(u.pos)
   if d<best and u.hp<u.max_hp-1:target=u;best=d
   if d<fd and get_card(u).kind!="building":follow=u;fd=d
  if not target.is_empty():
   if best<=2.4:
    if a.cooldown<=0:target.healing+=C.attr(c,"heal",a.level,a.mutation);a.cooldown=1.0;fx("heal",a.team,a.pos,target.pos,0.5,0.4)
   else:move_actor(a,target.pos,c)
  elif not follow.is_empty() and fd>1.3:move_actor(a,follow.pos,c)
  elif a.team==0 and a.pos.y>11.3 or a.team==1 and a.pos.y<8.7:move_actor(a,Vector2(3 if a.lane==0 else 9,11.3 if a.team==0 else 8.7),c)
  return
 var target={};var best=maxf(4.0,c.range+0.65)
 for u in units:
  if u.team==a.team or u.hp<=0 or not can_hit(c,u):continue
  var d=a.pos.distance_to(u.pos)
  if d<best:target=u;best=d
 var base=(1-a.team)*3
 for i in range(3):
  var t=towers[base+i]
  if t.hp<=0 or (i==2 and towers[base].hp>0 and towers[base+1].hp>0):continue
  var d=a.pos.distance_to(t.pos)
  if d<best:target=t;best=d
 if target.is_empty():
  target=towers[base+a.lane]
  if target.hp<=0:target=towers[base+2]
 if target.hp<=0:return
 var distance=a.pos.distance_to(target.pos)
 var attack_range=float(c.range)+(0.48 if target.tower>=0 else 0.0)
 if distance<=attack_range:
  a.heading=a.pos.direction_to(target.pos)
  if a.cooldown<=0:
   a.cooldown=1.0/maxf(0.05,c.rate)
   if rng.randf()<0.96:
    if c.get("area",0)>0:area_damage(a.team,c,a.level,a.mutation,target.pos,c.area,false)
    else:target.damage+=C.attr(c,"damage",a.level,a.mutation)
    fx("shot" if c.kind in ["ranged","flight","building"] else "hit",a.team,a.pos,target.pos,0.7 if c.get("area",0)>0 else 0.28,0.3)
 elif c.kind!="building":move_actor(a,target.pos,c)
func move_actor(a:Dictionary,target:Vector2,c:Dictionary):
 var p=a.pos;var lane=3.0 if a.lane==0 else 9.0
 if c.kind!="flight":
  if p.y>10.55 and target.y<9.5:
   target=Vector2(lane,9.3 if absf(p.x-lane)<0.36 else 10.72)
  elif p.y<9.45 and target.y>10.5:
   target=Vector2(lane,10.7 if absf(p.x-lane)<0.36 else 9.28)
  elif p.y>=9.45 and p.y<=10.55:
   target=Vector2(lane,9.24 if a.team==0 else 10.76)
 if p.distance_to(target)>0.025:
  a.heading=p.direction_to(target);p=p.move_toward(target,float(c.speed)*STEP)
 if absf(p.y-10)>1:
  for u in units:
   if u.key==a.key or u.team!=a.team or air(u)!=air(a):continue
   var d=p.distance_to(u.pos)
   if d>0.005 and d<0.38:p+=u.pos.direction_to(p)*0.16*STEP
 a.pos=Vector2(clampf(p.x,0.35,11.65),clampf(p.y,0.35,19.65))
func area_damage(team:int,c:Dictionary,level:int,mutated:bool,p:Vector2,radius:float,spell:bool):
 var damage=C.attr(c,"damage",level,mutated)
 for a in towers+units:
  if a.hp>0 and a.team!=team and can_hit(c,a) and a.pos.distance_to(p)<radius+(0.35 if a.tower>=0 else 0.15):
   a.damage+=damage*(0.45 if spell and a.tower>=0 else 1.0)
func bot_turn():
 var t=teams[1]
 var order=[]
 for i in range(t.hand.size()):order.append(i)
 # random deterministic selection
 for i in range(order.size()-1,0,-1):
  var j=rng.randi_range(0,i);var tmp=order[i];order[i]=order[j];order[j]=tmp
 var threat={};var y=INF
 for u in units:
  if u.team==0 and u.hp>0 and u.pos.y<10.9 and u.pos.y<y:threat=u;y=u.pos.y
 var lane=0 if towers[0].hp<=towers[1].hp else 1
 if not threat.is_empty():lane=0 if threat.pos.x<6 else 1
 elif rng.randf()<0.3:lane=rng.randi_range(0,1)
 for slot in order:
  var c=C.CARDS[C.card_index(t.hand[slot])]
  if c.cost>energy(1):continue
  if c.kind=="spell":
   var target=threat
   if target.is_empty():
    for u in units:
     if u.team==0 and can_hit(c,u):target=u;break
   if not target.is_empty() and can_hit(c,target) and deploy(1,slot,target.pos)=="":return
   if rng.randf()<0.22:
    var tower=towers[lane] if towers[lane].hp>0 else towers[2]
    if deploy(1,slot,tower.pos)=="":return
   continue
  if c.kind=="heal" and not units.any(func(a):return a.team==1 and get_card(a).kind not in ["heal","building"]):continue
  if c.kind=="building" and threat.is_empty() and rng.randf()<0.7:continue
  for attempt in range(4):
   var p=Vector2((3.0 if lane==0 else 9.0)+rng.randf_range(-0.75,0.75),6.8 if not threat.is_empty() else rng.randf_range(7.7,8.5))
   if deploy(1,slot,p)=="":return
