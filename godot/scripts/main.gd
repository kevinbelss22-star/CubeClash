extends Control
const C=preload("res://scripts/catalog.gd")
const A=preload("res://scripts/account.gd")
const B=preload("res://scripts/battle.gd")
const Arena=preload("res://scripts/arena.gd")
const GOLD=Color("#f4cd76")
const MINT=Color("#76dfc9")
const INK=Color("#102b36")
const LIGHT=Color("#eaf5ee")
var account
var page="mode"
var card_tab="deck"
var filter_value=0
var card_id=""
var card_info=false
var selected_slot=-1
var ui:Control
var music:AudioStreamPlayer
var sound:AudioStreamPlayer
var music_on=true
var sound_on=true
var toast_label:Label
var toast_time=0.0
var battle
var arena
var battle_view:SubViewportContainer
var sub:SubViewport
var hand_bar:HBoxContainer
var hand_buttons=[]
var clock:Label
var energy_text:Label
var energy_bar:ProgressBar
var battle_status:Label
var battle_score:Label
var battle_selected=-1
var paused=false
var settled=false
var battle_mode="ranked"
var result_panel
var earth_label:Label
var card_filter_names=["Alle","Besitz","Gesperrt","Erde","Gold","Saphir","Champion","Einheiten","Zauber","Gebäude","Im Deck"]
func _ready():
 ui=Control.new();add_child(ui);ui.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
 music=AudioStreamPlayer.new();add_child(music)
 sound=AudioStreamPlayer.new();add_child(sound)
 var cfg=ConfigFile.new()
 if cfg.load("user://settings.cfg")==OK:
  music_on=cfg.get_value("audio","music",true);sound_on=cfg.get_value("audio","sound",true)
 var stream=load("res://assets/menu_music.ogg");stream.loop=true;music.stream=stream;music.volume_db=-19
 if music_on:music.play()
 show_mode()
func fx(name_value="ui_click"):
 if sound_on:
  sound.stream=load("res://assets/"+name_value+".ogg");sound.volume_db=-13;sound.play()
func style(bg:Color,edge:Color=Color("#4f7881"),radius=10)->StyleBoxFlat:
 var s=StyleBoxFlat.new();s.bg_color=bg;s.border_color=edge;s.set_border_width_all(2);s.set_corner_radius_all(radius)
 s.content_margin_left=8;s.content_margin_right=8;s.content_margin_top=6;s.content_margin_bottom=6
 return s
func at(node:Control,parent:Node,pos:Vector2,sz:Vector2):
 parent.add_child(node);node.position=pos;node.size=sz
 return node
func label(t:String,sz=18,c:Color=LIGHT,center=false)->Label:
 var l=Label.new();l.text=t;l.add_theme_font_size_override("font_size",sz);l.add_theme_color_override("font_color",c)
 l.autowrap_mode=TextServer.AUTOWRAP_WORD_SMART
 if center:l.horizontal_alignment=HORIZONTAL_ALIGNMENT_CENTER
 return l
func btn(t:String,action:Callable,accent=false,h=42)->Button:
 var b=Button.new();b.text=t;b.custom_minimum_size=Vector2(clampi(int(t.length()*7.8)+18,60,120),h);b.add_theme_font_size_override("font_size",17)
 b.add_theme_color_override("font_color",INK if accent else LIGHT);b.add_theme_color_override("font_hover_color",INK if accent else Color.WHITE)
 b.add_theme_stylebox_override("normal",style(GOLD if accent else Color("#214c59"),Color("#ffe6a1") if accent else Color("#648e94")))
 b.add_theme_stylebox_override("hover",style(GOLD.lightened(.1) if accent else Color("#316a72"),MINT))
 b.add_theme_stylebox_override("pressed",style(Color("#d29c50") if accent else Color("#276373"),MINT))
 b.add_theme_stylebox_override("disabled",style(Color("#253b43"),Color("#41545a")))
 b.autowrap_mode=TextServer.AUTOWRAP_WORD_SMART
 b.pressed.connect(func():fx();action.call())
 return b
func pic(tex:Texture2D,height_value:float,cover=false)->TextureRect:
 var p=TextureRect.new();p.texture=tex;p.expand_mode=TextureRect.EXPAND_IGNORE_SIZE;p.stretch_mode=TextureRect.STRETCH_KEEP_ASPECT_COVERED if cover else TextureRect.STRETCH_KEEP_ASPECT_CENTERED;p.custom_minimum_size.y=height_value;p.mouse_filter=Control.MOUSE_FILTER_IGNORE
 return p
func box(parent:Node,spacing=8)->VBoxContainer:
 var v=VBoxContainer.new();v.add_theme_constant_override("separation",spacing);parent.add_child(v);return v
func row(parent:Node,spacing=8)->HBoxContainer:
 var v=HBoxContainer.new();v.add_theme_constant_override("separation",spacing);parent.add_child(v);return v
func panel(parent:Node,edge:Color=Color("#547d83"),bg:Color=Color("#132f3deF"))->VBoxContainer:
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(bg,edge));parent.add_child(p)
 return box(p,7)
func grow(n:Control):
 n.size_flags_horizontal=Control.SIZE_EXPAND_FILL
func clear():
 for node in ui.get_children():ui.remove_child(node);node.queue_free()
 toast_label=null;earth_label=null
func backdrop(texture="lobby_world"):
 var bg=pic(load("res://assets/"+texture+".webp"),0,true);at(bg,ui,Vector2.ZERO,Vector2(480,900))
 var shade=ColorRect.new();shade.color=Color(0.018,0.06,0.085,0.57);shade.mouse_filter=Control.MOUSE_FILTER_IGNORE;at(shade,ui,Vector2.ZERO,Vector2(480,900))
func show_mode():
 battle=null;clear();page="mode";backdrop("loading_scene")
 var title=label("CUBE\nCLASH",58,GOLD,true);at(title,ui,Vector2(20,66),Vector2(440,170))
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(Color("#102e3ceF"),MINT));at(p,ui,Vector2(30,530),Vector2(420,285))
 p.modulate.a=0.0;var tween=create_tween();tween.tween_property(p,"modulate:a",1.0,0.38)
 var v=box(p,12);v.add_child(label("DEINE FESTUNG. DEINE TAKTIK.",20,MINT,true))
 v.add_child(btn("START",func():select_mode(false),true,65))
 v.add_child(btn("DEVELOPMENT",func():select_mode(true),false,62))
 v.add_child(label("Separater Testspielstand · v0.9.1",15,Color("#b2ccca"),true))
func select_mode(dev:bool):
 account=A.new(dev);card_tab="deck";selected_slot=-1;show_page("home")
 if not account.data.pending.is_empty():show_page("loot")
 print("CUBE_MODE ", "DEV" if dev else "NORMAL")
func top():
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(Color("#0b2836"),Color("#54898d"),6));at(p,ui,Vector2(8,8),Vector2(464,76))
 var h=row(p,5)
 var level=box(h,2);level.custom_minimum_size.x=96;level.add_child(label("LV. %d"%int(account.data.level),18,MINT,true));var xp=ProgressBar.new();xp.max_value=int(account.data.level)*100;xp.value=int(account.data.xp);xp.show_percentage=false;xp.custom_minimum_size=Vector2(0,9);level.add_child(xp);level.add_child(label("%d XP"%int(account.data.xp),12,LIGHT,true))
 var gold=box(h,0);grow(gold);gold.add_child(label("GOLD",12,GOLD,true));gold.add_child(label(fmt(account.currency("gold")),23,GOLD,true))
 var ruby=box(h,0);grow(ruby);ruby.add_child(label("RUBINE",12,Color("#fb8ba9"),true));ruby.add_child(label(fmt(account.currency("rubies")),23,LIGHT,true))
 h.add_child(btn("⚙",func():show_page("settings"),false,52))
func fmt(n:int)->String:
 var s=str(n);var out=""
 for i in range(s.length()):
  if i>0 and (s.length()-i)%3==0:out+="."
  out+=s[i]
 return out
func nav():
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(Color("#091f2d"),Color("#466e7c"),4));at(p,ui,Vector2(5,820),Vector2(470,75))
 var h=row(p,4)
 for pair in [["home","Start"],["cards","Karten"],["clan","Clans"],["shop","Shop"],["events","Event"]]:
  var key=pair[0];var b=btn(pair[1],func():show_page(key),page==key,60);b.add_theme_font_size_override("font_size",15);grow(b);h.add_child(b)
func body(title:String="",back="")->VBoxContainer:
 var sc=ScrollContainer.new();sc.horizontal_scroll_mode=ScrollContainer.SCROLL_MODE_DISABLED;at(sc,ui,Vector2(12,94),Vector2(456,716))
 var v=box(sc,9);v.size_flags_horizontal=Control.SIZE_EXPAND_FILL
 if title!="":
  var h=row(v)
  if back!="":h.add_child(btn("‹",func():show_page(back),false,42))
  var l=label(title,26,GOLD);grow(l);h.add_child(l)
 return v
func show_page(key:String):
 if account==null:return
 if battle!=null:battle=null;arena=null
 page=key;clear();account.refresh_periods();backdrop();top();nav()
 match key:
  "home":home_page()
  "cards":cards_page()
  "card":detail_page()
  "shop":shop_page()
  "loot":loot_page()
  "road":road_page()
  "pass":pass_page()
  "quests":quest_page()
  "events":events_page()
  "clan":clan_page()
  "clan_cards":clan_cards_page()
  "inventory":inventory_page()
  "profile":profile_page()
  "rank":rank_page()
  "settings":settings_page()
  "dev":dev_page()
 print("CUBE_PAGE ",key)
func make_arena(parent:Node,height_value:float,sim=null,preview=false):
 var v=SubViewportContainer.new();v.stretch=true;v.custom_minimum_size=Vector2(0,height_value);parent.add_child(v)
 var s=SubViewport.new();s.size=Vector2i(430,int(height_value));s.own_world_3d=true;s.render_target_update_mode=SubViewport.UPDATE_ALWAYS;s.msaa_3d=Viewport.MSAA_DISABLED;v.add_child(s)
 var scene=Arena.new(sim,account.stage(),preview);s.add_child(scene)
 if not preview:battle_view=v;sub=s;arena=scene
 return v
func home_page():
 var v=body()
 var p=panel(v,MINT);var h=row(p)
 var player=box(h,2);grow(player);player.add_child(label(account.data.name+("  · TEST" if account.dev else ""),24));player.add_child(label("Siegespunkte %s · %d Siege"%[fmt(int(account.data.points)),int(account.data.wins)],15,GOLD))
 h.add_child(btn("Profil",func():show_page("profile"),false,50))
 var hero=panel(v,Color("#99774a"));hero.add_child(label("STAGE %d · %s"%[account.stage(),C.STAGES[account.stage()].name],22,GOLD,true));make_arena(hero,282,null,true)
 hero.add_child(btn("STAGE-PFAD  ·  %s SP"%fmt(int(account.data.points)),func():show_page("road"),false,43))
 var controls=row(v,7)
 var chest=btn("Erde-Kiste",func():open_chest(0),false,64);grow(chest);controls.add_child(chest)
 var fight=btn("KÄMPFEN",func():start_battle("ranked"),true,64);fight.size_flags_horizontal=Control.SIZE_EXPAND_FILL;fight.size_flags_stretch_ratio=1.6;controls.add_child(fight)
 var rank=btn("Rangliste",func():show_page("rank"),false,64);grow(rank);controls.add_child(rank)
 earth_label=label("Erde-Kiste bereit" if account.chest_status(0)=="" else account.chest_status(0),14,MINT,true);v.add_child(earth_label)
 var quick=row(v,6)
 for pair in [["Pass","pass"],["Aufgaben","quests"],["Inventar","inventory"]]:
  var key=pair[1];var b=btn(pair[0],func():show_page(key));grow(b);quick.add_child(b)
func tile(id:String,compact=false)->VBoxContainer:
 var outer=VBoxContainer.new();outer.add_theme_constant_override("separation",3)
 if id=="":
  var button=btn("+ Platz",func():card_tab="collection";show_page("cards"),false,106 if compact else 120);outer.add_child(button);return outer
 var c=C.CARDS[C.card_index(id)]
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(Color("#142f3e"),Color(C.RARITY_COLORS[c.rarity]),7));outer.add_child(p)
 var v=box(p,2);var b=Button.new();b.icon=C.texture(id);b.expand_icon=true;b.custom_minimum_size=Vector2(0,88 if compact else 106);b.add_theme_stylebox_override("normal",style(Color("#112d3b"),Color(C.RARITY_COLORS[c.rarity]),5));b.pressed.connect(func():fx();card_id=id;card_info=false;show_page("card"));v.add_child(b)
 var name_label=label("%d · %s"%[c.cost,c.short],12 if compact else 15,Color(C.RARITY_COLORS[c.rarity]),true);v.add_child(name_label)
 v.add_child(label("Lv. %d · %d/%d"%[account.leveled(id),account.amount(id),C.required(c,maxi(1,account.leveled(id)))] if account.owned(id) else "Gesperrt",11 if compact else 13,MINT if account.owned(id) else Color("#a6aeb2"),true))
 return outer
func cards_page():
 var v=body("Karten")
 var h=row(v)
 var d=btn("Decks",func():card_tab="deck";selected_slot=-1;show_page("cards"),card_tab=="deck");grow(d);h.add_child(d)
 var s=btn("Sammlung",func():card_tab="collection";show_page("cards"),card_tab=="collection");grow(s);h.add_child(s)
 var decks=row(v,4)
 for i in range(5):
  var index=i;var button=btn("%d"%[i+1],func():account.set_deck(index);show_page("cards"),int(account.data.active)==i);grow(button);decks.add_child(button)
 v.add_child(label("Deck %d · %d/10 Karten"%[int(account.data.active)+1,account.deck_ids().size()],18,MINT))
 if card_tab=="deck":
  var grid=GridContainer.new();grid.columns=5;grid.add_theme_constant_override("h_separation",4);grid.add_theme_constant_override("v_separation",5);v.add_child(grid)
  for i in range(10):
   var id=account.deck()[i]
   var cell=tile(id,true);grow(cell);grid.add_child(cell)
   if id=="":
    var slot=i
    cell.get_child(0).pressed.connect(func():selected_slot=slot)
  var p=panel(v,MINT);p.add_child(label("KAMPFESSENZ",20,MINT));p.add_child(label("Ø Kosten / 1 Essenz: %.2f s"%account.average(),19,GOLD));p.add_child(label("Max. 12 Essenz · %.2f s von leer bis voll\nGünstigere Karten verkürzen die Regenerationszeit."%(account.average()*12),15));p.add_child(btn("Trainingsduell",func():start_battle("training")))
 else:
  var f=OptionButton.new();for_filter(f);v.add_child(f)
  var grid=GridContainer.new();grid.columns=3;grid.add_theme_constant_override("h_separation",5);grid.add_theme_constant_override("v_separation",6);v.add_child(grid)
  var found=0
  for c in C.CARDS:
   var owned=account.owned(c.id)
   var valid=true
   match filter_value:
    1:valid=owned
    2:valid=not owned
    3,4,5,6:valid=c.rarity==filter_value-3
    7:valid=c.kind not in ["spell","building"]
    8:valid=c.kind=="spell"
    9:valid=c.kind=="building"
    10:valid=c.id in account.deck()
   if valid:
    var cell=tile(c.id);grow(cell);grid.add_child(cell);found+=1
  if found==0:v.add_child(label("Keine Karten für diesen Filter.",18))
func for_filter(f:OptionButton):
 for name_value in card_filter_names:f.add_item(name_value)
 f.select(filter_value);f.custom_minimum_size.y=40;f.item_selected.connect(func(i):filter_value=i;show_page("cards"))
func detail_page():
 var c=C.CARDS[C.card_index(card_id)];var id=card_id;var owned=account.owned(id);var lv=maxi(1,account.leveled(id));var v=body("Kartenarchiv","cards")
 var p=panel(v,Color(C.RARITY_COLORS[c.rarity]));p.add_child(pic(C.texture(id),216,true));p.add_child(label(c.name,23,GOLD,true));p.add_child(label("%s · %s · Kosten %d · Lv. %d"%[C.RARITIES[c.rarity],C.kind_name(c),c.cost,lv],16,MINT,true))
 p.add_child(label("Essenz %d / %d"%[account.amount(id),C.required(c,lv)],16,LIGHT,true))
 var h=row(p);var info=btn("Info",func():card_info=false;show_page("card"),not card_info);grow(info);h.add_child(info);var stat=btn("Werteblatt",func():card_info=true;show_page("card"),card_info);grow(stat);h.add_child(stat)
 if card_info:
  var mut=account.data.cards.get(id,{}).get("mutation",false)
  for s in [["Lebenspunkte",int(C.attr(c,"hp",lv,mut))],["Schaden/Treffer",int(C.attr(c,"damage",lv,mut))],["Angriffe/s",c.rate],["Schaden/s",snappedf(C.attr(c,"damage",lv,mut)*c.rate,.1)],["Reichweite",c.range],["Flächenschaden-Radius",c.get("area",0)],["Geschwindigkeit",c.speed],["Einheiten",c.count],["Heilung/s",c.heal],["Zaubertreffer",c.get("hits",0)],["Angriffsziel","Boden + Luft" if c.air else "Boden"]]:
   var line=row(p);var l=label(str(s[0]),15,Color("#bcd0ce"));grow(l);line.add_child(l);line.add_child(label(str(s[1]),17,LIGHT))
 else:p.add_child(label(c.lore,18));p.add_child(label("Erhältlich ab "+C.STAGES[c.stage].name,15,MINT))
 if owned:
  var upgrade=btn("Upgrade · %s Gold"%fmt(C.upgrade_gold(c,lv)) if lv<20 else "Maximum erreicht",func():upgrade_confirm(id),true)
  upgrade.disabled=lv>=20;p.add_child(upgrade)
  var deck_button=btn("− Aus Deck" if id in account.deck() else "+ Ins aktive Deck",func():
   if id in account.deck():account.remove_card(id);show_page("card")
   else:
    var slot=selected_slot if selected_slot>=0 and account.deck()[selected_slot]=="" else account.deck().find("")
    if slot<0:toast("Deck ist voll")
    else:account.add_card(id,slot);selected_slot=-1;show_page("card")
  );p.add_child(deck_button)
  if c.kind!="spell":
   var m=btn("Mutation · 3 Kerne" if not account.data.cards[id].mutation else "Mutation aktiv",func():perform(func():account.mutate(id),"Mutation aktiviert","3 Mutationskerne benötigt"));m.disabled=account.data.cards[id].mutation;p.add_child(m)
 elif c.rarity==3:
  p.add_child(btn("Mit 3 Champion-Marken freischalten",func():perform(func():account.unlock_champion(id),"Champion freigeschaltet","Marken / Stage fehlen")))
 else:p.add_child(label("Noch nicht erhalten. Kisten und Tagesangebote öffnen!",16))
func upgrade_confirm(id:String):
 var c=C.CARDS[C.card_index(id)];var lv=account.leveled(id)
 var dialog=ConfirmationDialog.new();dialog.title="Upgrade bestätigen";dialog.dialog_text="Lv. %d → %d\n%d Kartenessenz · %s Gold"%[lv,lv+1,C.required(c,lv),fmt(C.upgrade_gold(c,lv))];dialog.ok_button_text="Bestätigen";dialog.cancel_button_text="Abbrechen";ui.add_child(dialog);dialog.confirmed.connect(func():perform(func():account.upgrade(id),"Upgrade erfolgreich","Nicht genug Essenz oder Gold"));dialog.popup_centered(Vector2i(360,190))
func perform(call:Callable,success:String,failure:String):
 if call.call():show_page(page);fx("chest_reward");toast(success)
 else:toast(failure)
func reward_text(item:Dictionary)->String:return "%s × %s"%[fmt(int(item.amount)),C.reward_name(item)]
func shop_page():
 var v=body("Marktplatz");v.add_child(label("Nur virtuelle Spielwährung · keine Echtgeldkäufe",14,MINT))
 var p=panel(v,GOLD);p.add_child(label("TAGESANGEBOTE",21,GOLD))
 for offer in account.offers():
  var id=offer.id;var h=row(p);var t=label(reward_text(offer.item),17);grow(t);h.add_child(t)
  var b=btn("Erhalten" if id in account.data.shop_bought else "%s %s"%[fmt(offer.price), "Gold" if offer.currency=="gold" else "Rubine"],func():perform(func():account.buy_offer(id),"Gekauft","Nicht genug Währung"));b.disabled=id in account.data.shop_bought;h.add_child(b)
 v.add_child(label("KISTEN",24,GOLD))
 for i in range(C.CHESTS.size()):
  var n=i;var c=C.CHESTS[i];var r=panel(v,Color(c.color));var h=row(r,7);var img=pic(C.chest_texture(i),87);img.custom_minimum_size.x=92;h.add_child(img);var t=box(h,3);grow(t);t.add_child(label(c.name,19,Color(c.color)));t.add_child(label("%d–%d Beutearten"%[c.min,c.max],14))
  var status=account.chest_status(i)
  t.add_child(btn(status if status!="" else "Gratis öffnen" if i==0 or account.dev else "Öffnen · %s %s"%[fmt(c.price),"Gold" if c.currency=="gold" else "Rubine" if c.currency=="rubies" else "Gildenmarken"],func():open_chest(n),status=="",42))
func open_chest(i:int):
 if not account.data.pending.is_empty():show_page("loot");return
 if account.open_chest(i):fx("chest_open");show_page("loot")
 else:toast(account.chest_status(i))
func loot_page():
 var v=body("Deine Beute","shop")
 if account.data.pending.is_empty():v.add_child(label("Keine ausstehende Beute."));return
 var p=panel(v,GOLD);p.add_child(pic(C.chest_texture(int(account.data.pending_chest)),180));p.add_child(label("BELOHNUNGEN ERHALTEN",23,GOLD,true))
 for item in account.data.pending:p.add_child(label(reward_text(item),18,MINT))
 p.add_child(btn("Alles einsammeln",func():account.collect_chest();fx("chest_reward");show_page("shop"),true,55))
func road_page():
 var v=body("Stage-Pfad","home");v.add_child(label("Aktuell %d SP · Bestwert %d SP"%[int(account.data.points),int(account.data.peak)],18,MINT))
 for s in range(C.STAGES.size()):
  var stage_def=C.STAGES[s];var p=panel(v,Color(stage_def.color));p.add_child(label("STAGE %d  ·  %s"%[s,stage_def.name],21,GOLD));p.add_child(label("%s SP · %s"%[fmt(stage_def.threshold),"Erreicht" if s<=account.stage() else "Gesperrt"],17,MINT))
  if s>0:p.add_child(label("+%s Gold  +%d Rubine"%[fmt(stage_def.gold),stage_def.rubies],16))
  var cards=[]
  for c in C.CARDS:
   if c.stage==s:cards.append(c)
  if not cards.is_empty():
   var h=row(p,3)
   for c in cards.slice(0,4):
    var im=pic(C.texture(c.id),65,true);grow(im);h.add_child(im)
   p.add_child(label("Neue Karten im Beutepool · Besitz separat",13))
  if s==0:
   p.add_child(label("Zwischenbelohnungen: 50 / 100 / 150 / 200 SP",15))
 v.add_child(label("Sieg: +25 / +28 / +32 SP   ·   Niederlage: entsprechend minus. Bestwert schaltet Stages dauerhaft frei.",16))
func pass_page():
 var v=body("Saisonpass","home");v.add_child(label("Saison "+account.data.pass_season+" · Stufe %d/20"%account.pass_level(),20,MINT))
 if not account.data.pass_premium:v.add_child(btn("Premium freischalten · 399 Rubine",func():perform(func():account.buy_pass(),"Premium aktiv","Nicht genug Rubine"),true))
 for i in range(1,21):
  var n=i;var p=panel(v,GOLD if i<=account.pass_level() else Color("#537582"));p.add_child(label("STUFE %d"%i,18,GOLD))
  for premium in [false,true]:
   var pr=premium;var key=str(i)+(":p" if pr else ":f");var b=btn(("Premium" if pr else "Kostenlos")+" · "+reward_text(account.pass_reward(i,pr))+(" ✓" if key in account.data.pass_claims else ""),func():perform(func():account.claim_pass(n,pr),"Belohnung erhalten","Noch nicht verfügbar"));b.disabled=i>account.pass_level() or (pr and not account.data.pass_premium) or key in account.data.pass_claims;p.add_child(b)
func quest_page():
 var v=body("Tagesaufgaben","home")
 for task in account.tasks():
  var id=task.id;var p=panel(v);p.add_child(label(task.name,20));p.add_child(label("%d/%d · %s"%[mini(int(task.progress),task.need),task.need,reward_text(task.reward)],16,MINT));var b=btn("Abholen" if id not in account.data.daily_claims else "Erledigt",func():perform(func():account.claim_task(id),"Aufgabe abgeschlossen","Noch nicht erfüllt"));b.disabled=task.progress<task.need or id in account.data.daily_claims;p.add_child(b)
func events_page():
 var v=body("Events");v.add_child(label("Drei Duellregeln · lokal gegen KI",17,MINT))
 for event in C.EVENTS:
  var id=event.id;var p=panel(v,GOLD);p.add_child(label(event.name,23,GOLD));p.add_child(label(event.description,17));p.add_child(label("Sieg: %d Gold · %d Rubine · %d/3 Tagesbelohnungen"%[event.gold,event.rubies,mini(3,int(account.data.events.get(str(account.day())+":"+id,0)))],15,MINT));p.add_child(btn("Spielen",func():start_battle(id),true,48))
func clan_page():
 var v=body("Clans");v.add_child(label("Lokale Gilden mit KI-Mitgliedern",16,MINT))
 if account.data.clan=="":
  var p=panel(v);p.add_child(label("Clan gründen",20,GOLD));var edit=LineEdit.new();edit.placeholder_text="Name deiner Gilde";edit.max_length=24;edit.custom_minimum_size.y=42;p.add_child(edit);p.add_child(btn("Gründen",func():perform(func():account.join_clan(edit.text),"Clan gegründet","Name fehlt"),true))
  for name_value in ["Eichenwacht","Goldene Schmiede","Kristall-Legion"]:
   var n=name_value;v.add_child(btn(n+" · Beitreten",func():perform(func():account.join_clan(n),"Beigetreten","Nicht möglich")))
 else:
  var p=panel(v,GOLD);p.add_child(label(account.data.clan,26,GOLD));p.add_child(label("%d Gildenmarken"%account.currency("clan_tokens"),18,MINT));p.add_child(label("%s · Du (Anführer)\nEichen-Hüter · KI\nGlutstein · KI\nMorgenwache · KI"%account.data.name,18));p.add_child(btn("Karten spenden / anfordern",func():show_page("clan_cards")));p.add_child(btn("Clan-Kiste öffnen",func():open_chest(8),true));p.add_child(btn("Clan verlassen",func():perform(func():account.leave_clan(),"Clan verlassen","Fehler")))
func clan_cards_page():
 var v=body("Gilden-Karten","clan")
 for id in account.data.cards:
  var key=id;var p=panel(v);p.add_child(label(C.CARDS[C.card_index(id)].name,18));var h=row(p);var donate=btn("2 spenden",func():perform(func():account.donate(key),"Gespendet","Essenz fehlt / heute schon gespendet"));grow(donate);h.add_child(donate);var req=btn("3 anfordern",func():perform(func():account.request_card(key),"Erhalten","Heute bereits angefordert"));grow(req);h.add_child(req)
func inventory_page():
 var v=body("Inventar","home")
 if account.data.inventory.is_empty():v.add_child(label("Öffne Kisten, um Kosmetik und Splitter zu erhalten.",18))
 for key in account.data.inventory:
  if int(account.data.inventory[key])<=0:continue
  var parts=key.split(":");var kind=parts[0];var id=parts[1];var p=panel(v);p.add_child(label(reward_text({"kind":kind,"id":id,"amount":int(account.data.inventory[key])}),18,MINT))
  if kind in ["banner","icon"]:p.add_child(btn("Ausgerüstet" if account.data[kind]==id else "Ausrüsten",func():perform(func():account.equip(kind,id),"Ausgerüstet","Nicht verfügbar")))
  if kind in ["splitter","marke"]:p.add_child(label("Sammelmaterial",14))
func profile_page():
 var v=body("Spielerprofil","home");var p=panel(v,GOLD);p.add_child(label(account.data.name,25,GOLD));p.add_child(label("Level %d · %d XP\nSiege %d · Niederlagen %d · Remis %d\nSiegespunkte %d · Bestwert %d\nKarten %d/%d"%[account.data.level,account.data.xp,account.data.wins,account.data.losses,account.data.draws,account.data.points,account.data.peak,account.data.cards.size(),C.CARDS.size()],18))
 for kind in ["banner","icon"]:
  var id=account.data[kind];p.add_child(label(kind.capitalize()+": "+("Standard" if id=="" else C.COSMETICS[kind][int(id)]),17,MINT))
 p.add_child(btn("Inventar",func():show_page("inventory")));p.add_child(btn("Einstellungen",func():show_page("settings")))
func rank_page():
 var v=body("Rangliste","home");v.add_child(label("Lokale Vergleichsliste · KI-Gegner",16,MINT))
 var scores=[["Kristallwache",4000],["Glutkönig",2600],["Moosfaust",1250],["Steinläufer",500],["Eichenbogen",250],[account.data.name,int(account.data.points)]]
 scores.sort_custom(func(a,b):return a[1]>b[1])
 for i in range(scores.size()):
  var p=panel(v,MINT if scores[i][0]==account.data.name else Color("#487785"));p.add_child(label("%d.   %s     %s SP"%[i+1,scores[i][0],fmt(scores[i][1])],20))
func save_settings():
 var cfg=ConfigFile.new();cfg.set_value("audio","music",music_on);cfg.set_value("audio","sound",sound_on);cfg.save("user://settings.cfg")
func settings_page():
 var v=body("Einstellungen","home");var p=panel(v)
 p.add_child(btn("Musik: "+("AN" if music_on else "AUS"),func():music_on=not music_on;if_music();save_settings();show_page("settings")))
 p.add_child(btn("Soundeffekte: "+("AN" if sound_on else "AUS"),func():sound_on=not sound_on;save_settings();show_page("settings")))
 var edit=LineEdit.new();edit.text=account.data.name;edit.max_length=20;edit.custom_minimum_size.y=42;p.add_child(edit)
 p.add_child(btn("Spielernamen speichern",func():
  if not edit.text.strip_edges().is_empty():account.data.name=edit.text.strip_edges();account.save();show_page("settings");toast("Name gespeichert")
 ))
 if account.dev:p.add_child(btn("DEVELOPMENT-WERKZEUGE",func():show_page("dev"),true,58))
 p.add_child(btn("Zur Modusauswahl",func():account.save();show_mode()))
 v.add_child(label("Cube Clash v0.9.1 · Lokaler Spielstand · Ohne Echtgeld und Online-Server",15,MINT))
func if_music():
 if music_on:music.play()
 else:music.stop()
func dev_page():
 if not account.dev:show_page("settings");return
 var v=body("Development","settings");v.add_child(label("Nur dein separater Testspielstand. Alle Karten verfügbar.",17,MINT))
 for pair in [["gold",100000,"+100.000 Gold"],["rubies",1000,"+1.000 Rubine"],["essence",100,"+100 Essenz je Karte"],["points",250,"+250 Siegespunkte"],["pass_xp",500,"+5 Passstufen"],["mutation",10,"+10 Mutationskerne"],["champion_token",10,"+10 Champion-Marken"],["clan_tokens",500,"+500 Gildenmarken"]]:
  var kind=pair[0];var val=pair[1];v.add_child(btn(pair[2],func():perform(func():account.dev_change(kind,val),"Testwert hinzugefügt","Fehler")))
 v.add_child(btn("Erde-Kiste zurücksetzen",func():account.data.earth_next=0;account.save();toast("Kiste bereit")))
 v.add_child(btn("Kurze Testmatches: "+("AN" if account.data.fast else "AUS"),func():account.data.fast=not account.data.fast;account.save();show_page("dev")))
 v.add_child(btn("Test-Sieg verbuchen",func():account.finish_match(str(Time.get_ticks_usec()),3,0);show_page("dev");toast("Sieg verbucht")))
 v.add_child(btn("Test-Niederlage verbuchen",func():account.finish_match(str(Time.get_ticks_usec()),0,3);show_page("dev");toast("Niederlage verbucht")))
 v.add_child(btn("Testdeck auffüllen",func():
  var deck=account.deck()
  for c in C.CARDS:
   var slot=deck.find("")
   if slot<0:break
   if c.id not in deck:account.add_card(c.id,slot)
  show_page("dev");toast("Deck gefüllt")
 ))
 v.add_child(btn("Testspielstand zurücksetzen",func():reset_dev_dialog()))
func reset_dev_dialog():
 var d=ConfirmationDialog.new();d.title="Testspielstand löschen?";d.dialog_text="Nur Development wird zurückgesetzt.";ui.add_child(d);d.confirmed.connect(func():account.data=account.defaults();account.save();show_page("dev"));d.popup_centered(Vector2i(360,170))
func toast(t:String):
 if is_instance_valid(toast_label):toast_label.get_parent().queue_free()
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(Color("#0a2737"),MINT));p.mouse_filter=Control.MOUSE_FILTER_IGNORE;at(p,ui,Vector2(20,760),Vector2(440,50))
 toast_label=label(t,16,MINT,true);p.add_child(toast_label);toast_time=2.7
func start_battle(mode:String):
 if account.deck_ids().size()<4:toast("Mindestens 4 Karten im aktiven Deck nötig");return
 clear();page="battle";battle_mode=mode;battle=B.new(account.deck_ids(),account.data.cards,account.stage(),mode,account.dev and account.data.fast);battle_selected=-1;paused=false;settled=false;result_panel=null;backdrop()
 var hp=PanelContainer.new();hp.add_theme_stylebox_override("panel",style(Color("#0d283b"),MINT));at(hp,ui,Vector2(8,6),Vector2(464,85))
 var h=row(hp);var v=box(h,2);grow(v);battle_status=label("DUELL · KI",15,MINT,true);v.add_child(battle_status);clock=label("5:00",30,GOLD,true);v.add_child(clock);battle_score=label("0 : 0",27,LIGHT,true);battle_score.custom_minimum_size.x=65;h.add_child(battle_score);h.add_child(btn("Pause",func():toggle_pause(),false,48))
 var arena_holder=VBoxContainer.new();at(arena_holder,ui,Vector2(8,96),Vector2(464,610));make_arena(arena_holder,610,battle,false)
 var controls=PanelContainer.new();controls.add_theme_stylebox_override("panel",style(Color("#102d40"),Color("#5c93a2")));at(controls,ui,Vector2(8,710),Vector2(464,185))
 var c=box(controls,5);energy_text=label("Kampfessenz",17,MINT,true);c.add_child(energy_text);energy_bar=ProgressBar.new();energy_bar.max_value=12;energy_bar.show_percentage=false;energy_bar.custom_minimum_size.y=13;energy_bar.add_theme_stylebox_override("fill",style(Color("#4bceb3"),Color("#9affdf"),4));c.add_child(energy_bar)
 hand_bar=row(c,4);rebuild_hand()
 var h2=row(c,5);var hint=label("Karte wählen → auf das Feld tippen",13);grow(hint);h2.add_child(hint);h2.add_child(btn("Emote",func():play_emote(),false,31))
 print("CUBE_BATTLE_START ",mode)
func rebuild_hand():
 for node in hand_bar.get_children():hand_bar.remove_child(node);node.queue_free()
 hand_buttons=[]
 for i in range(battle.teams[0].hand.size()):
  var index=i;var id=battle.teams[0].hand[i];var c=C.CARDS[C.card_index(id)]
  var b=Button.new();b.text=str(c.cost)+" · "+c.short;b.icon=C.texture(id);b.expand_icon=true;b.icon_alignment=HORIZONTAL_ALIGNMENT_CENTER;b.vertical_icon_alignment=VERTICAL_ALIGNMENT_TOP;b.add_theme_font_size_override("font_size",11);b.custom_minimum_size=Vector2(0,92);b.clip_text=true;grow(b);b.add_theme_stylebox_override("normal",style(Color("#193f4e"),Color(C.RARITY_COLORS[c.rarity]),5));b.add_theme_stylebox_override("pressed",style(Color("#276f70"),MINT,5))
  b.button_down.connect(func():battle_selected=index;fx();update_hand_selection());hand_bar.add_child(b);hand_buttons.append(b)
func update_hand_selection():
 for i in range(hand_buttons.size()):
  var c=C.CARDS[C.card_index(battle.teams[0].hand[i])];hand_buttons[i].add_theme_stylebox_override("normal",style(Color("#34756b") if i==battle_selected else Color("#193f4e"),MINT if i==battle_selected else Color(C.RARITY_COLORS[c.rarity]),5))
func _input(event):
 if battle==null or paused or settled or battle_selected<0 or not is_instance_valid(battle_view):return
 if event is InputEventMouseButton and event.button_index==MOUSE_BUTTON_LEFT and not event.pressed and battle_view.get_global_rect().has_point(event.position):
  var local=event.position-battle_view.global_position;var p=arena.project(local*Vector2(sub.size)/battle_view.size);var why=battle.deploy(0,battle_selected,p)
  if why=="":fx("ui_swish");battle_selected=-1;rebuild_hand();print("CUBE_DEPLOY")
  else:toast(why)
func play_emote():
 for key in account.data.inventory:
  if key.begins_with("emote:") and int(account.data.inventory[key])>0:toast(C.COSMETICS.emote[int(key.split(":")[1])]+"!");return
 toast("Noch keine Emotes gesammelt")
func toggle_pause():
 if battle==null or settled:return
 paused=true
 var d=ConfirmationDialog.new();d.title="Kampf pausiert";d.dialog_text="Duell fortsetzen oder aufgeben?";d.ok_button_text="Fortsetzen";d.cancel_button_text="Aufgeben";ui.add_child(d);d.confirmed.connect(func():paused=false;d.queue_free());d.canceled.connect(func():paused=false;battle.surrender();d.queue_free());d.popup_centered(Vector2i(350,170))
func finish_battle():
 if settled:return
 settled=true;var a=battle.score_a;var b=battle.score_b;var r=account.finish_match(battle.test_id,a,b,battle_mode)
 var p=PanelContainer.new();p.add_theme_stylebox_override("panel",style(Color("#0a2839"),GOLD));at(p,ui,Vector2(25,210),Vector2(430,470));var v=box(p,11)
 v.add_child(label("SIEG!" if a>b else "NIEDERLAGE" if a<b else "UNENTSCHIEDEN",35,GOLD,true));v.add_child(label("%d : %d"%[a,b],40,MINT,true));v.add_child(label("%+d Siegespunkte"%r.delta,19,LIGHT,true))
 if r.new_stage:v.add_child(label("NEUE STAGE · "+C.STAGES[account.stage()].name+"\nNeue Beute freigeschaltet!",20,MINT,true))
 for item in r.rewards:v.add_child(label(reward_text(item),16,GOLD,true))
 v.add_child(btn("Zurück zum Start",func():show_page("home"),true,52));v.add_child(btn("Nochmal",func():start_battle(battle_mode),false,47));fx("chest_reward");print("CUBE_BATTLE_END ",a,":",b)
func _process(delta):
 if is_instance_valid(toast_label):
  toast_time-=delta
  if toast_time<=0:toast_label.get_parent().queue_free();toast_label=null
 if battle==null:
  if is_instance_valid(earth_label):earth_label.text="Erde-Kiste bereit" if account.chest_status(0)=="" else account.chest_status(0)
  return
 if paused or settled:return
 battle.advance(minf(delta,0.2));arena.sync()
 var sec=ceili(battle.remaining());clock.text="%d:%02d"%[int(sec/60),sec%60]
 battle_status.text="KAMPFBOOST" if battle.phase=="boost" else "TURM-DRAIN" if battle.phase=="drain" else "DUELL · KI"
 battle_score.text="%d : %d"%[battle.score(0),battle.score(1)];energy_bar.value=battle.teams[0].energy;energy_text.text="KAMPFESSENZ  %d / 12"%battle.energy(0)
 if battle.phase=="finished":finish_battle()
func _notification(what):
 if what==NOTIFICATION_APPLICATION_PAUSED and battle!=null and not settled and not paused:toggle_pause()
 if what==NOTIFICATION_WM_GO_BACK_REQUEST:
  if battle!=null:toggle_pause()
  elif account!=null:show_page("home")
