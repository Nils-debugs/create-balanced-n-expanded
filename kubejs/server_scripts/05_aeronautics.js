// INDUSTRIAL / AERONAUTICAL AGE: brass + steel + precision gating
ServerEvents.recipes(event => {
  ;['aeronautics:adjustable_burner', 'aeronautics:andesite_propeller',
    'aeronautics:propeller_bearing', 'simulated:steering_wheel', 'simulated:physics_assembler',
    'simulated:sequenced_assembly/gyroscopic_mechanism', 'simulated:sequenced_assembly/engine_assembly',
    'createpropulsion:crafting/thruster'].forEach(id => event.remove({ id: id }))

  event.shaped('simulated:physics_assembler', [' N ', 'BPB'],
    { N: 'createaddition:copper_spool', B: 'create:brass_casing', P: 'create:precision_mechanism' }).id('kubejs:aero/physics_assembler')
  event.shaped('simulated:steering_wheel', ['C', 'B', 'P'],
    { C: 'create:large_cogwheel', B: 'create:brass_casing', P: 'create:precision_mechanism' }).id('kubejs:aero/steering_wheel')

  // all 16 envelope colours (group aeronautics:envelope): sticks -> brass nuggets
  event.replaceInput({ group: 'aeronautics:envelope' }, 'minecraft:stick', '#c:nuggets/brass')
  // deploying: all 16 aeronautics:deploying/deploying_envelope_<colour> use sticks (removing only white left 15 stick
  // bypasses, and splashing washes any envelope back to white) -> replace every colour
  const COLOURS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black']
  COLOURS.forEach(c => {
    event.remove({ id: 'aeronautics:deploying/deploying_envelope_' + c })
    event.custom({ type: 'create:deploying', ingredients: [{ item: 'minecraft:' + c + '_wool' }, { tag: 'c:nuggets/brass' }],
      results: [{ id: 'aeronautics:' + c + '_envelope', count: 3 }] }).id('kubejs:aero/deploying_envelope_' + c)
  })

  // The burner and the propeller bearing ask for a physics assembler that stays in the grid, like the coke oven. A swivel bearing
  // can also make a ship, so without it flying could start in Age 4a.
  event.shaped('aeronautics:adjustable_burner', ['SAS', 'SCS', 'BPB'],
    { S: '#c:plates/steel', A: 'simulated:physics_assembler', C: '#aeronautics:burner_fire', B: '#c:plates/brass', P: 'create:precision_mechanism' })
    .keepIngredient('simulated:physics_assembler').id('kubejs:aero/hot_air_burner')
  event.shaped('aeronautics:andesite_propeller', [' P ', 'SCS', ' H '],
    { P: 'create:propeller', S: '#c:plates/steel', C: '#minecraft:wooden_slabs', H: 'create:shaft' }).id('kubejs:aero/andesite_propeller')
  event.shaped('aeronautics:propeller_bearing', ['XA ', 'SPS', ' B '],
    { X: 'simulated:physics_assembler', A: '#minecraft:wooden_slabs', S: '#c:plates/steel', P: 'create:precision_mechanism', B: 'create:brass_casing' })
    .keepIngredient('simulated:physics_assembler').id('kubejs:aero/propeller_bearing')

  event.custom({ type: 'create:sequenced_assembly', ingredient: { tag: 'c:plates/steel' }, loops: 5,
    results: [{ id: 'simulated:gyroscopic_mechanism' }],
    sequence: [
      { type: 'create:deploying', ingredients: [{ item: 'simulated:incomplete_gyroscopic_mechanism' }, { item: 'create:cogwheel' }], results: [{ id: 'simulated:incomplete_gyroscopic_mechanism' }] },
      { type: 'create:deploying', ingredients: [{ item: 'simulated:incomplete_gyroscopic_mechanism' }, { item: 'create:shaft' }], results: [{ id: 'simulated:incomplete_gyroscopic_mechanism' }] },
      { type: 'create:deploying', ingredients: [{ item: 'simulated:incomplete_gyroscopic_mechanism' }, { tag: 'c:nuggets/brass' }], results: [{ id: 'simulated:incomplete_gyroscopic_mechanism' }] }
    ],
    transitional_item: { id: 'simulated:incomplete_gyroscopic_mechanism' } }).id('kubejs:aero/gyroscopic_mechanism')

  // the copper spools keep the rolling mill (Age 4b) in the way to the coke oven (Age 6)
  event.custom({ type: 'create:sequenced_assembly', ingredient: { tag: 'c:plates/steel' }, loops: 6,
    results: [{ id: 'simulated:engine_assembly' }],
    sequence: [
      { type: 'create:cutting', ingredients: [{ item: 'simulated:incomplete_engine_assembly' }], results: [{ id: 'simulated:incomplete_engine_assembly' }] },
      { type: 'create:deploying', ingredients: [{ item: 'simulated:incomplete_engine_assembly' }, { item: 'createaddition:copper_spool' }], results: [{ id: 'simulated:incomplete_engine_assembly' }] },
      // the deployer keeps the assembler. With a press here the engine, and the first jetpacks with it, could be made in Age 4b
      { type: 'create:deploying', keep_held_item: true, ingredients: [{ item: 'simulated:incomplete_engine_assembly' }, { item: 'simulated:physics_assembler' }], results: [{ id: 'simulated:incomplete_engine_assembly' }] }
    ],
    transitional_item: { id: 'simulated:incomplete_engine_assembly' } }).id('kubejs:aero/engine_assembly')
  // simulated:red_portable_engine (engine_assembly + blast furnace + plate) kept as-is: gated via engine assembly

  event.shaped('createpropulsion:thruster', ['PFP', 'ITI', 'ICI'],
    { P: 'create:copper_sheet', F: 'create:portable_fluid_interface', I: '#c:plates/steel', T: 'create:fluid_tank', C: 'createaddition:copper_spool' }).id('kubejs:aero/propulsion_thruster')

  // Jetpacks belong to the second half of the pack. The copper and the andesite one (18 blocks high) need an Engine Assembly
  // from this age, the brass one and the back jetpack (28 blocks) a Circuit Board from Age 6. The netherite one is built from
  // the brass one, the rocket jetpack needs tridymite from Mars (09_space_age.js).
  event.replaceInput({ id: 'create_sa:copper_propeler_recipe' }, 'create:andesite_alloy', 'simulated:engine_assembly')
  ;['create_sa:andesite_jetpack_recipe', 'create_sa:brass_jetpack_recipe', 'create_sa:curios_jetpack_recipe'].forEach(id => event.remove({ id: id }))
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: false, pattern: ['CBACB', 'FAHAF', 'FZEZF'],
    key: { C: { item: 'create:cogwheel' }, B: { item: 'create:belt_connector' }, A: { item: 'create:andesite_alloy' }, F: { item: 'create:encased_fan' },
      H: { item: 'create_sa:heat_engine' }, Z: { tag: 'c:ingots/zinc' }, E: { item: 'simulated:engine_assembly' } },
    result: { id: 'create_sa:andesite_jetpack_chestplate', count: 1 } }).id('kubejs:aero/andesite_jetpack')
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: false, pattern: ['CBCBC', 'FBSBF', ' BPB '],
    key: { C: { item: 'create:cogwheel' }, B: { tag: 'c:ingots/brass' }, F: { item: 'create:encased_fan' }, S: { item: 'create_sa:steam_engine' },
      P: { item: 'tfmg:circuit_board' } },
    result: { id: 'create_sa:brass_jetpack_chestplate', count: 1 } }).id('kubejs:aero/brass_jetpack')
  const backPart = { item: 'create_sa:incomplete_curios_jetpack' }
  event.custom({ type: 'create:sequenced_assembly', ingredient: { item: 'create_sa:steam_engine' }, loops: 2,
    transitional_item: { id: 'create_sa:incomplete_curios_jetpack' },
    results: [{ id: 'create_sa:curios_jetpack', chance: 29 }, { id: 'create:brass_sheet', chance: 8 }, { id: 'create:andesite_alloy', chance: 8 },
      { id: 'create:cogwheel', chance: 5 }, { id: 'create:shaft', chance: 2 }],
    sequence: ['create:encased_fan', 'tfmg:circuit_board', 'create:shaft', 'create:cogwheel'].map(part => ({ type: 'create:deploying',
      ingredients: [backPart, { item: part }], results: [{ id: 'create_sa:incomplete_curios_jetpack' }] })) }).id('kubejs:aero/back_jetpack')
})
