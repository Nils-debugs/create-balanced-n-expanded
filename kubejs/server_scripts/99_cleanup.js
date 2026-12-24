// Duplicates / dead recipes
ServerEvents.recipes(event => {
  // Ironworks ships item-based + tag-based twins for every bronze/steel tool & armor piece: keep *_tag
  event.remove({ id: /^create_ironworks:(tools|armor)\/.+\/(bronze|steel)$/ })
  // compat recipes for absent mods (better_smithing_upgrades, tconstruct, create_dd, molten_metals)
  event.remove({ id: /^create_ironworks:misc\/compat\/(better_smithing_upgrades|tconstruct|create_dd|molten_metals)\// })
  // NOTE: createhardcore already blanks ~55 Create crafting recipes with empty JSON overrides and adds createhardcore:* replacements
})
