// ADDON MODS: one item per metal, no way around an age, and an age for every addon.
// Every id below is checked against the jars (names, recipes, tags). Recipe JSON copies each mod's own format.
//   Age 3 (iron)   : bonsai pot, aeroclaims claim block
//   Age 4 (steel+brass): createaddition electricity, Iron's Artifice firearms
//   Age 5 (aero)   : missiles, CBC:AT moulds + rocket rails, aeronautics/Sable addons (steel + brass + precision)

const NM_STEEL_PLATE = { tag: 'c:plates/steel' }
const NM_BRASS_PLATE = { tag: 'c:plates/brass' }

// duplicate metal items -> canonical (createdeco zinc sheet)
const NM_UNIFY = [['createaddition:zinc_sheet', 'createdeco:zinc_sheet']]

ServerEvents.tags('item', event => {
  event.remove('c:plates/zinc', 'createaddition:zinc_sheet')
})

ServerEvents.recipes(event => {
  // ---------- 1. Unification ----------
  event.remove({ id: 'createaddition:pressing/zinc_ingot' })
  NM_UNIFY.forEach(p => event.shapeless(p[1], [p[0]]).id('kubejs:unify/convert_' + p[0].replace(':', '_')))

  // ---------- 2. Gate bypasses ----------
  // Create: washing crushed raw iron gives 9 iron nuggets, an ingot without the Bloomery
  event.remove({ id: 'create:splashing/crushed_raw_iron' })
  // Create Ultimate Factory: nuggets + gravel + lava -> 2 ore stone -> crushed ore. Net-positive metal loops (iron/copper/gold/zinc).
  ;['create_ultimate_factory:compacting_crimsite', 'create_ultimate_factory:compacting_veridium',
    'create_ultimate_factory:compacting_ochrum', 'create_ultimate_factory:compacting_asurine'].forEach(id => event.remove({ id: id }))

  // ---------- 3. Create Crafts & Additions: electricity is Age 4 (steel + brass) ----------
  ;['createaddition:crafting/rolling_mill', 'createaddition:mechanical_crafting/alternator',
    'createaddition:mechanical_crafting/electric_motor', 'createaddition:mechanical_crafting/tesla_coil',
    'createaddition:crafting/modular_accumulator'].forEach(id => event.remove({ id: id }))

  event.shaped('createaddition:rolling_mill', ['PSP', 'ASA', 'ACA'],
    { P: '#c:plates/steel', S: 'create:shaft', A: 'create:andesite_alloy', C: 'create:brass_casing' }).id('kubejs:electric/rolling_mill')
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: true, category: 'misc',
    key: { A: NM_BRASS_PLATE, I: NM_STEEL_PLATE, R: { tag: 'c:rods/iron' }, S: { item: 'createaddition:copper_spool' } },
    pattern: ['  A  ', ' ISI ', 'ISRSI', ' ISI ', '  A  '],
    result: { count: 1, id: 'createaddition:alternator' } }).id('kubejs:electric/alternator')
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: true, category: 'misc',
    key: { A: NM_STEEL_PLATE, B: NM_BRASS_PLATE, C: { item: 'createaddition:capacitor' }, R: { tag: 'c:rods/iron' }, S: { item: 'createaddition:copper_spool' } },
    pattern: ['  A  ', ' BSB ', 'BSRSB', ' BCB '],
    result: { count: 1, id: 'createaddition:electric_motor' } }).id('kubejs:electric/electric_motor')
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: true, category: 'misc',
    key: { A: NM_STEEL_PLATE, B: { item: 'create:brass_casing' }, C: { item: 'createaddition:capacitor' },
      E: { item: 'create:electron_tube' }, P: NM_BRASS_PLATE, S: { item: 'createaddition:copper_spool' } },
    pattern: ['SSS', ' A ', 'CBC', 'PEP'],
    result: { count: 1, id: 'createaddition:tesla_coil' } }).id('kubejs:electric/tesla_coil')
  event.shaped('createaddition:modular_accumulator', [' R ', 'CBC', 'PWP'],
    { R: '#c:rods/copper', C: 'createaddition:capacitor', B: 'create:brass_casing', P: '#c:plates/steel', W: '#c:wires/electrum' })
    .id('kubejs:electric/modular_accumulator')
  // electric pump / servo motor / portable energy interface need capacitor + electric motor/brass casing: gated transitively

  // ---------- 4. Oil belongs to TFMG, see 08_tfmg_age.js ----------

  // ---------- 5. Create Missiles: panels and launch pad need steel + brass + precision (Age 5) ----------
  ;['createmissiles:mechanical_crafting/assembly_panel', 'createmissiles:mechanical_crafting/control_panel',
    'createmissiles:mechanical_crafting/navigation_panel', 'createmissiles:mechanical_crafting/launch_pad'].forEach(id => event.remove({ id: id }))
  ;[['assembly_panel', 'minecraft:writable_book'], ['control_panel', 'minecraft:redstone'], ['navigation_panel', 'minecraft:compass']].forEach(p => {
    event.custom({ type: 'create:mechanical_crafting', accept_mirrored: false, category: 'misc',
      key: { B: NM_STEEL_PLATE, P: { item: 'create:precision_mechanism' }, C: { item: p[1] },
        T: { item: 'minecraft:tinted_glass' }, F: { item: 'create:brass_casing' } },
      pattern: ['BTB', 'BCB', ' F ', 'BPB'],
      result: { count: 1, id: 'createmissiles:' + p[0] } }).id('kubejs:missiles/' + p[0])
  })
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: false, category: 'misc',
    key: { S: NM_STEEL_PLATE, C: { item: 'create:cogwheel' }, E: { item: 'create:electron_tube' }, I: { item: 'create:brass_casing' },
      W: { item: 'createaddition:copper_spool' } },
    pattern: ['S', 'I', 'C', 'E', 'I', 'W'],
    result: { count: 3, id: 'createmissiles:launch_pad' } }).id('kubejs:missiles/launch_pad')

  // ---------- 6. CBC: Advanced Technologies: moulds are sawn from a steel-banded blank; rocket rails are steel ----------
  // (3 cutting recipes of the mod itself have a wrong result key and never load; these take their place)
  const NM_MOULDS = [
    ['autocannon_muzzle_brake_cast_mould', 'autocannon_muzzle_brake_mould'], ['autocannon_silencer_cast_mould', 'autocannon_silencer_mould'],
    ['fume_extractor_cast_mould', 'fume_extractor_cast_mould'], ['heavy_autocannon_barrel_cast_mould', 'heavy_autocannon_barrel_mould'],
    ['heavy_autocannon_breech_cast_mould', 'heavy_autocannon_breech_mould'], ['heavy_autocannon_muzzle_brake_cast_mould', 'heavy_autocannon_muzzle_brake_mould'],
    ['heavy_autocannon_qfbreech_cast_mould', 'heavy_autocannon_qfbreech_mould'], ['heavy_autocannon_recoil_spring_cast_mould', 'heavy_autocannon_recoil_spring_mould'],
    ['heavy_autocannon_silencer_cast_mould', 'heavy_autocannon_silencer_mould'], ['muzzle_brake_cast_mould', 'muzzle_brake_cast_mould'],
    ['rifled_barrel_cast_mould', 'rifled_barrel_cast_mould'], ['rocket_pod_breech_cast_mould', 'rocket_pod_breech_mould'],
    ['rocket_pod_rail_cast_mould', 'rocket_pod_rail_mould'], ['silencer_cast_mould', 'silencer_cast_mould'],
    ['twin_autocannon_barrel_cast_mould', 'twin_autocannon_barrel_mould'], ['twin_autocannon_breech_cast_mould', 'twin_autocannon_breech_mould'],
    ['twin_autocannon_muzzle_brake_cast_mould', 'twin_autocannon_muzzle_brake_mould'], ['twin_autocannon_recoil_spring_cast_mould', 'twin_autocannon_recoil_spring_mould'],
    ['twin_autocannon_silencer_cast_mould', 'twin_autocannon_silencer_mould'], ['vert_twin_autocannon_barrel_cast_mould', 'vert_twin_autocannon_barrel_mould'],
    ['vert_twin_autocannon_breech_cast_mould', 'vert_twin_autocannon_breech_mould'], ['vert_twin_autocannon_muzzle_brake_cast_mould', 'vert_twin_autocannon_muzzle_brake_mould'],
    ['vert_twin_autocannon_recoil_spring_cast_mould', 'vert_twin_autocannon_recoil_spring_mould'], ['vert_twin_autocannon_silencer_cast_mould', 'vert_twin_autocannon_silencer_mould']
  ]
  event.shaped('2x kubejs:steel_mould_blank', ['PLP', 'L L', 'PLP'], { P: '#c:plates/steel', L: '#minecraft:logs' })
    .id('kubejs:cbc_at/steel_mould_blank')
  NM_MOULDS.forEach(m => {
    event.remove({ id: 'cbc_at:cutting/' + m[0] })
    event.custom({ type: 'create:cutting', ingredients: [{ item: 'kubejs:steel_mould_blank' }],
      results: [{ id: 'cbc_at:' + m[1] }] }).id('kubejs:cbc_at/' + m[0])
  })
  event.remove({ id: 'cbc_at:medium_rocket_rail' })
  event.remove({ id: 'cbc_at:medium_rocket_rail_breech' })
  event.shaped('cbc_at:wrought_iron_medium_rocket_rail', [' i ', 'iIi', ' i '], { i: '#c:ingots/steel', I: 'minecraft:iron_bars' })
    .id('kubejs:cbc_at/medium_rocket_rail')
  event.shaped('cbc_at:wrought_iron_medium_rocket_rail_breech', ['NiN', 'iIi', 'NiN'],
    { i: '#c:ingots/steel', I: 'minecraft:iron_bars', N: '#c:nuggets/steel' }).id('kubejs:cbc_at/medium_rocket_rail_breech')

  // ---------- 7. Iron's Artifice: firearm barrels are steel (Age 4). Bullets / modifiers unchanged ----------
  const NM_GUNS = [
    ['arquebus', ['I  ', ' IM', ' LB'], { B: 'irons_artifice:blackpowder', M: 'irons_artifice:clockwork_components' }],
    ['blackpowder_revolver', ['I  ', ' HM', ' LB'], { B: 'irons_artifice:blackpowder', H: 'minecraft:hopper', M: 'irons_artifice:mechanical_components' }],
    ['blunderbuss', ['MI ', 'IMI', ' IL'], { M: 'irons_artifice:simple_mechanical_components' }],
    ['flintlock', ['I  ', ' IF', ' LB'], { B: 'irons_artifice:blackpowder', F: 'minecraft:flint_and_steel' }],
    ['musket', ['I  ', ' MF', ' LB'], { B: 'irons_artifice:blackpowder', F: 'minecraft:flint_and_steel', M: 'irons_artifice:simple_mechanical_components' }],
    ['six_shooter', ['I  ', ' HM', ' IL'], { H: 'minecraft:hopper', M: 'irons_artifice:mechanical_components' }]
  ]
  NM_GUNS.forEach(g => {
    event.remove({ id: 'irons_artifice:' + g[0] })
    const keys = g[2]
    keys.I = '#c:ingots/steel'
    keys.L = '#minecraft:logs'
    event.shaped('irons_artifice:' + g[0], g[1], keys).id('kubejs:firearms/' + g[0])
  })
  // clockwork_rifle already needs a netherite ingot

  // ---------- 8. Aeronautics / Sable addons: steel + brass + precision ----------
  // Aeroworks control desk / stand (all aeroworks modules mount on these; servos & joystick already need precision + brass)
  ;['aeroworks:control_desk', 'aeroworks:control_stand'].forEach(id => event.remove({ id: id }))
  event.shaped('aeroworks:control_desk', [' A ', 'TBP', 'SCS'],
    { A: 'create:redstone_link', T: 'create:transmitter', B: 'create:brass_casing', P: 'create:precision_mechanism',
      C: 'create:electron_tube', S: '#c:plates/steel' }).id('kubejs:aero/aeroworks_control_desk')
  event.shaped('aeroworks:control_stand', [' A ', 'TBP', 'SCS'],
    { A: 'create:redstone_link', T: 'create:transmitter', B: 'create:copper_casing', P: 'create:precision_mechanism',
      C: 'create:electron_tube', S: '#c:plates/steel' }).id('kubejs:aero/aeroworks_control_stand')

  // Compact Flap: wooden slab -> steel sheet
  ;[['analog_compact_flap_bearing', 'create:brass_casing', 'minecraft:redstone_torch'],
    ['analog_swivel_bearing', 'create:brass_casing', 'create:electron_tube'],
    ['compact_flap_bearing', 'create:andesite_casing', 'minecraft:redstone_torch'],
    ['compact_swivel_flap', 'create:industrial_iron_block', 'minecraft:redstone_torch']].forEach(f => {
    event.remove({ id: 'compactflap:' + f[0] })
    event.shaped('compactflap:' + f[0], [' B ', 'RCR', ' S '],
      { B: '#c:plates/steel', C: f[1], R: f[2], S: 'simulated:spring' }).id('kubejs:aero/compactflap_' + f[0])
  })

  // Create Flight Control: control unit (needed by every FC block) takes a precision mechanism instead of a compass
  event.remove({ id: 'create_flight_control:sequenced_assembly/control_unit' })
  const NM_CU = 'create_flight_control:incomplete_control_unit'
  event.custom({ type: 'create:sequenced_assembly', ingredient: { item: 'create:golden_sheet' }, loops: 1,
    results: [{ chance: 80.0, id: 'create_flight_control:control_unit' }, { chance: 5.0, id: 'create:brass_nugget' },
      { chance: 5.0, id: 'create:copper_nugget' }, { chance: 5.0, id: 'minecraft:gold_nugget' }, { chance: 5.0, id: 'create:crushed_raw_gold' }],
    sequence: [
      { type: 'create:deploying', ingredients: [{ item: NM_CU }, { item: 'create:precision_mechanism' }], results: [{ id: NM_CU }] },
      { type: 'create:deploying', ingredients: [{ item: NM_CU }, { item: 'create:electron_tube' }], results: [{ id: NM_CU }] },
      { type: 'create:deploying', ingredients: [{ item: NM_CU }, { item: 'minecraft:diamond' }], results: [{ id: NM_CU }] },
      { type: 'create:deploying', ingredients: [{ item: NM_CU }, { item: 'create:brass_ingot' }], results: [{ id: NM_CU }] },
      { type: 'create:pressing', ingredients: [{ item: NM_CU }], results: [{ id: NM_CU }] }
    ],
    transitional_item: { id: NM_CU } }).id('kubejs:aero/flight_control_unit')
  // minecraft:nether_star is blacklisted by Item Obliterator -> these two were uncraftable
  event.remove({ id: 'create_flight_control:attitude_display' })
  event.remove({ id: 'create_flight_control:hud_projector' })
  event.shaped('create_flight_control:attitude_display', [' D ', 'INI', 'BCB'],
    { D: 'minecraft:diamond', I: 'create:brass_ingot', N: 'create:precision_mechanism', B: 'create:brass_casing',
      C: 'create_flight_control:control_unit' }).id('kubejs:aero/flight_attitude_display')
  event.shaped('create_flight_control:hud_projector', ['BDB', 'BNB', 'BCB'],
    { B: 'create:brass_casing', D: 'minecraft:diamond', N: 'create:precision_mechanism',
      C: 'create_flight_control:control_unit' }).id('kubejs:aero/flight_hud_projector')

  // Let It Walk: klaxium alloy needs steel and heat (walker core already needs a precision-based stabilization module)
  event.remove({ id: 'let_it_walk:mixing/klaxium_ingot' })
  event.custom({ type: 'create:mixing', heat_requirement: 'heated',
    ingredients: [{ tag: 'c:ingots/steel' }, { tag: 'c:ingots/copper' }, { tag: 'c:ingots/copper' },
      { item: 'minecraft:soul_sand' }, { item: 'minecraft:soul_sand' }, { type: 'neoforge:tag', amount: 100, tag: 'minecraft:lava' }],
    results: [{ id: 'let_it_walk:klaxium_ingot' }] }).id('kubejs:aero/klaxium_ingot')

  // Linear Bearing: steel sheets / steel ingot
  ;['linearbearing:linear_bearing', 'linearbearing:torsional_anchor', 'linearbearing:magnetic_port'].forEach(id => event.remove({ id: id }))
  event.shaped('linearbearing:linear_bearing', ['ASA', 'DPD', 'DDD'],
    { A: 'create:andesite_alloy', S: 'minecraft:slime_ball', D: 'minecraft:cobbled_deepslate', P: '#c:plates/steel' })
    .id('kubejs:aero/linear_bearing')
  event.shaped('linearbearing:torsional_anchor', ['EIE', 'EIE', 'BSB'],
    { E: '#c:plates/steel', I: 'simulated:spring', B: 'create:andesite_casing', S: 'create:cogwheel' }).id('kubejs:aero/torsional_anchor')
  event.shaped('linearbearing:magnetic_port', [' I ', 'EBE', ' S '],
    { I: '#c:ingots/steel', E: 'create:electron_tube', B: 'create:andesite_casing', S: 'create:shaft' }).id('kubejs:aero/magnetic_port')

  // Tracks: every track/drive wheel needs a track mount -> brass casing + steel
  event.remove({ id: 'tracks:track_mount' })
  event.shaped('tracks:track_mount', [' C ', 'KSK', ' P '],
    { C: 'create:brass_casing', K: '#c:plates/steel', S: 'simulated:spring', P: 'create:belt_connector' }).id('kubejs:aero/track_mount')

  // Aeroclaims: claiming must not wait for Age 5 -> compass instead of a precision mechanism (Age 3)
  event.remove({ id: 'aeroclaims:claim_block' })
  event.shaped('aeroclaims:claim_block', [' G ', 'IRI', 'OIB'],
    { G: 'create:framed_glass_pane', I: 'create:iron_sheet', R: 'minecraft:compass', O: 'minecraft:orange_dye', B: 'minecraft:black_dye' })
    .id('kubejs:aero/claim_block')

  // ---------- 9. Bonsai pot: infinite wood/saplings only from the Iron Age ----------
  event.remove({ id: 'bonsaitrees4:bonsaipot' })
  event.shaped('bonsaitrees4:bonsaipot', ['b b', 'bPb'], { b: '#c:bricks', P: '#c:plates/iron' }).id('kubejs:iron_age/bonsai_pot')
})
