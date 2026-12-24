// Ore Excavation is the one ore source that never runs out.
// Every vein on Earth, in the Nether, on the Moon and on Mars is infinite (defaultInfinite = true in
// createoreexcavation-server.toml; the space veins in 09_space_age.js say so themselves).
// Rate: progress grows by rotation speed / 30 each tick, cut to a whole number. At 256 RPM that is 8 a tick,
// so 576 ticks give one cycle every 72 game ticks: 1000 cycles, about 1000 ores an hour. At 128 RPM half.
// Diamond, emerald and hardened diamond take ten times as long (100 an hour); the netherite vein keeps its own time.
// Other infinite ore sources are closed: ore drops of farmable mobs (kubejs/data/*/loot_table/entities),
// ore trades (Andesite Fixes, Trades.java) and the ore stone of the Dreams and Desires stone generator (tags below).

ServerEvents.tags('block', event => {
  event.removeAll('dndesires:ore_generator')
  event.removeAll('dndesires:artificial_ore_generator')
})

ServerEvents.recipes(event => {
  event.remove({ type: 'createoreexcavation:drilling', mod: 'createoreexcavation' })
  event.remove({ type: 'createoreexcavation:drilling', mod: 'create_ore_excavation_plus' })
  event.custom({"output": [{"id": "createoreexcavation:raw_diamond"},{"id": "minecraft:diamond","chance": 0.1}],"ticks": 5760,"stress": 1024,"fluid": {"ingredient": {"fluid": "minecraft:lava"},"amount": 500},"veinId": "createoreexcavation:ore_vein_type/hardened_diamond","drill": {"tag": "create_ore_excavation_plus:powerfull_drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/hardened_diamond')
  event.custom({"output": [{"id": "create_ore_excavation_plus:raw_lapis_lazuli"}],"ticks": 576,"stress": 256,"veinId": "create_ore_excavation_plus:ore_vein_type/raw_lapis_lazuli_vein","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/raw_lapis_lazuli')
  event.custom({"output": [{"id": "create_ore_excavation_plus:raw_netherite_scrap","chance": 0.2},{"id": "minecraft:gold_nugget","chance": 0.8},{"id": "minecraft:netherrack","chance": 0.8},{"id": "minecraft:magma_block","chance": 0.5}],"ticks": 4000,"stress": 2048,"fluid": {"ingredient": {"fluid": "minecraft:lava"},"amount": 1000},"veinId": "create_ore_excavation_plus:ore_vein_type/raw_netherite_scrap_vein","drill": {"item": "create_ore_excavation_plus:ultimate_drill"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/raw_netherite_scrap')
  event.custom({"output": [{"id": "minecraft:coal"}],"ticks": 576,"stress": 256,"veinId": "createoreexcavation:ore_vein_type/coal","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/coal')
  event.custom({"output": [{"id": "minecraft:raw_copper"}],"ticks": 576,"stress": 256,"veinId": "createoreexcavation:ore_vein_type/copper","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/copper')
  event.custom({"output": [{"id": "createoreexcavation:raw_diamond"}],"ticks": 5760,"stress": 512,"veinId": "createoreexcavation:ore_vein_type/diamond","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/diamond')
  event.custom({"output": [{"id": "createoreexcavation:raw_emerald"}],"ticks": 5760,"stress": 512,"veinId": "createoreexcavation:ore_vein_type/emerald","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/emerald')
  event.custom({"output": [{"id": "minecraft:glowstone_dust"}],"ticks": 576,"stress": 256,"veinId": "createoreexcavation:ore_vein_type/glowstone","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/glowstone')
  event.custom({"output": [{"id": "minecraft:raw_gold"}],"ticks": 576,"stress": 192,"veinId": "createoreexcavation:ore_vein_type/gold","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/gold')
  event.custom({"output": [{"id": "minecraft:raw_iron"}],"ticks": 576,"stress": 256,"veinId": "createoreexcavation:ore_vein_type/iron","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/iron')
  event.custom({"output": [{"id": "minecraft:gold_nugget","count": 3},{"id": "minecraft:gold_nugget","chance": 0.5}],"ticks": 576,"stress": 192,"veinId": "createoreexcavation:ore_vein_type/nether_gold","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/nether_gold')
  event.custom({"output": [{"id": "minecraft:quartz"}],"ticks": 576,"stress": 512,"veinId": "createoreexcavation:ore_vein_type/quartz","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/quartz')
  event.custom({"output": [{"id": "createoreexcavation:raw_redstone"}],"ticks": 576,"stress": 256,"veinId": "createoreexcavation:ore_vein_type/redstone","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/redstone')
  event.custom({"output": [{"id": "create:raw_zinc"}],"ticks": 576,"stress": 256,"veinId": "createoreexcavation:ore_vein_type/zinc","drill": {"tag": "createoreexcavation:drills"},"priority": 0,"type": "createoreexcavation:drilling"}).id('kubejs:excavation/zinc')
})
