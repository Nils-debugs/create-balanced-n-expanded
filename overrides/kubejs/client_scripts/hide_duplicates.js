// KubeJS 2101 built-in recipe-viewer API (JEI/EMI/REI), client side
RecipeViewerEvents.removeEntriesCompletely('item', event => {
  ;['createbigcannons:steel_ingot', 'createbigcannons:steel_scrap', 'createbigcannons:steel_block',
    'createbigcannons:bronze_ingot', 'createbigcannons:bronze_scrap', 'createbigcannons:bronze_block',
    'createmetallurgy:steel_ingot', 'createmetallurgy:steel_block',
    'createaddition:zinc_sheet',
    'tfmg:steel_ingot', 'tfmg:steel_nugget', 'tfmg:steel_block',
    'createbigcannons:cast_iron_ingot', 'createbigcannons:cast_iron_nugget', 'createbigcannons:cast_iron_block',
    'rocketnautics_addon:platinum_ingot', 'rocketnautics_addon:platinum_nugget', 'rocketnautics_addon:raw_platinum'].forEach(id => event.remove(id))
})
