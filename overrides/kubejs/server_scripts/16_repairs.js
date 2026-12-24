// REPAIRS: recipes that mods ship broken, that get in each other's way, or that make metal out of nothing.
// Blocks that would vanish when a player breaks them have their drop tables in kubejs/data/<mod>/loot_table/blocks
// and their tools in kubejs/data/minecraft/tags/block.

ServerEvents.tags('block', event => {
  // Tracks writes its own name with a capital letter in three tag files, and the game ignores those: no tool worked on the mount
  ;['minecraft:mineable/pickaxe', 'minecraft:mineable/axe', 'create:safe_nbt'].forEach(tag => event.add(tag, 'tracks:track_mount'))
})

ServerEvents.recipes(event => {
  // ---------- machines that get in each other's way ----------
  // A press always prefers a sequenced assembly, and TFMG starts its heavy plate from a steel ingot: no press could make a steel
  // sheet, and Age 4b needs one. Here the heavy plate is pressed from a steel sheet in a basin. Not on a depot, because a sheet
  // lying there would be pressed on into a plate. It costs one ingot either way.
  event.remove({ id: 'tfmg:sequenced_assembly/heavy_plate' })
  event.custom({ type: 'create:compacting', ingredients: [{ item: 'create_ironworks:steel_sheet' }],
    results: [{ id: 'tfmg:heavy_plate' }] }).id('kubejs:repair/heavy_plate')

  // 1 copper and 1 tin would make 1 bronze before the better 3 to 1 recipe (4 bronze) is complete, and a filter cannot tell them apart
  event.remove({ id: 'create_ironworks:materials/alloys/bronze_from_ingots' })

  // The basic drone box and the phantom track both start with an iron ingot on a phantom membrane. Here the box starts with the stick.
  event.remove({ id: 'createmissiles:sequenced_assembly/basic_drone_box' })
  const box = 'createmissiles:incomplete_basic_drone_box'
  event.custom({ type: 'create:sequenced_assembly', ingredient: { item: 'minecraft:phantom_membrane' }, loops: 2,
    transitional_item: { id: box }, results: [{ id: 'createmissiles:basic_drone_box' }],
    sequence: ['minecraft:stick', 'minecraft:iron_ingot', 'minecraft:phantom_membrane'].map(part => ({ type: 'create:deploying',
      ingredients: [{ item: box }, { item: part }], results: [{ id: box }] })) }).id('kubejs:repair/basic_drone_box')

  // Poppies in a millstone: red dye or poppy pod, only one of the two would ever come out. The millstone gives pods, crushing wheels dye.
  event.remove({ id: 'create:milling/poppy' })
  event.custom({ type: 'create:crushing', ingredients: [{ item: 'minecraft:poppy' }], processing_time: 50,
    results: [{ id: 'minecraft:red_dye', count: 2 }, { id: 'minecraft:green_dye', chance: 0.05 }] }).id('kubejs:repair/crushing_poppy')

  // Two results for one input: obsidian in a soul fan, end stone in crushing wheels. One each is enough.
  event.remove({ id: 'create_ultimate_factory:haunting_obsidian' })
  event.remove({ id: 'create_ultimate_factory:compat/aeronautics_crushing_endstone' })

  // Copper Tools, Copper Axe and Steel Tools in the quest book ask for the tools of Create Ironworks. Two other mods have the
  // same recipes, so a player could get a twin and the quest would stay open.
  ;['create_sa:copper_pickaxe_recipe', 'create_sa:copper_axe_recipe', 'tfmg:crafting/tools/steel_pickaxe'].forEach(id => event.remove({ id: id }))

  // Four brass or copper sheets are a cannon cartridge sheet and a block of Create Deco, and a mechanical crafter cannot choose.
  // The block comes from the stonecutter, one for one.
  ;['brass', 'copper'].forEach(m => {
    event.remove({ id: 'createdeco:' + m + '_sheet_metal' })
    event.stonecutting('createdeco:' + m + '_sheet_metal', '#c:plates/' + m).id('kubejs:repair/' + m + '_sheet_metal')
  })

  // ---------- recipes nobody can finish ----------
  // Nether stars are banned. These would show up in JEI and could never be made, and the two crushing recipes take them apart again.
  ;['minecraft:beacon', 'sophisticatedbackpacks:everlasting_upgrade', 'sophisticatedbackpacks:inception_upgrade',
    'create_aeronautics_toolgun:portable_structure_container',
    'kubejs:gates/crushing_everlasting_upgrade', 'kubejs:gates/crushing_inception_upgrade'].forEach(id => event.remove({ id: id }))
  // String from the straw of Farmer's Delight. Shapeless, so rope (2 above each other) and canvas (2 by 2) keep their shapes.
  event.shapeless('minecraft:string', ['farmersdelight:straw', 'farmersdelight:straw', 'farmersdelight:straw']).id('kubejs:repair/string_from_straw')
  // Asks for an item tag that is empty. Mud comes from dirt and a water bottle.
  event.remove({ id: 'create:mixing/mud_by_mixing' })

  // ---------- wrong results ----------
  // TFMG casting gives its own steel ingot and the bronze ingot of the cannon mod, which no machine here takes
  ;[['steel', 'create_ironworks:steel_ingot'], ['bronze', 'create_ironworks:bronze_ingot']].forEach(m => {
    event.remove({ id: 'tfmg:casting/' + m[0] })
    event.custom({ type: 'tfmg:casting', ingredients: [{ type: 'neoforge:tag', tag: 'c:molten_' + m[0], amount: 90 }],
      results: [{ id: m[1] }], processing_time: 200 }).id('kubejs:repair/tfmg_casting_' + m[0])
  })
  // The plate mould of Create Metallurgy takes the first item of the steel plate tag, which is the heavy plate of TFMG
  event.remove({ id: 'createmetallurgy:casting_in_table/steel/plate' })
  event.custom({'ingredients': [{'type': 'neoforge:single', 'fluid': 'createmetallurgy:molten_steel', 'amount': 90}, {'item': 'createmetallurgy:graphite_plate_mold'}], 'result': {'item': {'id': 'create_ironworks:steel_sheet', 'count': 1}}, 'processing_time': 60, 'type': 'createmetallurgy:casting_in_table'}).id('kubejs:repair/cast_steel_sheet')
  // Create Deco: the recipe that dyes a placard white has a typing error and never loaded
  event.shapeless('create:placard', ['#createdeco:placards', 'minecraft:white_dye']).id('kubejs:repair/white_placard')

  // ---------- metal out of nothing ----------
  // Armorers sell chainmail boots and iron gear for as little as 1 emerald, and the blast furnace gives an iron nugget back.
  // Emeralds never run out, so iron would not either. Zombified piglins drop golden swords, which do the same for gold.
  ;['iron_nugget_from_blasting', 'gold_nugget_from_smelting', 'gold_nugget_from_blasting'].forEach(id => event.remove({ id: 'minecraft:' + id }))

  // Masons sell quartz blocks for 1 emerald, and the cutting board or the millstone takes them apart again
  event.remove({ id: 'farmersdelight:salvaging/quartz_block' })
  ;['quartz_block', 'chiseled_quartz_block', 'quartz_bricks', 'quartz_pillar', 'smooth_quartz'].forEach(block =>
    event.remove({ id: 'kaleidoscope_cookery:millstone/quartz_from_' + block }))

  // Tin ore picked up with Silk Touch gives 5 to 7 tin in crushing wheels, with the numbers of copper ore. It drops 1 like iron and
  // zinc, so here it gives what those give. Each recipe is there twice.
  ;[['tin_ore', 1, 0.75, 250, 'cobblestone'], ['deepslate_tin_ore', 2, 0.25, 350, 'cobbled_deepslate']].forEach(o => {
    event.remove({ id: 'create_ironworks:materials/tin/crushing/' + o[0] })
    event.remove({ id: 'create:crushing/' + o[0] })
    event.custom({ type: 'create:crushing', ingredients: [{ item: 'create_ironworks:' + o[0] }], processing_time: o[3],
      results: [{ id: 'create_ironworks:crushed_raw_tin', count: o[1] }, { id: 'create_ironworks:crushed_raw_tin', chance: o[2] },
        { id: 'create:experience_nugget', chance: 0.75 }, { id: 'minecraft:' + o[4], chance: 0.125 }] }).id('kubejs:repair/crushing_' + o[0])
  })

  // ---------- a way around an age ----------
  // The Solid Burner (Create Propulsion) heats a basin like a blaze burner, with plain coal, and is an Age 3 item on its own: brass and steel
  // without a blaze burner. Brass sheets in place of the iron ones tie it to Age 4. Steam engines can use it from there on.
  event.replaceInput({ id: 'createpropulsion:crafting/solid_burner' }, 'create:iron_sheet', 'create:brass_sheet')
})

// Create Numismatics Plus lets everybody type /starter_kit once: 8 iron ingots, 8 andesite alloy, goggles, a wrench, a bank terminal,
// a vendor and the key to a second world with plain ores. The key is in config/item_obliterator.json5 as well.
ServerEvents.command('starter_kit', event => event.cancel())
