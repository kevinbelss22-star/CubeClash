extends SceneTree
const C=preload("res://scripts/catalog.gd")
const A=preload("res://scripts/account.gd")
const B=preload("res://scripts/battle.gd")
var failures=0
func check(condition:bool,what:String):
 if not condition:failures+=1;printerr("FAIL: ",what)
 else:print("PASS: ",what)
func _initialize():
 call_deferred("run")
func run():
 var a=A.new(false,true);var d=A.new(true,true)
 check(a.data.cards.size()==8 and a.currency("gold")==10000 and a.currency("rubies")==250,"starter")
 check(d.data.cards.size()==19 and a.data.cards.size()==8,"dev isolation")
 check(a.deck_ids().size()==8 and a.data.decks.size()==5,"decks")
 check(not a.upgrade("rekrut"),"upgrade validation")
 a.grant({"kind":"card","id":"rekrut","amount":2});check(a.upgrade("rekrut") and a.leveled("rekrut")==2,"upgrade")
 var avg=a.average();a.remove_card("hammer");check(a.average()<avg,"dynamic essence")
 check(a.add_card("hammer",3),"deck slot")
 check(a.open_chest(0) and not a.data.pending.is_empty(),"earth chest")
 a.collect_chest();check(not a.open_chest(0),"3 hour cooldown")
 for i in range(C.CHESTS.size()):
  var loot=C.loot(i,7,d.rng);var keys={}
  for item in loot:keys[item.kind+":"+item.id]=true
  check(loot.size()>=C.CHESTS[i].min and loot.size()<=C.CHESTS[i].max and keys.size()==loot.size(),"loot "+str(i))
 var offer=a.offers()[0];check(a.buy_offer(offer.id) and not a.buy_offer(offer.id),"shop purchase")
 check(a.join_clan("Test") and a.request_card("rekrut") and a.donate("rekrut"),"clan")
 check(d.dev_change("points",250) and d.stage()==1 and a.stage()==0,"stage separation")
 check(d.dev_change("pass_xp",500) and d.buy_pass() and d.claim_pass(5,true) and not d.claim_pass(5,true),"pass")
 var sim=B.new(a.deck_ids(),a.data.cards,0,"ranked",false,123,false)
 check(sim.teams[0].interval==a.average(),"battle interval")
 check(sim.deploy(0,0,Vector2(3,14))=="" and sim.deploys==1,"card cast")
 check(sim.teams[0].energy<=12,"energy")
 var idle=B.new(a.deck_ids(),a.data.cards,0,"ranked",false,123,false)
 idle.advance(300.0);check(idle.phase=="boost","5 minute round")
 idle.advance(180.0);check(idle.phase=="drain","3 minute boost")
 idle.advance(30.0);check(idle.phase=="finished" and idle.winner==2,"drain tie")
 var bot=B.new(a.deck_ids(),a.data.cards,0,"ranked",true,123,true)
 bot.advance(60);check(bot.enemy_deploys>0 and bot.phase=="finished","AI full match")
 var scene=load("res://main.tscn").instantiate();root.add_child(scene)
 await process_frame
 scene.select_mode(true);scene.account=d
 for page in ["home","cards","shop","road","pass","quests","clan","events","inventory","profile","rank","settings","dev"]:
  scene.show_page(page);await process_frame
 scene.card_tab="collection";scene.show_page("cards");await process_frame
 scene.card_id="rekrut";scene.card_info=true;scene.show_page("card");await process_frame
 scene.start_battle("ranked");await process_frame
 scene.battle.deploy(0,1,Vector2(3,14));scene.battle.advance(4.0);scene.arena.sync()
 await process_frame
 scene.battle.surrender();scene.finish_battle();await process_frame
 print("UI smoke complete")
 scene.queue_free();await process_frame
 print("RESULT ",failures)
 quit(failures)
