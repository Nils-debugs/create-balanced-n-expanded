// STONE AGE: wooden tools, stone tools and the furnace use their normal recipes. Clay and bricks belong to Age 2, for the Bloomery.
ServerEvents.recipes(event => {
  // a campfire before the first coal: flint in place of the coal
  event.shaped('minecraft:campfire', [' S ', 'SFS', 'LLL'],
    { S: 'minecraft:stick', F: 'minecraft:flint', L: '#minecraft:logs_that_burn' }).id('kubejs:stone_age/flint_campfire')
})
