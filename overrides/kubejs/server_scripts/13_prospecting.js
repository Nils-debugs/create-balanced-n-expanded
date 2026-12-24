// PROSPECTOR'S PICKS: recipes only.
// Items and durability: startup_scripts/items.js. Reading, reach, cooldown and wear: the Andesite Veins mod,
// config/andesite_veins-common.toml. The veins themselves: kubejs/data/andesite_veins.
ServerEvents.recipes(event => {
  const R = (id, a, b) => event.shapeless('kubejs:' + id + '_prospectors_pick', [a, b, 'minecraft:stick', 'minecraft:string'])
    .id('kubejs:prospecting/' + id + '_prospectors_pick')
  R('stone', '#minecraft:stone_tool_materials', '#minecraft:stone_tool_materials')
  R('copper', 'create:copper_sheet', 'minecraft:copper_ingot')
  R('bronze', 'create_ironworks:bronze_sheet', 'create_ironworks:bronze_ingot')
  R('iron', 'create:iron_sheet', 'minecraft:iron_ingot')
  R('steel', 'create_ironworks:steel_sheet', 'create_ironworks:steel_ingot')
  R('titanium', 'rocketnautics:titanium_sheet', 'rocketnautics:titanium_ingot')
  // upgraded in a smithing table, like every other netherite tool
  event.custom({
    type: 'minecraft:smithing_transform',
    template: { item: 'minecraft:netherite_upgrade_smithing_template' },
    base: { item: 'kubejs:titanium_prospectors_pick' },
    addition: { item: 'minecraft:netherite_ingot' },
    result: { id: 'kubejs:netherite_prospectors_pick', count: 1 }
  }).id('kubejs:prospecting/netherite_prospectors_pick')
})
