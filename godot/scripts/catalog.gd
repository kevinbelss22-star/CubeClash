extends RefCounted
class_name CubeCatalog

const CARDS = [
 {"id":"holzpfahl","name":"Holzpfahl-Salve","short":"Holzpfähle","kind":"spell","rarity":0,"cost":2,"hp":0,"damage":42,"rate":2.0,"speed":0,"range":1.8,"area":1.75,"hits":3,"time":1.5,"count":1,"air":false,"heal":0,"stage":0,"starter":true,"lore":"Ein Hagel gespitzter Trainingspfähle trifft Bodenziele."},
 {"id":"funken","name":"Funken-Schriftrolle","short":"Funken","kind":"spell","rarity":1,"cost":3,"hp":0,"damage":32,"rate":2.0,"speed":0,"range":1.8,"area":1.75,"hits":4,"time":2.0,"count":1,"air":true,"heal":0,"stage":0,"starter":false,"lore":"Eine Runenschriftrolle entlädt glühende Funken gegen Boden- und Luftziele."},
 {"id":"rekrut","name":"Rekrut mit Holzschwert","short":"Rekrut","kind":"melee","rarity":0,"cost":2,"hp":520,"damage":75,"rate":1.0,"speed":1.6,"range":0.86,"count":1,"air":false,"heal":0,"stage":0,"starter":true,"lore":"Ein mutiger Lehrling mit seinem ersten Holzschwert."},
 {"id":"speer","name":"Steinspeer-Läufer","short":"Speerläufer","kind":"ranged","rarity":0,"cost":3,"hp":370,"damage":93,"rate":0.8,"speed":2.2,"range":2.65,"count":1,"air":true,"heal":0,"stage":0,"starter":true,"lore":"Ein flinker Speerkämpfer, der auch fliegende Ziele erreicht."},
 {"id":"hammer","name":"Kriegshammer-Lehrling","short":"Hammer","kind":"melee","rarity":1,"cost":4,"hp":840,"damage":125,"rate":0.65,"speed":1.0,"range":1.1,"area":1.05,"count":1,"air":false,"heal":0,"stage":0,"starter":true,"lore":"Seine mächtigen Hiebe erschüttern das umliegende Gelände."},
 {"id":"bogen","name":"Flinke Bogenschützin","short":"Bogen","kind":"ranged","rarity":0,"cost":3,"hp":320,"damage":78,"rate":1.25,"speed":1.8,"range":2.8,"count":1,"air":true,"heal":0,"stage":0,"starter":true,"lore":"Eine treffsichere Schützin aus dem Ausbildungslager."},
 {"id":"heiler","name":"Lager-Heiler","short":"Heiler","kind":"heal","rarity":2,"cost":4,"hp":460,"damage":0,"rate":1.0,"speed":1.3,"range":2.4,"count":1,"air":false,"heal":62,"stage":0,"starter":true,"lore":"Seine Kristalllaterne stärkt verletzte Verbündete."},
 {"id":"golem","name":"Eisenplatten-Golem","short":"Eisengolem","kind":"tank","rarity":2,"cost":5,"hp":1850,"damage":112,"rate":0.7,"speed":0.7,"range":0.95,"count":1,"air":false,"heal":0,"stage":0,"starter":false,"lore":"Ein schwerer Wächter aus geschmiedeten Eisenplatten."},
 {"id":"segel","name":"Segel-Gleitschütze","short":"Gleiter","kind":"flight","rarity":1,"cost":3,"hp":450,"damage":98,"rate":0.9,"speed":1.85,"range":2.7,"count":1,"air":false,"heal":0,"stage":0,"starter":true,"lore":"Ein luftiger Holzgleiter überquert jedes Hindernis."},
 {"id":"drohnen","name":"Schwarm-Drohnen","short":"Drohnen","kind":"flight","rarity":1,"cost":3,"hp":145,"damage":37,"rate":1.5,"speed":2.5,"range":2.3,"count":3,"air":true,"heal":0,"stage":0,"starter":false,"lore":"Drei Werkstatt-Drohnen fliegen gemeinsam in den Kampf."},
 {"id":"puppe","name":"Übungspuppen-Turm","short":"Übungsturm","kind":"building","rarity":0,"cost":3,"hp":820,"damage":89,"rate":1.0,"speed":0,"range":3.55,"count":1,"air":true,"heal":0,"stage":0,"starter":true,"lore":"Eine befestigte Trainingspuppe verteidigt den Weg."},
 {"id":"barrikade","name":"Pfeilstand-Barrikade","short":"Pfeilstand","kind":"building","rarity":2,"cost":4,"hp":1250,"damage":112,"rate":1.15,"speed":0,"range":3.6,"count":1,"air":true,"heal":0,"stage":0,"starter":false,"lore":"Ein massiver Saphir-Schützenposten."},
 {"id":"waldhueter","name":"Waldhüter","short":"Waldhüter","kind":"melee","rarity":1,"cost":3,"hp":510,"damage":118,"rate":1.05,"speed":2.1,"range":0.9,"count":1,"air":false,"heal":0,"stage":1,"starter":false,"lore":"Ein Speerträger verteidigt die geheimen Waldpfade."},
 {"id":"mooswacht","name":"Mooswacht","short":"Mooswacht","kind":"tank","rarity":2,"cost":6,"hp":2350,"damage":140,"rate":0.6,"speed":0.65,"range":1.1,"area":1.1,"count":1,"air":false,"heal":0,"stage":1,"starter":false,"lore":"Ein uralter Steinriese mit leuchtendem Waldkern."},
 {"id":"dornenwirbel","name":"Dornenwirbel","short":"Dornen","kind":"spell","rarity":0,"cost":2,"hp":0,"damage":48,"rate":1.6,"speed":0,"range":1.8,"area":1.8,"hits":3,"time":1.8,"count":1,"air":false,"heal":0,"stage":1,"starter":false,"lore":"Verzauberte Ranken wirbeln um ein Boden-Zielgebiet."},
 {"id":"waldturm","name":"Kronenwacht-Turm","short":"Waldturm","kind":"building","rarity":1,"cost":4,"hp":1120,"damage":116,"rate":1.2,"speed":0,"range":3.8,"count":1,"air":true,"heal":0,"stage":1,"starter":false,"lore":"Ein Wachturm feuert aus seinem geschützten Nest."},
 {"id":"runenmeister","name":"Runenmeister","short":"Runenmeister","kind":"ranged","rarity":3,"cost":5,"hp":860,"damage":160,"rate":0.95,"speed":1.5,"range":3.1,"area":1.1,"count":1,"air":true,"heal":0,"stage":2,"starter":false,"lore":"Champion: Runenstöße treffen nahe Gegner im Wirkungsfeld."},
 {"id":"bergwaechter","name":"Bergwächter","short":"Bergwächter","kind":"tank","rarity":3,"cost":6,"hp":2750,"damage":175,"rate":0.7,"speed":0.8,"range":1.1,"area":1.1,"count":1,"air":false,"heal":0,"stage":3,"starter":false,"lore":"Champion: Ein kolossaler Gebirgswächter hält die Front."},
 {"id":"daemmerjaeger","name":"Dämmerjäger","short":"Dämmerjäger","kind":"melee","rarity":3,"cost":4,"hp":820,"damage":135,"rate":1.5,"speed":2.6,"range":1.0,"count":1,"air":false,"heal":0,"stage":4,"starter":false,"lore":"Champion: Schnelle Doppelklingen stürmen durch die Schatten."}
]
const RARITIES = ["Erde","Gold","Saphir","Champion"]
const RARITY_COLORS = ["c6a37c","f4c85e","68c4ff","b991ff"]
const STAGES = [
 {"name":"Ausbildungslager","threshold":0,"color":"86b95e","gold":0,"rubies":0},
 {"name":"Waldlichtung","threshold":250,"color":"469d77","gold":2000,"rubies":100},
 {"name":"Runenschlucht","threshold":500,"color":"7c8ac8","gold":3500,"rubies":150},
 {"name":"Gipfelwacht","threshold":800,"color":"9aaac3","gold":5000,"rubies":200},
 {"name":"Dämmerhain","threshold":1250,"color":"9274c2","gold":6500,"rubies":250},
 {"name":"Smaragd-Liga","threshold":1800,"color":"5cd8a8","gold":8500,"rubies":300},
 {"name":"Kristall-Liga","threshold":2600,"color":"82d6ff","gold":10000,"rubies":400},
 {"name":"Ewige Festung","threshold":4000,"color":"f0cc75","gold":15000,"rubies":500}
]
const CHESTS = [
 {"name":"Erde-Kiste","min":2,"max":3,"price":0,"currency":"gold","color":"a7ca83"},
 {"name":"Zwergen-Kiste","min":4,"max":6,"price":750,"currency":"gold","color":"dbaf85"},
 {"name":"Kriegs-Kiste","min":6,"max":9,"price":1600,"currency":"gold","color":"ed9c86"},
 {"name":"Smaragd-Kiste","min":8,"max":10,"price":90,"currency":"rubies","color":"6ceac2"},
 {"name":"Mystische Kiste","min":8,"max":12,"price":160,"currency":"rubies","color":"d3a0ff"},
 {"name":"Mutation-Kiste","min":1,"max":1,"price":100,"currency":"rubies","color":"b7e96b"},
 {"name":"Champion-Kiste","min":1,"max":1,"price":140,"currency":"rubies","color":"ffd66b"},
 {"name":"Liga-Kiste","min":8,"max":15,"price":220,"currency":"rubies","color":"c7b5ff"},
 {"name":"Clan-Kiste","min":6,"max":10,"price":100,"currency":"clan_tokens","color":"81d8f6"}
]
const COSMETICS = {"emote":["Winken","Jubel","Steinface","Lachen","Daumen hoch","Siegertanz","Staunen","Kampfgeist"],"banner":["Waldwacht","Goldschmiede","Mondlicht","Feuerfels","Smaragdpfad","Nebelwald","Sternenwacht","Bergfeste"],"icon":["Eichenblatt","Amboss","Schild","Kristall","Flamme","Stern","Krone","Würfel"],"splitter":["Erdsplitter","Goldsplitter","Saphirsplitter","Runensplitter"],"marke":["Erdmarke","Goldmarke","Saphirmarke","Runenmarke"],"mutation":["Dornenkern","Kristallkern","Glutkern","Sturmkern"]}
const EVENTS = [
 {"id":"blitz","name":"Blitz-Arena","description":"90 Sekunden Kampf, danach 45 Sekunden Boost.","round":90.0,"boost":45.0,"speed":1.0,"gold":350,"rubies":10},
 {"id":"surge","name":"Essenzsturm","description":"Doppelte Essenz von Beginn an. 3 Minuten Kampf.","round":180.0,"boost":60.0,"speed":2.0,"gold":500,"rubies":15},
 {"id":"training","name":"Trainingsduell","description":"Module und Decks ohne Siegespunkte üben.","round":300.0,"boost":180.0,"speed":1.0,"gold":100,"rubies":0}
]
static func kind_name(c: Dictionary) -> String:
 return {"spell":"Zauber","melee":"Nahkampf","ranged":"Fernkampf","tank":"Tank","flight":"Luft-Einheit","heal":"Support","building":"Gebäude"}.get(c.kind,"Einheit")
static func attr(c: Dictionary, key: String, lv: int, mutated: bool = false) -> float:
 return float(c.get(key,0))*pow(1.075,maxi(0,lv-1))*(1.12 if mutated and key in ["hp","damage","heal"] else 1.0)
static func required(c: Dictionary, lv: int) -> int:
 return 3+int(c.rarity)*2+maxi(0,lv-1)*2
static func upgrade_gold(c: Dictionary, lv: int) -> int:
 return (120+int(c.rarity)*80)*lv*lv
static func stage(peak: int) -> int:
 var answer = 0
 for i in range(STAGES.size()):
  if peak >= int(STAGES[i].threshold): answer=i
 return answer
static func card_index(id: String) -> int:
 for i in range(CARDS.size()):
  if CARDS[i].id==id:return i
 return -1
static func texture(id: String) -> Texture2D:
 var path="res://assets/card_"+id+".webp"
 return load(path) if ResourceLoader.exists(path) else load("res://assets/card_golem.webp")
static func chest_texture(i: int) -> AtlasTexture:
 var a=AtlasTexture.new()
 a.atlas=load("res://assets/chest_atlas.webp")
 var v=a.atlas.get_size()/3.0
 a.region=Rect2(Vector2(i%3,int(i/3))*v,v)
 return a
static func loot(index: int, stage_id: int, rng: RandomNumberGenerator) -> Array:
 var c=CHESTS[index]
 if index==5:return [{"kind":"mutation","id":str(rng.randi_range(0,3)),"amount":1}]
 if index==6:
  var champions=[]
  for i in range(16,CARDS.size()):
   if CARDS[i].stage<=stage_id:champions.append(CARDS[i].id)
  if champions.is_empty() or rng.randi_range(0,1)==0:return [{"kind":"champion_token","id":"token","amount":1}]
  return [{"kind":"card","id":champions[rng.randi_range(0,champions.size()-1)],"amount":1}]
 var factor=[1,2,3,4,5,1,1,6,5][index]
 var pool=[]
 for card in CARDS:
  if card.stage<=stage_id:
   pool.append({"kind":"card","id":card.id,"amount":rng.randi_range(1,factor)})
 var out=[{"kind":"gold","id":"gold","amount":rng.randi_range(60,150)*factor}]
 var picked=rng.randi_range(0,pool.size()-1)
 out.append(pool.pop_at(picked))
 if index in [7,8] and pool.size()>0:out.append(pool.pop_at(rng.randi_range(0,pool.size()-1)))
 if index>0:
  for kind in ["emote","banner","icon"]:
   for j in range(COSMETICS[kind].size()):pool.append({"kind":kind,"id":str(j),"amount":1})
  if index>=2:
   for j in range(4):pool.append({"kind":"splitter","id":str(j),"amount":1})
  if index>=3:
   pool.append({"kind":"rubies","id":"rubies","amount":rng.randi_range(3,8)*factor})
   for j in range(4):pool.append({"kind":"marke","id":str(j),"amount":1})
  if index in [7,8]:
   for j in range(4):pool.append({"kind":"mutation","id":str(j),"amount":1})
   pool.append({"kind":"champion_token","id":"token","amount":1})
 var n=rng.randi_range(c.min,c.max)
 while out.size()<n and not pool.is_empty():out.append(pool.pop_at(rng.randi_range(0,pool.size()-1)))
 return out
static func reward_name(item: Dictionary)->String:
 if item.kind=="gold":return "Gold"
 if item.kind=="rubies":return "Rubine"
 if item.kind=="card":
  var i=card_index(item.id)
  return CARDS[i].name if i>=0 else "Karte"
 if item.kind=="champion_token":return "Champion-Marke"
 if item.kind=="clan_tokens":return "Gildenmarken"
 var list=COSMETICS.get(item.kind,[])
 return list[int(item.id)] if int(item.id)<list.size() else item.kind
