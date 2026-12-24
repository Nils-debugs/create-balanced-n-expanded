// Items of this pack: two parts that borrow a texture of the game, and the prospector's picks with their own
StartupEvents.registry('item', event => {
  event.create('bronze_blend').displayName('Bronze Blend').texture('minecraft:item/glowstone_dust')
  // Prospector's picks, one per tier. The Andesite Veins mod does the reading (config/andesite_veins-common.toml),
  // recipes are in server_scripts/13_prospecting.js.
  // Durability matches the same tier's pickaxe. Titanium has no pickaxe and sits between steel (1476) and netherite
  // (2031), so it uses the 1561 of a diamond pickaxe. Every reading costs about 3 in 100 of it.
  ;[['stone', 'Stone', 131], ['copper', 'Copper', 144], ['bronze', 'Bronze', 480], ['iron', 'Iron', 250],
    ['steel', 'Steel', 1476], ['titanium', 'Titanium', 1561], ['netherite', 'Netherite', 2031]].forEach(t => {
    let pick = event.create(t[0] + '_prospectors_pick').displayName(t[1] + " Prospector's Pick")
      .texture('kubejs:item/' + t[0] + '_prospectors_pick').maxDamage(t[2])
    if (t[0] == 'netherite') pick.fireResistant()
  })
  // Age 4/5: blank for Create Big Cannons: Advanced Technologies cast moulds (sawn on a Mechanical Saw)
  event.create('steel_mould_blank').displayName('Steel-Banded Mould Blank').texture('minecraft:item/iron_door')
})
