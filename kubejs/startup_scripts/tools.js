// Ironworks hammers mine 3x3, or a single block when you sneak. A full 3x3 costs 9 durability, as much as mining
// the nine blocks one by one.
// They stay (also used as #kubejs:hammers crafting tools) but dig slower than the mod default: roughly 1/3 of
// their own tier speed, so a 3x3 swing is about 3 times as fast as the matching pickaxe.
// setTier changes the mining speed only, the durability stays as it is.
const HAMMER_SPEED = {
  copper: 1.3,    // mod default 2.5
  bronze: 1.6,    // mod default 3.0
  iron: 1.8,      // mod default 3.5
  brass: 2.1,     // mod default 4.0
  gold: 3.2,      // mod default 7.5 (64 durability)
  steel: 2.6,     // mod default 5.5
  diamond: 2.6,   // mod default 5.5
  netherite: 3.1  // mod default 6.5
}

ItemEvents.modification(event => {
  Object.keys(HAMMER_SPEED).forEach(m => {
    event.modify('create_ironworks:' + m + '_hammer', item => {
      item.setTier(tier => { tier.speed = HAMMER_SPEED[m] })
    })
  })
})
