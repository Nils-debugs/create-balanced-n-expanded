// IRON / MECHANICAL AGE: iron ingots only from the Bloomery (blast furnace); a plain furnace makes none
ServerEvents.recipes(event => {
  event.remove({ type: 'minecraft:smelting', output: 'minecraft:iron_ingot' })
  event.remove({ type: 'minecraft:blasting', output: 'minecraft:iron_ingot' })

  ;['minecraft:raw_iron', 'minecraft:iron_ore', 'minecraft:deepslate_iron_ore', 'create:crushed_raw_iron'].forEach(i =>
    event.blasting('minecraft:iron_ingot', i).xp(0.7).id('kubejs:iron_age/iron_from_' + i.split(':')[1]))

  // andesite alloy by hand only with iron nuggets (zinc route stays on the mixer)
  event.remove({ id: 'create:crafting/materials/andesite_alloy_from_zinc' })

  // empty blaze burner without netherrack
  event.remove({ id: 'createhardcore:crafting/kinetics/empty_blaze_burner' })
  event.shaped('create:empty_blaze_burner', ['BIB', 'IDI', 'BIB'],
    { B: 'minecraft:iron_bars', I: '#c:plates/iron', D: 'minecraft:bricks' }).id('kubejs:iron_age/empty_blaze_burner')
})
