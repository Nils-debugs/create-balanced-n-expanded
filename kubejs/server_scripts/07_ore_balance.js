// ORE BALANCE: no infinite ore from renewable inputs, and no overpowered mining tools.
// Ores come from: mining (worldgen ore + worldgen Create ore stones) and Create Ore Excavation, the one source that never runs
// out (14_excavation.js). Every id below is checked against the jars.
//
// REMOVED (whole recipe; every output was ore/metal/gem):
//   create:splashing/soul_sand                      soul sand (haunted sand) -> quartz + gold nugget
//   create:crushing/diorite, diorite_recycling      diorite -> quartz
//   create:filling/redstone                         cinder flour (netherrack) + strength potion -> redstone
//   create_ultimate_factory:mixing_redstone         netherrack + flint + lava -> redstone
//   create_ultimate_factory:crushing_limestone (+ compat/tfmg_crushing_limestone)
//                                                   limestone (lava+honey / cobble generator) -> quartz + lapis
//   create_ultimate_factory:compacting_coalblock    9 coal blocks + lava -> diamond (coal is renewable: haunting_charcoal)
//   create_ultimate_factory:crushing_netherite      nether bricks (smelted netherrack) -> netherite scrap
//   dndesires:hydraulic_compacting/{crimsite,ochrum,veridium,asurine}_gen   renewable Create ore stones
//   dndesires:seething/lapis_lazuli_shard_from_calcite   calcite (compacting_calcite = gravel + bone meal) -> lapis
//   dndesires:seething/diamond_shard_from_coal_block     coal block -> diamond shard
//   createpropulsion:crushing/scorchia              scorchia (scoria cobble generator / lava + black sand) -> platinum
//   createmetallurgy:entity_melting/{iron_golem,piglin,piglin_brute,zombified_piglin}   mob farms -> molten iron/gold
//   create_sa:quartz_gem_crushing                   quartz -> experience nuggets (quartz is endless from excavation)
// STRIPPED (re-added without the ore outputs):
//   create:splashing/gravel           -> kubejs:ore_balance/washing_gravel     (flint 25% only)
//   create:splashing/red_sand         -> kubejs:ore_balance/washing_red_sand   (dead bush 5% only)
//   create:crushing/tuff (+_recycling, createaddition override with electrum) -> kubejs:ore_balance/crushing_tuff(_recycling) (flint 25%)
//   create:crushing/prismarine_crystals (guardian drop) -> kubejs:ore_balance/crushing_prismarine_crystals (glowstone only)
// NERFED (ore in, more ore out):
//   kaleidoscope_cookery:millstone/raw_{iron,gold}_from_(deepslate_)?{iron,gold}_ore  3 raw -> 2 raw (Create crushing gives 1.75)
// NOT A RECIPE (handled elsewhere):
//   kubejs/data/minecraft/loot_table/entities/iron_golem.json       iron golem drops poppies only (no iron ingots)
//   kubejs/data/minecraft/loot_table/entities/zombified_piglin.json zombified piglin drops rotten flesh only (no gold)
//   config/dndesires-server.toml  in-world milkshake stone generator: ore stone chance 25 -> 1 on bedrock (minimum the
//                                 config allows), 5 -> 0 on artificial bedrock
// KEPT ON PURPOSE: crushing of worldgen ore stones (crimsite/ochrum/veridium/asurine are not renewable here),
//   createoreexcavation:* drilling (the one endless source), ore -> raw/crushed doubling, gilded blackstone, BOP brimstone
//   (worldgen only), create_ultimate_factory:haunting_charcoal (coal is not an ore here; only its diamond routes go).
//
// TOOLS: dndesires:handheld_drill (vein + bore mining, backtank = no durability) and create_sa:portable_drill
//   (+ create_sa:brass_drill_head, its only use; speed 20, 3x3/chunk enchants) are removed here and blacklisted in
//   config/item_obliterator.json5. Ironworks hammers (3x3) stay, slowed in startup_scripts/tools.js.

ServerEvents.recipes(event => {
  ;[
    'create:splashing/soul_sand',
    'create:crushing/diorite', 'create:crushing/diorite_recycling',
    'create:filling/redstone',
    'create_ultimate_factory:mixing_redstone',
    'create_ultimate_factory:crushing_limestone', 'create_ultimate_factory:compat/tfmg_crushing_limestone',
    'create_ultimate_factory:compacting_coalblock', 'create_ultimate_factory:crushing_netherite',
    'dndesires:hydraulic_compacting/crimsite_gen', 'dndesires:hydraulic_compacting/ochrum_gen',
    'dndesires:hydraulic_compacting/veridium_gen', 'dndesires:hydraulic_compacting/asurine_gen',
    'dndesires:seething/lapis_lazuli_shard_from_calcite', 'dndesires:seething/diamond_shard_from_coal_block',
    'createpropulsion:crushing/scorchia',
    'createmetallurgy:entity_melting/iron_golem', 'createmetallurgy:entity_melting/piglin',
    'createmetallurgy:entity_melting/piglin_brute', 'createmetallurgy:entity_melting/zombified_piglin',
    'create_sa:quartz_gem_crushing',
    // stripped below
    'create:splashing/gravel', 'create:splashing/red_sand',
    'create:crushing/tuff', 'create:crushing/tuff_recycling', 'create:crushing/prismarine_crystals',
    // OP tools
    'dndesires:crafting/handheld_drill', 'create_sa:portable_drill_recipe', 'create_sa:brass_drill_head_recipe'
  ].forEach(id => event.remove({ id: id }))

  // ---- stripped re-adds (Create 6.0.10 JSON, copied from the shipped files minus the ore outputs) ----
  event.custom({ type: 'create:splashing', ingredients: [{ item: 'minecraft:gravel' }],
    results: [{ id: 'minecraft:flint', chance: 0.25 }] }).id('kubejs:ore_balance/washing_gravel')
  event.custom({ type: 'create:splashing', ingredients: [{ item: 'minecraft:red_sand' }],
    results: [{ id: 'minecraft:dead_bush', chance: 0.05 }] }).id('kubejs:ore_balance/washing_red_sand')
  event.custom({ type: 'create:crushing', ingredients: [{ item: 'minecraft:tuff' }], processing_time: 350,
    results: [{ id: 'minecraft:flint', chance: 0.25 }] }).id('kubejs:ore_balance/crushing_tuff')
  event.custom({ type: 'create:crushing', ingredients: [{ tag: 'create:stone_types/tuff' }], processing_time: 350,
    results: [{ id: 'minecraft:flint', chance: 0.25 }] }).id('kubejs:ore_balance/crushing_tuff_recycling')
  event.custom({ type: 'create:crushing', ingredients: [{ item: 'minecraft:prismarine_crystals' }], processing_time: 150,
    results: [{ id: 'minecraft:glowstone_dust', count: 2, chance: 0.1 }] }).id('kubejs:ore_balance/crushing_prismarine_crystals')

  // ---- Kaleidoscope millstone: ore blocks gave 3 raw iron/gold (silk-touch tripling) -> 2 ----
  ;['iron', 'gold'].forEach(m => {
    ;[m + '_ore', 'deepslate_' + m + '_ore'].forEach(ore => {
      event.remove({ id: 'kaleidoscope_cookery:millstone/raw_' + m + '_from_' + ore })
      event.custom({ type: 'kaleidoscope_cookery:millstone', ingredient: { item: 'minecraft:' + ore },
        result: { count: 2, id: 'minecraft:raw_' + m } }).id('kubejs:ore_balance/millstone_raw_' + m + '_from_' + ore)
    })
  })
})
