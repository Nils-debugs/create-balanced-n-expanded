// GATE FIXES: recipes of single mods that lead around an age or make a rare thing endless, each with what this file does about it.
ServerEvents.recipes(event => {
  // 1. Copper spool gate bypass. TFMG cuts 1 copper ingot into 2 copper wire on a stonecutter, and every
  //    spool recipe accepts TFMG wire. That skips the rolling mill (Age 4b gate) from Age 2.
  //    -> recipe removed; tfmg:copper_wire is obliterated (config/item_obliterator.json5). TFMG recipes
  //       that use wire also accept createaddition:copper_wire, which only the rolling mill makes.
  event.remove({ id: 'tfmg:copper_wire_from_ingots_copper_stonecutting' })

  // 2. ComputerCraft: the advanced computer and both pocket computers have direct recipes without the
  //    copper spool that the normal computer needs. Advanced versions stay reachable through the
  //    upgrade recipes (normal + gold), which start from a spool-gated computer.
  event.remove({ id: 'computercraft:computer_advanced' })
  event.remove({ id: 'computercraft:pocket_computer_advanced' })
  event.remove({ id: 'computercraft:pocket_computer_normal' })
  event.shaped('computercraft:pocket_computer_normal', ['#S#', '#A#', '#G#'], {
    '#': 'minecraft:stone', S: 'createaddition:copper_spool', A: 'minecraft:golden_apple', G: 'minecraft:glass_pane'
  }).id('kubejs:gates/pocket_computer_normal')

  // 3. Create Propulsion RCS and solid fuel thrusters are Age 3 parts on their own (iron sheet, andesite alloy).
  //    They only work on physics ships, but the quest line puts all ship parts after the precision mechanism.
  ;['createpropulsion:crafting/rcs_thruster', 'createpropulsion:crafting/single_rcs_thruster',
    'createpropulsion:crafting/solid_fuel_thruster'].forEach(id =>
    event.replaceInput({ id: id }, 'create:copper_sheet', 'create:precision_mechanism'))

  // 4. Dreams n' Desires seething turns deepslate coal ore into diamond shards. Coal veins are huge,
  //    diamonds are meant to come from the ground only.
  event.remove({ id: 'dndesires:seething/diamond_shard_from_deepslate_coal_ore' })

  // 5. Ultimate Factory crushes blackstone (renewable) into wither skeleton skulls.
  event.remove({ id: 'create_ultimate_factory:crushing_blackstone' })

  // 6. Cutting gravel on the cutting board gives the gravel back and flint on top: endless flint and gunpowder from one block
  //    (Farmer's Delight issue 1318). Three gravel by hand, the millstone and washing still give flint.
  event.remove({ id: 'farmersdelight:cutting/gravel' })

  // 7. Iron without a Bloomery (Age 3). Iron gear from chests and villagers goes through a furnace into nuggets, a saddle into
  //    nuggets on the cutting board, and a found backpack into 4 iron ingots on a millstone. Here gear needs the Bloomery,
  //    backpacks and their upgrades need crushing wheels. What chests and buildings hand out is in the mod Andesite Fixes.
  ;['minecraft:iron_nugget_from_smelting', 'farmersdelight:iron_nugget_from_smelting_knife', 'farmersdelight:salvaging/saddle'].forEach(id =>
    event.remove({ id: id }))
  event.custom({ type: 'farmersdelight:cutting', ingredients: [{ item: 'minecraft:saddle' }],
    tool: [{ type: 'farmersdelight:item_ability', action: 'shears_dig' }, { tag: 'c:tools/shear' }],
    result: [{ item: { id: 'minecraft:leather', count: 2 } }] }).id('kubejs:gates/cut_saddle')
  event.forEachRecipe({ type: 'create:milling', input: /^sophisticatedbackpacks:/ }, r => {
    const grind = JSON.parse(r.json.toString())
    event.remove({ id: r.getId() })
    // This pack has no battery upgrade and no omega stack upgrade, so no grinding of them either.
    if (/(battery_upgrade|stack_upgrade_omega_tier)$/.test(String(r.getId()))) return
    event.custom({ type: 'create:crushing', ingredients: grind.ingredients, results: grind.results, processing_time: grind.processing_time || 200 })
      .id('kubejs:gates/crushing_' + String(r.getId()).split('/').pop())
  })

  // 8. Netherite would be possible from Age 3: 4 scrap and 4 gold by hand. The ingot takes a superheated mixer instead. The
  //    foundry of Create Metallurgy makes it too, and needs the same heat. Washing lava soaked scrap gives scrap, never an ingot.
  event.remove({ id: 'minecraft:netherite_ingot' })
  event.custom({ type: 'create:mixing', heat_requirement: 'superheated',
    ingredients: [1, 2, 3, 4].map(n => ({ item: 'minecraft:netherite_scrap' })).concat([1, 2, 3, 4].map(n => ({ tag: 'c:ingots/gold' }))),
    results: [{ id: 'minecraft:netherite_ingot' }] }).id('kubejs:gates/netherite_ingot')
  event.remove({ id: 'create_ore_excavation_plus:splashing/lavad_netherite_scrap__netherite_scrap' })
  event.custom({ type: 'create:splashing', ingredients: [{ item: 'create_ore_excavation_plus:lavad_netherite_scrap' }],
    results: [{ id: 'minecraft:netherite_scrap', chance: 0.08 }] }).id('kubejs:gates/wash_netherite_scrap')

  // 9. Vein finder: the mod asks for an ender eye, the quest for parts of Age 4b. Both ways work.
  event.shaped('createoreexcavation:vein_finder', ['TA ', 'RS ', '  S'],
    { T: 'create:electron_tube', A: '#c:gems/amethyst', R: 'minecraft:redstone', S: 'minecraft:stick' }).id('kubejs:gates/vein_finder')
})

// 10. TFMG makes its plastic pipes from #c:plates/plastic, a tag it never fills: pipe, pump, valve and smart pipe have no recipe without this.
ServerEvents.tags('item', event => {
  event.add('c:plates/plastic', 'tfmg:plastic_sheet')
})

