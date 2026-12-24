// BRONZE AGE: bronze without Create (blend -> furnace), hammer smithing, bronze shafts (crank / water wheel), bronze bloomery
const HAMMERS = ['create_ironworks:copper_hammer', 'create_ironworks:bronze_hammer', 'create_ironworks:iron_hammer',
  'create_ironworks:gold_hammer', 'create_ironworks:brass_hammer', 'create_ironworks:steel_hammer',
  'create_ironworks:diamond_hammer', 'create_ironworks:netherite_hammer']

ServerEvents.tags('item', event => {
  HAMMERS.forEach(h => event.add('kubejs:hammers', h))
  // createhardcore water wheel / shaft accept zinc|iron nuggets (zinc ore needs an iron pick) -> allow bronze nuggets
  event.add('createhardcore:zinc_or_iron_nugget', '#c:nuggets/bronze')
})

ServerEvents.recipes(event => {
  event.shapeless('2x kubejs:bronze_blend',
    ['#c:ingots/copper', '#c:ingots/copper', '#c:ingots/copper', '#c:ingots/tin', '#minecraft:coals']).id('kubejs:bronze_age/bronze_blend')
  event.smelting('create_ironworks:bronze_ingot', 'kubejs:bronze_blend').xp(0.3).id('kubejs:bronze_age/bronze_from_blend')
  // better-ratio unheated mixer alloying for later ages
  event.custom({ type: 'create:mixing',
    ingredients: [{ tag: 'c:ingots/copper' }, { tag: 'c:ingots/copper' }, { tag: 'c:ingots/copper' }, { tag: 'c:ingots/tin' }],
    results: [{ id: 'create_ironworks:bronze_ingot', count: 4 }] }).id('kubejs:bronze_age/bronze_mixing_3to1')

  // anvil-ish smithing: 2 ingots + hammer (damaged) -> 1 sheet (press is 1:1)
  const SHEETS = [['#c:ingots/copper', 'create:copper_sheet'], ['#c:ingots/iron', 'create:iron_sheet'],
    ['#c:ingots/gold', 'create:golden_sheet'], ['#c:ingots/bronze', 'create_ironworks:bronze_sheet'],
    ['#c:ingots/tin', 'create_ironworks:tin_sheet']]
  SHEETS.forEach(s => event.shapeless(s[1], [s[0], s[0], '#kubejs:hammers'])
    .damageIngredient('#kubejs:hammers', 1).id('kubejs:bronze_age/hammered_' + s[1].split(':')[1]))

  event.shaped('4x create:shaft', ['B', 'B'], { B: '#c:ingots/bronze' }).id('kubejs:bronze_age/bronze_shaft')

  // bloomery = blast furnace from bronze plates + bricks (vanilla needed iron)
  event.remove({ id: 'minecraft:blast_furnace' })
  event.shaped('minecraft:blast_furnace', ['PPP', 'PFP', 'BBB'],
    { P: '#c:plates/bronze', F: 'minecraft:furnace', B: 'minecraft:bricks' }).id('kubejs:bronze_age/bloomery')
})
