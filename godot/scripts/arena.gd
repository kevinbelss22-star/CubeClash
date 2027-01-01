extends Node3D
class_name CubeArena
const C=preload("res://scripts/catalog.gd")
const UNIT_MESH=preload("res://scripts/cube_mesh.tres")
var camera:Camera3D
var sim
var stage_id=0
var is_preview=false
var objects={}
var mat_cache={}
var rng=RandomNumberGenerator.new()
var cursor:Node3D
var fx_nodes={}
var root:Node3D
func _init(battle=null,stage_index=0,preview=false):
 sim=battle;stage_id=stage_index;is_preview=preview
func _ready():
 rng.seed=180+stage_id
 var environment=Environment.new();environment.background_mode=Environment.BG_COLOR;environment.background_color=Color("#142d42");environment.ambient_light_source=Environment.AMBIENT_SOURCE_COLOR;environment.ambient_light_color=Color("#d4e5e3");environment.ambient_light_energy=0.72
 var env=WorldEnvironment.new();env.environment=environment;add_child(env)
 var sun=DirectionalLight3D.new();sun.rotation_degrees=Vector3(-55,-35,0);sun.light_color=Color("#ffefd2");sun.light_energy=1.25;sun.shadow_enabled=true;sun.directional_shadow_max_distance=36;add_child(sun)
 camera=Camera3D.new();camera.projection=Camera3D.PROJECTION_ORTHOGONAL;camera.size=20.0 if not is_preview else 24.0;camera.far=100
 add_child(camera)
 camera.position=Vector3(0,25,17) if not is_preview else Vector3(15,20,19)
 camera.look_at(Vector3(0,0,0));camera.current=true
 root=Node3D.new();add_child(root)
 build_board()
 cursor=Node3D.new();add_child(cursor);cursor.visible=false
 cube(cursor,Vector3(0,0.06,0),Vector3(1.1,0.055,1.1),Color("#8affcb"))
 if is_preview:
  # Display physical miniature towers and a floating island.
  for team in range(2):
   for j in range(3):
    var position=Vector2(3 if j==0 else 9 if j==1 else 6,15.5 if team==0 else 4.5)
    if j==2:position.y=18.3 if team==0 else 1.7
    var a={"team":team,"tower":j,"pos":position,"hp":2200,"max_hp":2200,"key":team*3+j}
    var model=tower_model(a);root.add_child(model);model.position=world(position)
 else:sync()
func mat(color_value:Color)->StandardMaterial3D:
 var k=color_value.to_html()
 if mat_cache.has(k):return mat_cache[k]
 var m=StandardMaterial3D.new();m.albedo_color=color_value;m.roughness=0.95;m.metallic=0.0
 mat_cache[k]=m;return m
func cube(parent:Node3D,pos:Vector3,size_value:Vector3,color_value:Color)->MeshInstance3D:
 var mesh=MeshInstance3D.new();mesh.mesh=UNIT_MESH;mesh.material_override=mat(color_value);mesh.position=pos;mesh.scale=size_value
 parent.add_child(mesh);return mesh
func world(p:Vector2)->Vector3:return Vector3(p.x-6,0,p.y-10)
func batch_tiles():
 var colors=[Color(C.STAGES[stage_id].color).darkened(0.13),Color(C.STAGES[stage_id].color).lightened(0.02),Color(C.STAGES[stage_id].color).darkened(0.04)]
 var ground_colors=[Color("#b79a69"),Color("#c4ab76"),Color("#a98f64")]
 var groups=[[],[],[],[],[],[]]
 for z in range(20):
  if z in [9,10]:continue
  for x in range(12):
   var path_tile=x in [2,3,8,9] or z in [0,1,18,19]
   var index=rng.randi_range(0,2)+(3 if path_tile else 0)
   groups[index].append(Vector3(x-5.5,-0.16,z-9.5))
 for i in range(6):
  var multi=MultiMesh.new();multi.transform_format=MultiMesh.TRANSFORM_3D;multi.mesh=UNIT_MESH;multi.instance_count=groups[i].size()
  for j in range(groups[i].size()):multi.set_instance_transform(j,Transform3D(Basis.from_scale(Vector3(0.985,0.25,0.985)),groups[i][j]))
  var inst=MultiMeshInstance3D.new();inst.multimesh=multi;inst.material_override=mat(colors[i] if i<3 else ground_colors[i-3]);root.add_child(inst)
func build_board():
 cube(root,Vector3(0,-0.85,0),Vector3(12.8,1.2,20.8),Color("#4f6467"))
 cube(root,Vector3(0,-0.5,0),Vector3(12.2,0.5,20.2),Color("#735b43"))
 batch_tiles()
 cube(root,Vector3(0,-0.17,0),Vector3(12.1,0.09,2.05),Color("#228da4"))
 for i in range(14):
  var xx=-5.7+i*0.86
  cube(root,Vector3(xx,-0.1,rng.randf_range(-0.7,0.7)),Vector3(0.5,0.03,0.07),Color("#68d1d1"))
 for xx in [-3.0,3.0]:
  for z in range(7):
   cube(root,Vector3(xx,0.05,-1.05+z*0.35),Vector3(1.75,0.22,0.32),Color("#b68853") if z%2 else Color("#cfa775"))
  for side in [-1,1]:
   for z in [-1.0,0.95]:
    cube(root,Vector3(xx+side*0.95,0.25,z),Vector3(0.22,0.6,0.22),Color("#656c72"))
   cube(root,Vector3(xx+side*0.96,0.29,0),Vector3(0.11,0.1,2.2),Color("#a7ad9c"))
 for z in [-8.7,-6.0,-3.3,3.3,6.0,8.7]:
  for side in [-1,1]:
   var pos=Vector3(side*6.28,0,z)
   var tree=Node3D.new();root.add_child(tree);tree.position=pos
   cube(tree,Vector3(0,0.55,0),Vector3(0.26,1.1,0.26),Color("#745038"))
   var leaf=Color(C.STAGES[stage_id].color).darkened(0.12)
   cube(tree,Vector3(0,1.08,0),Vector3(0.83,0.68,0.82),leaf)
   cube(tree,Vector3(0.13,1.55,-0.11),Vector3(0.58,0.45,0.57),leaf.lightened(0.12))
   cube(tree,Vector3(-0.33,1.19,0.15),Vector3(0.57,0.52,0.57),leaf.darkened(0.12))
 for side in [-1,1]:
  cube(root,Vector3(side*6.2,0.09,0),Vector3(0.17,0.25,20.2),Color("#89948b"))
 for pos in [Vector3(-5.3,0.13,-8.6),Vector3(5.3,0.13,8.6),Vector3(5.4,0.13,-8.6),Vector3(-5.4,0.13,8.6)]:
  cube(root,pos,Vector3(0.40,0.32,0.40),Color("#bca982"))
func team_color(team:int)->Color:return Color("#32aeca") if team==0 else Color("#d65b54")
func tower_model(a:Dictionary)->Node3D:
 var n=Node3D.new();var team=team_color(a.team);var core=a.tower==2
 var s=1.32 if core else 1.0
 cube(n,Vector3(0,0.12,0),Vector3(1.9*s,0.24,1.75*s),Color("#586366"))
 cube(n,Vector3(0,0.4,0),Vector3(1.55*s,0.45,1.4*s),Color("#8a979a"))
 cube(n,Vector3(0,1.1*s,0),Vector3(1.19*s,1.55*s,1.13*s),Color("#9a9d92"))
 for x in [-1,1]:
  for z in [-1,1]:cube(n,Vector3(x*0.51*s,0.92*s,z*0.49*s),Vector3(0.24*s,1.36*s,0.24*s),Color("#6b777b"))
 cube(n,Vector3(0,1.9*s,0),Vector3(1.48*s,0.24,1.42*s),Color("#555d62"))
 for x in [-1,1]:
  for z in [-1,1]:cube(n,Vector3(x*0.55*s,2.12*s,z*0.52*s),Vector3(0.32*s,0.44,0.32*s),team.darkened(0.15))
 cube(n,Vector3(0,2.02*s,0),Vector3(0.96*s,0.26,0.96*s),Color("#a5aa9a"))
 cube(n,Vector3(0,2.30*s,0),Vector3(0.69*s,0.64*s,0.69*s),team)
 var crystal=cube(n,Vector3(0,2.79*s,0),Vector3(0.4*s,0.64*s,0.4*s),team.lightened(0.45));crystal.rotation_degrees.y=45
 cube(n,Vector3(0,1.03*s,0.58*s),Vector3(0.61*s,0.82*s,0.06),team)
 cube(n,Vector3(0,0.73*s,0.62*s),Vector3(0.18*s,0.19*s,0.05),Color("#f5cb70"))
 if not is_preview:add_hp(n,a,2.95*s)
 return n
func add_hp(parent:Node3D,a:Dictionary,y:float):
 var label=Label3D.new();label.name="HP";label.position=Vector3(0,y,0.05);label.billboard=BaseMaterial3D.BILLBOARD_ENABLED;label.font_size=42 if a.tower>=0 else 24;label.pixel_size=0.012 if a.tower>=0 else 0.009;label.outline_size=9;label.modulate=team_color(a.team).lightened(0.55);label.text=str(ceili(a.hp));parent.add_child(label)
func unit_model(a:Dictionary)->Node3D:
 var n=Node3D.new();var c=C.CARDS[C.card_index(a.id)];var t=team_color(a.team);var skin=Color("#e2af7b");var wood=Color("#93613c")
 if c.kind=="building":
  cube(n,Vector3(0,0.14,0),Vector3(1.0,0.28,1.0),Color("#777d7e"))
  cube(n,Vector3(0,0.6,0),Vector3(0.65,0.84,0.63),wood)
  cube(n,Vector3(0,1.08,0),Vector3(0.99,0.26,0.99),t)
  cube(n,Vector3(0,1.29,-0.18),Vector3(0.24,0.24,0.8),Color("#bcbaaa"))
  add_hp(n,a,1.6);return n
 if c.kind=="flight":
  cube(n,Vector3(0,0.74,0),Vector3(0.5,0.42,0.62),wood)
  for side in [-1,1]:
   var wing=cube(n,Vector3(side*0.47,1.03,0),Vector3(0.82,0.13,0.68),t);wing.rotation_degrees.z=side*16
  cube(n,Vector3(0,0.78,-0.31),Vector3(0.2,0.18,0.25),Color("#ffe3a3"))
  if a.id=="drohnen":
   cube(n,Vector3(0,1.04,0),Vector3(1.37,0.075,0.15),Color("#c9a56d"))
   cube(n,Vector3(0,1.04,0),Vector3(0.15,0.075,1.12),Color("#c9a56d"))
  add_hp(n,a,1.47);return n
 var tank=c.kind=="tank";var size_value=1.25 if tank else 0.82
 var outfit=Color("#86918a") if tank else t
 if c.kind=="heal":outfit=Color("#92b98f")
 if a.id=="daemmerjaeger":outfit=Color("#7857a1")
 if a.mutation:outfit=outfit.lightened(0.22)
 var body=Node3D.new();body.name="Body";n.add_child(body)
 for side in [-1,1]:
  var leg=Node3D.new();leg.name="L"+str(side);body.add_child(leg);leg.position=Vector3(side*0.19*size_value,0.47*size_value,0)
  cube(leg,Vector3(0,-0.22*size_value,0),Vector3(0.3,0.44,0.34)*size_value,Color("#4b5559"))
  var arm=Node3D.new();arm.name="A"+str(side);body.add_child(arm);arm.position=Vector3(side*0.44*size_value,0.91*size_value,0)
  cube(arm,Vector3(0,-0.2*size_value,0),Vector3(0.28,0.49,0.34)*size_value,outfit.darkened(0.10))
  if side==1:
   if c.kind=="ranged":
    cube(arm,Vector3(0,-0.22,-0.24),Vector3(0.2,0.15,0.73)*size_value,wood)
   elif c.kind=="heal":cube(arm,Vector3(0,-0.27,-0.23),Vector3(0.28,0.32,0.28)*size_value,Color("#aaffc4"))
   else:cube(arm,Vector3(0,-0.15,-0.28),Vector3(0.17 if not tank else 0.35,0.16,0.8)*size_value,Color("#d9c086"))
 cube(body,Vector3(0,0.75*size_value,0),Vector3(0.71,0.62,0.53)*size_value,outfit)
 cube(body,Vector3(0,1.22*size_value,0),Vector3(0.64,0.55,0.58)*size_value,outfit.lightened(0.16) if tank else skin)
 cube(body,Vector3(0,1.48*size_value,0.02),Vector3(0.7,0.17,0.68)*size_value,wood.darkened(0.15) if not tank else outfit.darkened(0.25))
 for side in [-1,1]:cube(body,Vector3(side*0.13*size_value,1.26*size_value,-0.30*size_value),Vector3(0.1,0.1,0.05)*size_value,Color("#172737") if not tank else Color("#c9fadb"))
 cube(body,Vector3(0,0.84*size_value,-0.28*size_value),Vector3(0.14,0.21,0.05)*size_value,t.lightened(0.3))
 add_hp(n,a,1.70*size_value);return n
func sync():
 if sim==null:return
 var live={}
 for a in sim.towers+sim.units:
  var key=a.key;live[key]=true
  if not objects.has(key):
   var n=tower_model(a) if a.tower>=0 else unit_model(a)
   root.add_child(n);objects[key]=n
  var model=objects[key]
  model.position=world(a.pos)
  if a.hp<=0:
   model.visible=false
   continue
  model.visible=true
  if model.has_node("HP"):model.get_node("HP").text=str(ceili(a.hp))
  if a.tower<0:
   if model.has_node("Body"):
    var b=model.get_node("Body");b.rotation.y=atan2(-a.heading.x,-a.heading.y)
    var moving=a.cooldown<=0
    var wave=sin(sim.elapsed*13.0+a.key)*0.40 if moving else 0.0
    b.get_node("L-1").rotation.x=wave;b.get_node("L1").rotation.x=-wave
    b.get_node("A-1").rotation.x=-wave;b.get_node("A1").rotation.x=-0.65 if a.cooldown>0.28 else wave
   if sim.air(a):model.position.y=0.45+sin(sim.elapsed*4.0+a.key)*0.12
 for key in objects.keys():
  if not live.has(key):objects[key].queue_free();objects.erase(key)
 var live_fx={}
 for effect in sim.effects:
  var key=effect.key;live_fx[key]=true
  if not fx_nodes.has(key):
   var n=Node3D.new();root.add_child(n);fx_nodes[key]=n
   cube(n,Vector3.ZERO,Vector3(0.17,0.17,0.17) if effect.kind=="shot" else Vector3(1,0.045,1),team_color(effect.team).lightened(0.45) if effect.kind!="heal" else Color("#90ffc2"))
  var n=fx_nodes[key];var t=clampf(effect.age/effect.life,0,1)
  if effect.kind=="shot":
   var p=effect.pos.lerp(effect.target,t);n.position=world(p)+Vector3(0,1.0+sin(t*PI)*0.45,0)
  else:
   n.position=world(effect.target)+Vector3(0,0.10+t*0.16,0);n.scale=Vector3.ONE*(effect.radius*(0.7+t))
 for key in fx_nodes.keys():
  if not live_fx.has(key):fx_nodes[key].queue_free();fx_nodes.erase(key)
func project(pos:Vector2)->Vector2:
 if camera==null:return Vector2(-1,-1)
 var from=camera.project_ray_origin(pos);var dir=camera.project_ray_normal(pos)
 if absf(dir.y)<0.001:return Vector2(-1,-1)
 var hit=from+dir*(-from.y/dir.y);return Vector2(hit.x+6,hit.z+10)
func show_cursor(p:Vector2,visible_value:bool):
 if cursor==null:return
 cursor.visible=visible_value;cursor.position=world(p)
