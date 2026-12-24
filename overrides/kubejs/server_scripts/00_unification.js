// Canonical metals: create_ironworks (tin/bronze/steel), create (copper/zinc/brass), createdeco:zinc_sheet
const UNIFY = [
  ['createbigcannons:steel_ingot', 'create_ironworks:steel_ingot'],
  ['createbigcannons:steel_scrap', 'create_ironworks:steel_nugget'],
  ['createbigcannons:steel_block', 'create_ironworks:steel_block'],
  ['createbigcannons:bronze_ingot', 'create_ironworks:bronze_ingot'],
  ['createbigcannons:bronze_scrap', 'create_ironworks:bronze_nugget'],
  ['createbigcannons:bronze_block', 'create_ironworks:bronze_block'],
  ['createmetallurgy:steel_ingot', 'create_ironworks:steel_ingot'],
  ['createmetallurgy:steel_block', 'create_ironworks:steel_block']
]

ServerEvents.tags('item', event => {
  event.remove('c:ingots/steel', 'createbigcannons:steel_ingot')
  event.remove('c:ingots/steel', 'createmetallurgy:steel_ingot')
  event.remove('c:nuggets/steel', 'createbigcannons:steel_scrap')
  event.remove('c:storage_blocks/steel', 'createbigcannons:steel_block')
  event.remove('c:storage_blocks/steel', 'createmetallurgy:steel_block')
  event.remove('c:ingots/bronze', 'createbigcannons:bronze_ingot')
  event.remove('c:nuggets/bronze', 'createbigcannons:bronze_scrap')
  event.remove('c:storage_blocks/bronze', 'createbigcannons:bronze_block')
})

ServerEvents.tags('fluid', event => {
  // let Metallurgy foundry metal feed CBC cannon casting
  event.add('c:molten_steel', 'createmetallurgy:molten_steel')
  event.add('c:molten_bronze', 'createmetallurgy:molten_bronze')
})

ServerEvents.recipes(event => {
  const REMOVE = [
    'createbigcannons:steel_block', 'createbigcannons:steel_ingot_from_block',
    'createbigcannons:steel_ingot_from_nuggets', 'createbigcannons:steel_scrap',
    'createbigcannons:bronze_block', 'createbigcannons:bronze_ingot_from_block',
    'createbigcannons:bronze_ingot_from_nuggets', 'createbigcannons:bronze_scrap',
    'createbigcannons:mixing/alloy_steel', 'createbigcannons:mixing/alloy_bronze_tin',
    'createbigcannons:mixing/alloy_bronze_brass', 'createbigcannons:mixing/alloy_bronze_tinless',
    'createbigcannons:compacting/forge_steel_ingot', 'createbigcannons:compacting/forge_bronze_ingot',
    'createmetallurgy:crafting/materials/steel_block', 'createmetallurgy:crafting/materials/steel_ingot_from_block',
    'createmetallurgy:casting_in_table/steel/ingot', 'createmetallurgy:casting_in_basin/steel/block'
  ]
  REMOVE.forEach(id => event.remove({ id: id }))

  // stacks from loot convert 1:1 to the canonical item
  UNIFY.forEach(p => event.shapeless(p[1], [p[0]]).id('kubejs:unify/convert_' + p[0].replace(':', '_')))

  // CBC forging re-pointed to canonical ingots
  event.custom({ type: 'create:compacting',
    ingredients: [{ type: 'neoforge:tag', amount: 90, tag: 'c:molten_steel' }],
    results: [{ id: 'create_ironworks:steel_ingot' }] }).id('kubejs:unify/forge_steel_ingot')
  event.custom({ type: 'create:compacting',
    ingredients: [{ type: 'neoforge:tag', amount: 90, tag: 'c:molten_bronze' }],
    results: [{ id: 'create_ironworks:bronze_ingot' }] }).id('kubejs:unify/forge_bronze_ingot')

  // Metallurgy steel casting re-pointed
  event.custom({ type: 'createmetallurgy:casting_in_table',
    ingredients: [{ type: 'neoforge:single', amount: 90, fluid: 'createmetallurgy:molten_steel' },
                  { item: 'createmetallurgy:graphite_ingot_mold' }],
    processing_time: 60, result: { item: { count: 1, id: 'create_ironworks:steel_ingot' } } }).id('kubejs:unify/cast_steel_ingot')
  event.custom({ type: 'createmetallurgy:casting_in_basin',
    ingredients: [{ type: 'neoforge:single', amount: 810, fluid: 'createmetallurgy:molten_steel' }],
    processing_time: 480, result: { item: { count: 1, id: 'create_ironworks:steel_block' } } }).id('kubejs:unify/cast_steel_block')
})
