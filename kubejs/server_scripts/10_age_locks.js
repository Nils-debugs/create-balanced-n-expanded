// HARD AGE LOCKS: every age needs an item that only the previous age can make.
//  1->2 furnace, plain stone recipe                    2->3 bloomery needs bronze plates      (02)
//  3->4a blaze burner needs iron plates + coke   (03/04) 4a->4b rolling mill needs steel + brass (06)
//  4b->5 physics assembler needs a copper spool (copper wire = rolling mill only)            (here)
//  5->6 coke oven needs an engine assembly; creosote (all TFMG casings) = coke oven only       (08)
//  6->7 thrusters need heavy plate + steel mechanism; rocket fuel = TFMG refining only        (08/09)
//       + dimension guard below, in case any other thruster ever reaches Y 20000

ServerEvents.recipes(event => {
  // 4b -> 5: physics assembler + propulsion thruster use a copper spool (edited in 05_aeronautics.js)
  // 4b content that the mods let a player craft earlier
  event.remove({ id: 'createoreexcavation:drilling_machine' })
  event.custom({ type: 'create:mechanical_crafting', accept_mirrored: true,
    key: { B: { tag: 'c:storage_blocks/brass' }, C: { item: 'create:brass_casing' }, D: { item: 'create:mechanical_drill' },
      F: { item: 'createaddition:copper_spool' }, S: { item: 'create:spout' }, b: { tag: 'c:plates/brass' },
      e: { item: 'create:electron_tube' }, m: { item: 'create:precision_mechanism' }, s: { item: 'create:sturdy_sheet' },
      t: { item: 'create:copper_casing' } },
    pattern: ['BbtbB', 'beSeb', 'CmDmF', 'bsssb', 'BbbbB'],
    result: { count: 1, id: 'createoreexcavation:drilling_machine' } }).id('kubejs:lock/drilling_machine')
  event.remove({ id: 'computercraft:computer_normal' })
  event.shaped('computercraft:computer_normal', ['#S#', '#R#', '#G#'],
    { '#': 'minecraft:stone', S: 'createaddition:copper_spool', R: '#c:dusts/redstone', G: '#c:glass_panes' }).id('kubejs:lock/computer')
})

// 6 -> 7 guard: a player only counts as space-ready after holding refined rocket fuel or a distillation controller.
const SPACE_READY_ITEMS = ['tfmg:kerosene_bucket', 'tfmg:gasoline_bucket', 'tfmg:lpg_bucket', 'tfmg:steel_distillation_controller']
PlayerEvents.inventoryChanged(event => {
  if (SPACE_READY_ITEMS.indexOf(String(event.item.id)) < 0) return
  if (!event.player.stages.has('age_petrochemical')) {
    event.player.stages.add('age_petrochemical')
    event.player.tell(Text.gold('Petrochemical age reached: you are cleared for space flight.'))
  }
})

// checked every 5 s per player (cheap): space dimensions without the stage -> back to Earth
PlayerEvents.tick(event => {
  const p = event.player
  if (p.tickCount % 100 !== 0 || p.isCreative() || p.isSpectator()) return
  const dim = String(p.level.dimension)
  if (dim.indexOf('rocketnautics') !== 0) return
  if (p.stages.has('age_petrochemical')) return
  p.tell(Text.red('You are not ready for space yet (reach the Petrochemical age first).'))
  p.server.runCommandSilent('execute in minecraft:overworld run spreadplayers 0 0 0 64 false ' + p.username)
})
