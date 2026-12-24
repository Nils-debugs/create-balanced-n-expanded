// AGE 7 - SPACE (Create Cosmonautics + Deep Air + Rocketnautics addon/Mars)
// Ore rule: the veins of the Andesite Veins mod run out, Ore Excavation drills never do (14_excavation.js). The drill veins below
// only lie under the Moon and Mars (#kubejs:space_biomes), desh only under Mars (#kubejs:mars_biomes).

const LUNAR = ['lunar_highlands', 'lunar_maria', 'lunar_aged_chasm', 'lunar_aged_spikes',
  'lunar_basalt_chasm', 'lunar_basalt_spikes', 'lunar_megaregolith']
const MARS = ['mars_frostlands', 'mars_plains', 'mars_underground_caves']

ServerEvents.tags('worldgen/biome', event => {
  LUNAR.forEach(b => event.add('kubejs:space_biomes', 'rocketnautics:' + b))
  MARS.forEach(b => {
    event.add('kubejs:space_biomes', 'rocketnautics_addon:' + b)
    event.add('kubejs:mars_biomes', 'rocketnautics_addon:' + b)
  })
})

ServerEvents.recipes(event => {
  // ---------- getting off Earth needs the Petrochemical age ----------
  // rocket + booster thrusters: iron parts -> TFMG heavy plate + steel mechanism. Written out, because replaceInput does not reach
  // mechanical crafting.
  const thruster = (name, pattern) => {
    event.remove({ id: 'rocketnautics:mechanical_crafting/' + name })
    event.custom({ type: 'create:mechanical_crafting', accept_mirrored: false, category: 'misc', show_notification: false, pattern: pattern,
      key: { A: { item: 'tfmg:heavy_plate' }, B: { item: 'tfmg:steel_mechanism' }, C: { tag: 'c:plates/titanium' }, D: { tag: 'c:plates/obsidian' },
        E: { item: 'rocketnautics:titanium_nozzle' }, F: { tag: 'c:ingots/titanium' } },
      result: { id: 'rocketnautics:' + name, count: 1 } }).id('kubejs:space/' + name)
  }
  thruster('rocket_thruster', ['ABA', ' C ', 'DED', 'DFD'])
  thruster('booster_thruster', ['ABA', 'DCD', 'DFD', 'DED'])
  event.replaceInput({ id: 'rocketnautics:crafting/mechanisms/rcs_thruster' }, 'create:andesite_alloy', 'tfmg:steel_mechanism')
  // titanium: a furnace or a fan cannot refine it. It takes a superheated mixer and TFMG coal coke, so it waits for Age 6.
  ;['ore', 'raw_ore', 'crushed'].forEach(from => {
    event.remove({ id: 'rocketnautics:smelting/titanium_ingot_from_' + from })
    event.remove({ id: 'rocketnautics:blasting/titanium_ingot_from_' + from })
  })
  event.remove({ id: 'rocketnautics:splashing/crushed_raw_titanium' })
  ;['raw_titanium', 'crushed_raw_titanium'].forEach(from => {
    event.custom({ type: 'create:mixing', heat_requirement: 'superheated',
      ingredients: [{ item: 'rocketnautics:' + from }, { item: 'rocketnautics:' + from }, { item: 'tfmg:coal_coke' }],
      results: [{ id: 'rocketnautics:titanium_ingot', count: 2 }] }).id('kubejs:space/titanium_ingot_from_' + from)
  })
  // titanium alloy: superheated, needs TFMG lithium
  event.remove({ id: 'rocketnautics:mixing/titanium_alloy' })
  event.custom({ type: 'create:mixing', heat_requirement: 'superheated',
    ingredients: [{ tag: 'c:ingots/titanium' }, { tag: 'c:ingots/titanium' }, { item: 'minecraft:netherite_scrap' }, { tag: 'c:ingots/lithium' }],
    results: [{ id: 'rocketnautics:titanium_alloy', count: 2 }] }).id('kubejs:space/titanium_alloy')

  // ---------- Mars metals are the tier-2 space materials ----------
  // desh is a REWARD, never a gate: the nozzle (needed for every rocket thruster) stays Earth/Moon craftable.
  // Desh gives a cheaper titanium alloy (no netherite scrap) and 3 alloy per batch.
  event.custom({ type: 'create:mixing', heat_requirement: 'superheated',
    ingredients: [{ tag: 'c:ingots/titanium' }, { tag: 'c:ingots/titanium' }, { item: 'rocketnautics_addon:desh_ingot' }, { tag: 'c:ingots/lithium' }],
    results: [{ id: 'rocketnautics:titanium_alloy', count: 3 }] }).id('kubejs:space/titanium_alloy_desh')
  event.replaceInput({ id: 'cosmonauticsdeepair:gravity_generator' }, 'create:copper_casing', 'rocketnautics_addon:siderite_ingot')
  event.replaceInput({ id: 'rocketnautics:crafting/equipment/jetpack' }, 'create:precision_mechanism', 'rocketnautics_addon:tridymite_ingot')

  // ---------- infinite Ore Excavation veins: space biomes only ----------
  const VEINS = [
    // id, icon, outputs, ticks (576 = about 1000 an hour at 256 RPM, see 14_excavation.js), spacing (chunks between vein cells; Earth veins use 128)
    ['lunar_titanium', 'rocketnautics:raw_titanium', [{ id: 'rocketnautics:raw_titanium' }], 576, 40],
    ['lunar_platinum', 'createpropulsion:raw_platinum', [{ id: 'createpropulsion:raw_platinum' }, { id: 'minecraft:raw_gold', chance: 0.3 }], 576, 32],
    ['lunar_regolith_metals', 'minecraft:raw_iron', [{ id: 'minecraft:raw_iron' }, { id: 'create:raw_zinc', chance: 0.5 }, { id: 'create_ironworks:raw_tin', chance: 0.4 }], 576, 40],
    ['mars_copper_gold', 'minecraft:raw_copper', [{ id: 'minecraft:raw_copper' }, { id: 'minecraft:raw_gold', chance: 0.35 }], 576, 40],
    ['mars_desh', 'rocketnautics_addon:raw_desh', [{ id: 'rocketnautics_addon:raw_desh' }, { id: 'rocketnautics_addon:raw_tridymite', chance: 0.25 }], 576, 48],
    ['mars_platinum', 'createpropulsion:raw_platinum', [{ id: 'createpropulsion:raw_platinum' }, { id: 'rocketnautics_addon:raw_siderite', chance: 0.3 }], 576, 32]
  ]
  VEINS.forEach((v, i) => {
    event.custom({ type: 'createoreexcavation:vein', amountMultiplierMin: 1.0, amountMultiplierMax: 1.0,
      biomeWhitelist: v[0] === 'mars_desh' ? 'kubejs:mars_biomes' : 'kubejs:space_biomes', finite: 'never', icon: { count: 1, id: v[1] },
      name: JSON.stringify({ text: 'Space vein: ' + v[0].replace(/_/g, ' ') }),
      placement: { salt: 81530021 + i * 7919, separation: 8, spacing: v[4] }, priority: 10 }).id('kubejs:space_vein/' + v[0])
    event.custom({ type: 'createoreexcavation:drilling', drill: { tag: 'createoreexcavation:drills' }, output: v[2],
      priority: 0, stress: 512, ticks: v[3], veinId: 'kubejs:space_vein/' + v[0] }).id('kubejs:space_drilling/' + v[0])
  })

  // ---------- overworld quartz route (slower than the Nether) ----------
  event.custom({ type: 'create:mixing', heat_requirement: 'heated', processing_time: 400,
    ingredients: [{ item: 'minecraft:amethyst_shard' }, { item: 'minecraft:amethyst_shard' }, { tag: 'c:dusts/redstone' },
      { tag: 'c:dusts/redstone' }, { tag: 'c:dusts/redstone' }, { tag: 'c:dusts/redstone' }],
    results: [{ id: 'create:rose_quartz' }] }).id('kubejs:quartz/overworld_rose_quartz')
})

// one platinum: Create Propulsion's (Mars platinum converts and smelts into it)
ServerEvents.tags('item', event => {
  event.add('c:ingots/platinum', 'rocketnautics_addon:platinum_ingot')
  event.add('c:ores/platinum', 'rocketnautics_addon:mars_platinum_ore')
})
ServerEvents.recipes(event => {
  const PT = [['rocketnautics_addon:platinum_ingot', 'createpropulsion:platinum_ingot'],
    ['rocketnautics_addon:platinum_nugget', 'createpropulsion:platinum_nugget'],
    ['rocketnautics_addon:raw_platinum', 'createpropulsion:raw_platinum']]
  PT.forEach(p => {
    event.replaceOutput({}, p[0], p[1])
    event.shapeless(p[1], [p[0]]).id('kubejs:unify/convert_' + p[0].replace(':', '_'))
  })
  event.remove({ id: 'rocketnautics_addon:platinum_ingot_from_shapeless_platinum_ingot_0' })
  event.remove({ id: 'rocketnautics_addon:platinum_nugget_from_shapeless_platinum_nugget_0' })
})
