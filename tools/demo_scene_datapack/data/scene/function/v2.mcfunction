fill 18 -60 -5 38 -54 8 air
fill 18 -61 -5 38 -61 8 minecraft:polished_andesite
setblock 20 -60 0 create:brass_casing
setblock 20 -59 0 createlitho:sputter_chamber[facing=south]{Inventory:{Size:3,Items:[{Slot:0,id:"createlitho:oxidized_silicon_wafer",count:16},{Slot:1,id:"createlitho:magnetic_alloy_target",count:1}]}}
setblock 20 -59 -1 create:creative_motor[facing=south]{ScrollValue:64}
setblock 20 -57 0 createlitho:fan_filter_unit{Filter:{id:"createlitho:hepa_filter",count:1}}
setblock 20 -56 0 create:creative_motor[facing=down]{ScrollValue:32}
setblock 23 -60 0 create:brass_casing
setblock 23 -59 0 createlitho:duv_stepper[facing=south]{Inventory:{Size:3,Items:[{Slot:0,id:"createlitho:coated_silicon_wafer",count:16},{Slot:1,id:"createlitho:memory_reticle",count:1}]}}
setblock 23 -59 -1 create:creative_motor[facing=south]{ScrollValue:64}
setblock 23 -57 0 createlitho:fan_filter_unit{Filter:{id:"createlitho:ulpa_filter",count:1}}
setblock 23 -56 0 create:creative_motor[facing=down]{ScrollValue:32}
setblock 26 -60 0 createlitho:soldering_station[facing=south]
setblock 31 -60 0 create:creative_motor[facing=west]{ScrollValue:-64}
setblock 30 -60 0 create:encased_fan[facing=west]
setblock 29 -60 0 createlitho:filter_screen
summon minecraft:armor_stand 33.5 -60 0.5 {Rotation:[0f,0f],ShowArms:1b,ArmorItems:[{},{},{id:"createlitho:lab_coat",count:1},{id:"createlitho:lab_goggles",count:1}]}
summon minecraft:armor_stand 35.5 -60 0.5 {Rotation:[0f,0f],ShowArms:1b,ArmorItems:[{},{},{id:"createlitho:lab_coat",count:1,components:{"minecraft:dyed_color":{rgb:8439295}}},{id:"createlitho:heart_glasses",count:1}]}
gamemode creative @a
