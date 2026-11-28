gamerule doDaylightCycle false
gamerule doWeatherCycle false
time set 6000
weather clear
fill -4 -60 -5 14 -55 6 air
fill -4 -61 -5 14 -61 6 minecraft:polished_andesite
setblock 0 -60 0 create:blaze_burner[blaze=kindled]{isCreative:1b}
setblock 0 -59 0 createlitho:crystal_grower[facing=south]{Inventory:{Size:6,Items:[{Slot:0,id:"createlitho:polysilicon",count:16},{Slot:1,id:"minecraft:redstone",count:8},{Slot:4,id:"createlitho:silicon_seed_crystal",count:1}]}}
setblock 0 -59 -1 create:creative_motor[facing=south]{ScrollValue:48}
setblock 3 -60 0 create:andesite_casing
setblock 3 -59 0 createlitho:contact_aligner[facing=south]{Inventory:{Size:3,Items:[{Slot:0,id:"createlitho:coated_silicon_wafer",count:16},{Slot:1,id:"createlitho:dip_photomask",count:1}]}}
setblock 3 -59 -1 create:creative_motor[facing=south]{ScrollValue:64}
setblock 6 -60 0 create:brass_casing
setblock 6 -59 0 createlitho:duv_stepper[facing=south]{Inventory:{Size:3,Items:[{Slot:0,id:"createlitho:coated_silicon_wafer",count:16},{Slot:1,id:"createlitho:memory_reticle",count:1}]}}
setblock 6 -59 -1 create:creative_motor[facing=south]{ScrollValue:64}
setblock 9 -60 0 create:industrial_iron_block
setblock 9 -59 0 createlitho:euv_scanner[facing=south]{Inventory:{Size:3,Items:[{Slot:0,id:"createlitho:coated_silicon_wafer",count:16},{Slot:1,id:"createlitho:cpu_euv_reticle",count:1}]}}
setblock 9 -59 -1 create:creative_motor[facing=south]{ScrollValue:128}
gamemode creative @a
