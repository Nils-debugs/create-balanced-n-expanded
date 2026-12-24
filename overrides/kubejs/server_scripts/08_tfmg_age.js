// AGE 6 - PETROCHEMICAL (Create: TFMG Community Edition)
// Comes after Aeronautics: oil fields are found by airship (desert wells, surface scanner), and its kerosene,
// plastics, circuits and heavy plate are what the Space age is built from.
// Canonical metals: ironworks steel, TFMG cast iron.

ServerEvents.tags('item', event => {
  // steel: create_ironworks is canonical
  event.remove('c:ingots/steel', 'tfmg:steel_ingot')
  event.remove('c:nuggets/steel', 'tfmg:steel_nugget')
  event.remove('c:storage_blocks/steel', 'tfmg:steel_block')
  // cast iron: TFMG is canonical (CBC cast iron converts 1:1)
  event.remove('c:ingots/cast_iron', 'createbigcannons:cast_iron_ingot')
  event.remove('c:nuggets/cast_iron', 'createbigcannons:cast_iron_nugget')
  event.remove('c:storage_blocks/cast_iron', 'createbigcannons:cast_iron_block')
  // TFMG coke counts as coke everywhere (Metallurgy coke recipes, blaze burner feed)
  event.add('c:coal_coke', 'tfmg:coal_coke')
  event.add('kubejs:tfmg_weapons', ['tfmg:flamethrower', 'tfmg:napalm_bomb', 'tfmg:napalm_potato', 'tfmg:pipe_bomb',
    'tfmg:thermite_grenade', 'tfmg:copper_grenade', 'tfmg:zinc_grenade', 'tfmg:advanced_potato_cannon',
    'tfmg:quad_potato_cannon', 'tfmg:lithium_blade'])
})

ServerEvents.recipes(event => {
  // ---------- unification ----------
  const UNIFY = [
    ['tfmg:steel_ingot', 'create_ironworks:steel_ingot'],
    ['tfmg:steel_nugget', 'create_ironworks:steel_nugget'],
    ['tfmg:steel_block', 'create_ironworks:steel_block'],
    ['createbigcannons:cast_iron_ingot', 'tfmg:cast_iron_ingot'],
    ['createbigcannons:cast_iron_nugget', 'tfmg:cast_iron_nugget'],
    ['createbigcannons:cast_iron_block', 'tfmg:cast_iron_block']
  ]
  ;['tfmg:crafting/materials/steel_ingot_from_compacting', 'tfmg:crafting/materials/steel_ingot_from_decompacting',
    'tfmg:crafting/materials/steel_block', 'tfmg:crafting/materials/steel_nugget'].forEach(id => event.remove({ id: id }))
  UNIFY.forEach(p => {
    event.replaceOutput({}, p[0], p[1])
    event.replaceInput({}, p[0], p[1])
    event.shapeless(p[1], [p[0]]).id('kubejs:unify/convert_' + p[0].replace(':', '_'))
  })

  // ---------- gates into the age (one-time costs, no repeated grind) ----------
  // Coke oven (start of TFMG) needs an Aeronautics engine assembly and a physics assembler, which stays in the grid: one is
  // enough for every oven. Without it Age 5 could be left out. The distillation controller needs a gyroscopic mechanism.
  event.remove({ id: 'tfmg:crafting/materials/coke_oven' })
  event.shaped('tfmg:coke_oven', ['CAC', 'IEI', 'CIC'],
    { C: '#c:ingots/cast_iron', I: 'create:industrial_iron_block', E: 'simulated:engine_assembly', A: 'simulated:physics_assembler' })
    .keepIngredient('simulated:physics_assembler')
    .id('kubejs:tfmg/coke_oven')

  // Steel mechanism: everything in it could be made in Age 4a, and the quad potato cannon with it. One coal coke per round
  // ties both to the coke oven. The other steps are the ones of the mod.
  event.remove({ id: 'tfmg:sequenced_assembly/steel_mechanism' })
  const halfMechanism = { item: 'tfmg:unfinished_steel_mechanism' }
  const mechanismStep = (type, more) => ({ type: 'create:' + type, ingredients: [halfMechanism].concat(more),
    results: [{ id: 'tfmg:unfinished_steel_mechanism' }] })
  event.custom({ type: 'create:sequenced_assembly', ingredient: { item: 'tfmg:heavy_plate' },
    transitional_item: { id: 'tfmg:unfinished_steel_mechanism' }, loops: 2,
    results: [{ id: 'tfmg:steel_mechanism', chance: 120 }, { id: 'minecraft:compass', chance: 4 }, { id: 'create_ironworks:steel_ingot', chance: 4 }],
    sequence: [{ item: 'tfmg:steel_cogwheel' }, { tag: 'c:plates/nickel' }, { item: 'tfmg:large_steel_cogwheel' }, { tag: 'c:plates/lead' },
      { item: 'tfmg:coal_coke' }, { item: 'tfmg:screw' }, { item: 'tfmg:screwdriver' }].map(i => mechanismStep('deploying', [i]))
  }).id('kubejs:tfmg/steel_mechanism')
  event.remove({ id: 'tfmg:crafting/materials/steel_distillation_controller' })
  event.shaped('tfmg:steel_distillation_controller', ['LTL', 'PGP', 'HMH'],
    { L: '#c:plates/lead', T: 'create:electron_tube', P: 'tfmg:industrial_pipe', G: 'simulated:gyroscopic_mechanism',
      H: 'tfmg:heavy_machinery_casing', M: 'tfmg:steel_mechanism' }).id('kubejs:tfmg/distillation_controller')

  // ---------- weapons: late TFMG (need circuit boards + plastic) ----------
  event.remove({ id: 'tfmg:crafting/materials/pipe_bomb' })
  event.shaped('tfmg:pipe_bomb', ['PCP', ' T ', ' S '],
    { P: 'tfmg:plastic_sheet', C: 'tfmg:circuit_board', T: 'minecraft:tnt', S: 'tfmg:steel_pipe' }).id('kubejs:tfmg/pipe_bomb')
  event.remove({ id: 'tfmg:crafting/materials/napalm_bomb' })
  event.shaped('tfmg:napalm_bomb', ['PCP', 'PNP', 'PPP'],
    { P: 'tfmg:plastic_sheet', C: 'tfmg:circuit_board', N: 'tfmg:napalm_bucket' }).id('kubejs:tfmg/napalm_bomb')
  event.remove({ id: 'tfmg:crafting/materials/thermite_grenade' })
  event.shaped('tfmg:thermite_grenade', [' C ', 'ATA', ' A '],
    { C: 'tfmg:circuit_board', A: '#c:ingots/aluminum', T: 'tfmg:thermite_powder' }).id('kubejs:tfmg/thermite_grenade')

  // ---------- CC: Tweaked turtles: mining turtles need TFMG steel mechanisms ----------
  event.remove({ id: 'computercraft:turtle_normal' })
  event.remove({ id: 'computercraft:turtle_advanced' })
  event.custom({ type: 'computercraft:transform_shaped', category: 'redstone',
    function: [{ type: 'computercraft:copy_components', from: { item: 'computercraft:computer_normal' } }],
    key: { '#': { tag: 'c:ingots/steel' }, C: { item: 'computercraft:computer_normal' }, M: { item: 'tfmg:steel_mechanism' }, I: { tag: 'c:chests/wooden' } },
    pattern: ['#M#', '#C#', '#I#'], result: { id: 'computercraft:turtle_normal' } }).id('kubejs:tfmg/turtle_normal')
  event.custom({ type: 'computercraft:transform_shaped', category: 'redstone',
    function: [{ type: 'computercraft:copy_components', from: { item: 'computercraft:computer_advanced' } }],
    key: { '#': { tag: 'c:ingots/gold' }, C: { item: 'computercraft:computer_advanced' }, M: { item: 'tfmg:steel_mechanism' }, I: { tag: 'c:chests/wooden' } },
    pattern: ['#M#', '#C#', '#I#'], result: { id: 'computercraft:turtle_advanced' } }).id('kubejs:tfmg/turtle_advanced')
})

// Rocket fuel/oxidizer (Cosmonautics) only from TFMG refining: no lava, water, or crude diesel
ServerEvents.tags('fluid', event => {
  event.removeAll('rocketnautics:rocket_fuel')
  event.add('rocketnautics:rocket_fuel', ['#c:kerosene', '#c:gasoline', '#c:lpg', '#c:hydrogen'])
  event.removeAll('rocketnautics:oxidizer')
  event.add('rocketnautics:oxidizer', ['#c:air'])
})
