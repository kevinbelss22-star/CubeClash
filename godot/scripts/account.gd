extends RefCounted
class_name CubeAccount
const C = preload("res://scripts/catalog.gd")
const CAP=999999999
const PASS_LEVELS=20
var dev=false
var data={}
var path=""
var rng=RandomNumberGenerator.new()
var error=""
var test_mode=false
var test_now=-1.0
func _init(development=false,temporary=false):
 dev=development
 test_mode=temporary
 path="user://cube_clash_development.json" if dev else "user://cube_clash_profile.json"
 rng.randomize()
 if not temporary and FileAccess.file_exists(path):
  var raw=JSON.parse_string(FileAccess.get_file_as_string(path))
  if raw is Dictionary: data=raw
 if data.is_empty():
  data=defaults()
  save()
 migrate()
 refresh_periods()
func now()->float:
 return test_now if test_now>=0 else Time.get_unix_time_from_system()
func day()->int:return int(now()/86400.0)
func month()->String:
 var date=Time.get_datetime_dict_from_unix_time(int(now()))
 return "%04d-%02d"%[date.year,date.month]
func defaults()->Dictionary:
 var cards={}
 var first=[]
 for c in C.CARDS:
  if dev or c.starter:cards[c.id]={"level":1,"essence":1,"mutation":false}
  if c.starter:first.append(c.id)
 while first.size()<10:first.append("")
 return {"version":1,"name":"Entwickler" if dev else "Spieler","gold":1000000 if dev else 10000,"rubies":10000 if dev else 250,"level":1,"xp":0,"points":0,"peak":0,"wins":0,"losses":0,"draws":0,"matches":0,"cards":cards,"decks":[first,["","","","","","","","","",""],["","","","","","","","","",""],["","","","","","","","","",""],["","","","","","","","","",""]],"active":0,"inventory":{},"earth_next":0.0,"pending":[],"pending_chest":-1,"stage_paid":0,"road_paid":0,"pass_season":month(),"pass_xp":0,"pass_premium":false,"pass_claims":[],"daily_day":day(),"daily_wins":0,"daily_matches":0,"daily_claims":[],"shop_bought":[],"events":{},"clan":"","clan_tokens":0,"clan_donation_day":-1,"clan_request_day":-1,"banner":"","icon":"","last_match":"","fast":false}
func migrate():
 var fresh=defaults()
 for key in fresh:
  if not data.has(key):data[key]=fresh[key]
 if dev:
  for c in C.CARDS:
   if not data.cards.has(c.id):data.cards[c.id]={"level":1,"essence":1,"mutation":false}
func save()->bool:
 if test_mode:return true
 var f=FileAccess.open(path+".tmp",FileAccess.WRITE)
 if f==null:
  error="Spielstand konnte nicht gespeichert werden.";return false
 f.store_string(JSON.stringify(data));f.flush();f.close()
 # Atomic replacement in the same user directory.
 var result=DirAccess.rename_absolute(ProjectSettings.globalize_path(path+".tmp"),ProjectSettings.globalize_path(path))
 if result!=OK:
  error="Spielstand konnte nicht gesichert werden.";return false
 return true
func refresh_periods():
 var changed=false
 if int(data.daily_day)!=day():
  data.daily_day=day();data.daily_wins=0;data.daily_matches=0;data.daily_claims=[];data.shop_bought=[];changed=true
 if data.pass_season!=month():
  data.pass_season=month();data.pass_xp=0;data.pass_premium=false;data.pass_claims=[];changed=true
 if changed:save()
func stage()->int:return C.stage(int(data.peak))
func available(c:Dictionary)->bool:return dev or int(c.stage)<=stage()
func deck()->Array:return data.decks[int(data.active)]
func deck_ids()->Array:
 var arr=[]
 for id in deck():
  if id!="" and data.cards.has(id) and id not in arr:arr.append(id)
 return arr
func average()->float:
 var ids=deck_ids()
 if ids.is_empty():return 0.0
 var total=0
 for id in ids:total+=C.CARDS[C.card_index(id)].cost
 return total/float(ids.size())
func owned(id:String)->bool:return data.cards.has(id)
func leveled(id:String)->int:return int(data.cards.get(id,{}).get("level",0))
func amount(id:String)->int:return int(data.cards.get(id,{}).get("essence",0))
func set_deck(index:int)->bool:
 if index<0 or index>=5:return false
 data.active=index;return save()
func add_card(id:String,slot:int)->bool:
 if not owned(id) or slot<0 or slot>=10 or deck()[slot]!="" or id in deck():return false
 deck()[slot]=id;return save()
func remove_card(id:String)->bool:
 var idx=deck().find(id)
 if idx<0:return false
 deck()[idx]="";return save()
func currency(kind:String)->int:return int(data.get(kind,0))
func add_currency(kind:String,amount_value:int):
 data[kind]=clampi(currency(kind)+amount_value,0,CAP)
func spend(kind:String,amount_value:int)->bool:
 if amount_value<0 or currency(kind)<amount_value:return false
 data[kind]=currency(kind)-amount_value
 return true
func grant(item:Dictionary):
 var n=int(item.amount)
 match item.kind:
  "gold","rubies","clan_tokens":add_currency(item.kind,n)
  "card":
   if C.card_index(item.id)<0:return
   if not owned(item.id):data.cards[item.id]={"level":1,"essence":0,"mutation":false}
   data.cards[item.id].essence=clampi(amount(item.id)+n,0,CAP)
  _:
   var key=item.kind+":"+item.id
   data.inventory[key]=clampi(int(data.inventory.get(key,0))+n,0,CAP)
func grant_all(items:Array):
 for item in items:grant(item)
func upgrade(id:String)->bool:
 if not owned(id):return false
 var card=C.CARDS[C.card_index(id)];var lv=leveled(id)
 if lv>=20 or amount(id)<C.required(card,lv) or currency("gold")<C.upgrade_gold(card,lv):return false
 spend("gold",C.upgrade_gold(card,lv));data.cards[id].essence=amount(id)-C.required(card,lv);data.cards[id].level=lv+1
 data.xp=int(data.xp)+20
 while int(data.xp)>=int(data.level)*100:data.xp=int(data.xp)-int(data.level)*100;data.level=int(data.level)+1
 return save()
func mutate(id:String)->bool:
 if not owned(id) or C.CARDS[C.card_index(id)].kind=="spell":return false
 if data.cards[id].mutation:return true
 var total=0
 for i in range(4):total+=int(data.inventory.get("mutation:"+str(i),0))
 if total<3:return false
 var left=3
 for i in range(4):
  var key="mutation:"+str(i);var n=mini(left,int(data.inventory.get(key,0)))
  data.inventory[key]=int(data.inventory.get(key,0))-n;left-=n
  if left==0:break
 data.cards[id].mutation=true;return save()
func unlock_champion(id:String)->bool:
 var i=C.card_index(id)
 if i<16 or owned(id) or not available(C.CARDS[i]) or int(data.inventory.get("champion_token:token",0))<3:return false
 data.inventory["champion_token:token"]=int(data.inventory["champion_token:token"])-3
 grant({"kind":"card","id":id,"amount":1});return save()
func chest_status(index:int)->String:
 if index<0 or index>=C.CHESTS.size():return "Unbekannt"
 if not data.pending.is_empty():return "Beute zuerst abholen"
 if index==0 and now()<float(data.earth_next):return "Nächste in "+timer()
 if index==7 and stage()<5 and not dev:return "Ab Smaragd-Liga"
 if index==8 and data.clan=="" and not dev:return "Nur für Gildenmitglieder"
 if index==6 and stage()<2 and not dev:return "Ab Runenschlucht"
 if index==5 and stage()<1 and not dev:return "Ab Waldlichtung"
 if not dev and currency(C.CHESTS[index].currency)<int(C.CHESTS[index].price):return "Nicht genug Ressourcen"
 return ""
func timer()->String:
 var seconds=ceili(maxf(0,float(data.earth_next)-now()))
 return "%02d:%02d:%02d"%[int(seconds/3600),int(seconds/60)%60,seconds%60]
func open_chest(index:int)->bool:
 if chest_status(index)!="":return false
 var chest=C.CHESTS[index]
 if not dev and not spend(chest.currency,int(chest.price)):return false
 var items=C.loot(index,C.STAGES.size()-1 if dev else stage(),rng)
 if index==0:data.earth_next=now()+10800.0
 grant_all(items);data.pending=items;data.pending_chest=index
 return save()
func collect_chest()->bool:
 data.pending=[];data.pending_chest=-1;return save()
func offers()->Array:
 var daily=RandomNumberGenerator.new();daily.seed=day()*5917+31
 var pool=[]
 for card in C.CARDS:
  if available(card):pool.append(card)
 var result=[]
 for i in range(mini(3,pool.size())):
  var card=pool.pop_at(daily.randi_range(0,pool.size()-1));var copies=3+int(card.rarity)
  result.append({"id":"daily_"+str(i),"name":card.name,"item":{"kind":"card","id":card.id,"amount":copies},"price":160+int(card.rarity)*120,"currency":"gold"})
 result.append({"id":"daily_gold","name":"Goldbeutel","item":{"kind":"gold","id":"gold","amount":1000},"price":25,"currency":"rubies"})
 result.append({"id":"daily_gold_big","name":"Goldkiste","item":{"kind":"gold","id":"gold","amount":5000},"price":100,"currency":"rubies"})
 return result
func buy_offer(offer_id:String)->bool:
 refresh_periods()
 if offer_id in data.shop_bought:return false
 for offer in offers():
  if offer.id!=offer_id:continue
  if not spend(offer.currency,offer.price):return false
  grant(offer.item);data.shop_bought.append(offer.id);return save()
 return false
func road_rewards()->Array:
 var items=[]
 for threshold in [50,100,150,200]:
  items.append({"threshold":threshold,"gold":500 if threshold in [50,100] else 800,"rubies":25 if threshold in [100,200] else 0})
 for i in range(1,C.STAGES.size()):
  var stage_def=C.STAGES[i]
  items.append({"threshold":stage_def.threshold,"gold":stage_def.gold,"rubies":stage_def.rubies})
 return items
func settle_road()->Array:
 var items=[]
 var rewards=road_rewards()
 var count=int(data.road_paid)
 while count<rewards.size() and int(data.peak)>=int(rewards[count].threshold):
  if rewards[count].gold>0:items.append({"kind":"gold","id":"gold","amount":rewards[count].gold})
  if rewards[count].rubies>0:items.append({"kind":"rubies","id":"rubies","amount":rewards[count].rubies})
  count+=1
 data.road_paid=count;grant_all(items);return items
func finish_match(match_id:String,a:int,b:int,event_id:String="ranked")->Dictionary:
 if data.last_match==match_id:return {"delta":0,"rewards":[],"new_stage":false}
 refresh_periods()
 var old_stage=stage();var delta=0;var reward=[]
 var win=a>b
 if event_id=="ranked":
  var table=[0,25,28,32]
  delta=table[clampi(a,0,3)] if a>b else -table[clampi(b,0,3)] if a<b else 0
  var old=int(data.points)
  data.points=maxi(0,old+delta);delta=int(data.points)-old
  data.peak=maxi(int(data.peak),int(data.points));reward=settle_road()
 else:
  if win:
   for e in C.EVENTS:
    if e.id==event_id:
     # Event reward only for the first 3 event wins per day; subsequent games remain playable.
     var key=str(day())+":"+event_id
     var n=int(data.events.get(key,0))
     if n<3:
      var first=[{"kind":"gold","id":"gold","amount":e.gold}]
      if e.rubies>0:first.append({"kind":"rubies","id":"rubies","amount":e.rubies})
      grant_all(first);reward+=first
     data.events[key]=n+1;break
 data.matches=int(data.matches)+1;data.daily_matches=int(data.daily_matches)+1
 if win:
  data.wins=int(data.wins)+1;data.daily_wins=int(data.daily_wins)+1;data.pass_xp=int(data.pass_xp)+50
  add_currency("gold",70)
  reward.append({"kind":"gold","id":"gold","amount":70})
  if data.clan!="":add_currency("clan_tokens",18)
 elif a<b:data.losses=int(data.losses)+1;data.pass_xp=int(data.pass_xp)+20
 else:data.draws=int(data.draws)+1;data.pass_xp=int(data.pass_xp)+30
 data.xp=int(data.xp)+10
 while int(data.xp)>=int(data.level)*100:data.xp=int(data.xp)-int(data.level)*100;data.level=int(data.level)+1
 data.last_match=match_id;save()
 return {"delta":delta,"rewards":reward,"new_stage":stage()>old_stage}
func pass_level()->int:return mini(PASS_LEVELS,int(data.pass_xp/100))
func pass_reward(tier:int,premium:bool)->Dictionary:
 if premium:return {"kind":"rubies","id":"rubies","amount":15+tier*2} if tier%2==0 else {"kind":"gold","id":"gold","amount":400+tier*60}
 return {"kind":"gold","id":"gold","amount":200+tier*30} if tier%3!=0 else {"kind":"rubies","id":"rubies","amount":10+tier}
func buy_pass()->bool:
 if data.pass_premium or not spend("rubies",399):return false
 data.pass_premium=true;return save()
func claim_pass(tier:int,premium:bool)->bool:
 var k=str(tier)+(":p" if premium else ":f")
 if tier<1 or tier>pass_level() or (premium and not data.pass_premium) or k in data.pass_claims:return false
 grant(pass_reward(tier,premium));data.pass_claims.append(k);return save()
func tasks()->Array:
 return [{"id":"play","name":"3 Kämpfe absolvieren","progress":data.daily_matches,"need":3,"reward":{"kind":"gold","id":"gold","amount":500}},{"id":"win","name":"2 Kämpfe gewinnen","progress":data.daily_wins,"need":2,"reward":{"kind":"rubies","id":"rubies","amount":30}},{"id":"shop","name":"Ein Tagesangebot kaufen","progress":data.shop_bought.size(),"need":1,"reward":{"kind":"gold","id":"gold","amount":250}}]
func claim_task(id:String)->bool:
 if id in data.daily_claims:return false
 for task in tasks():
  if task.id==id and task.progress>=task.need:
   grant(task.reward);data.pass_xp=int(data.pass_xp)+35;data.daily_claims.append(id);return save()
 return false
func join_clan(name_value:String)->bool:
 var clean=name_value.strip_edges().left(24)
 if clean.is_empty() or data.clan!="":return false
 data.clan=clean;return save()
func leave_clan()->bool:
 data.clan="";return save()
func donate(id:String)->bool:
 if data.clan=="" or int(data.clan_donation_day)==day() or amount(id)<2:return false
 data.cards[id].essence=amount(id)-2;data.clan_donation_day=day();add_currency("clan_tokens",25);add_currency("gold",80);return save()
func request_card(id:String)->bool:
 if data.clan=="" or int(data.clan_request_day)==day() or not owned(id):return false
 grant({"kind":"card","id":id,"amount":3});data.clan_request_day=day();return save()
func equip(kind:String,id:String)->bool:
 if kind not in ["banner","icon"] or int(data.inventory.get(kind+":"+id,0))<=0:return false
 data[kind]=id;return save()
func dev_change(kind:String,amount_value:int)->bool:
 if not dev:return false
 if kind in ["gold","rubies","clan_tokens"]:add_currency(kind,amount_value)
 elif kind=="points":
  data.points=maxi(0,int(data.points)+amount_value);data.peak=maxi(int(data.peak),int(data.points));settle_road()
 elif kind=="pass_xp":data.pass_xp=maxi(0,int(data.pass_xp)+amount_value)
 elif kind=="essence":
  for id in data.cards:data.cards[id].essence=clampi(amount(id)+amount_value,0,CAP)
 elif kind=="mutation":
  data.inventory["mutation:0"]=int(data.inventory.get("mutation:0",0))+amount_value
 elif kind=="champion_token":data.inventory["champion_token:token"]=int(data.inventory.get("champion_token:token",0))+amount_value
 else:return false
 return save()
