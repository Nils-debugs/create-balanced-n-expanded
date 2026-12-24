// STEEL -> BRASS AGE
ServerEvents.recipes(event => {
  // Nether-free blaze burner
  event.shapeless('create:blaze_burner', ['create:empty_blaze_burner', 'createmetallurgy:coke_block', 'minecraft:lava_bucket'])
    .id('kubejs:steel_age/blaze_burner_lava')
  event.shapeless('create:blaze_burner', ['create:empty_blaze_burner', 'createmetallurgy:coke_block', 'minecraft:magma_block'])
    .id('kubejs:steel_age/blaze_burner_magma')

  // heated steel (replaces CBC alloy_steel); Metallurgy foundry alloying and Ironworks superheated routes remain
  event.custom({ type: 'create:mixing', heat_requirement: 'heated',
    ingredients: [{ tag: 'c:ingots/iron' }, { tag: 'c:ingots/iron' }, { tag: 'c:coal_coke' }],
    results: [{ id: 'create_ironworks:steel_ingot', count: 2 }] }).id('kubejs:steel_age/steel_mixing')

  // precision mechanism requires steel
  event.remove({ id: 'create:sequenced_assembly/precision_mechanism' })
  event.remove({ id: 'create_ironworks:materials/steel/sequenced_crafting_precision_mechanism' })
  event.custom({ type: 'create:sequenced_assembly', ingredient: { tag: 'c:plates/gold' }, loops: 5,
    results: [{ id: 'create:precision_mechanism' }],
    sequence: [
      { type: 'create:deploying', ingredients: [{ item: 'create:incomplete_precision_mechanism' }, { item: 'create:cogwheel' }], results: [{ id: 'create:incomplete_precision_mechanism' }] },
      { type: 'create:deploying', ingredients: [{ item: 'create:incomplete_precision_mechanism' }, { item: 'create:large_cogwheel' }], results: [{ id: 'create:incomplete_precision_mechanism' }] },
      { type: 'create:deploying', ingredients: [{ item: 'create:incomplete_precision_mechanism' }, { tag: 'c:nuggets/steel' }], results: [{ id: 'create:incomplete_precision_mechanism' }] }
    ],
    transitional_item: { id: 'create:incomplete_precision_mechanism' } }).id('kubejs:steel_age/precision_mechanism')

  // brass: Ironworks ships a 1-output override of create:mixing/brass_ingot (which copy wins depends on datapack order)
  // and a 1-output duplicate -> drop both and pin Create's original 1 copper + 1 zinc -> 2 brass (heated)
  event.remove({ id: 'create_ironworks:materials/alloys/brass_from_ingots' })
  event.remove({ id: 'create:mixing/brass_ingot' })
  event.custom({ type: 'create:mixing', heat_requirement: 'heated',
    ingredients: [{ tag: 'c:ingots/copper' }, { tag: 'c:ingots/zinc' }],
    results: [{ id: 'create:brass_ingot', count: 2 }] }).id('kubejs:steel_age/brass_mixing')
})
