// Game rules of new worlds. Each value is set once per world, so an operator can still change it with /gamerule afterwards.
// ssrdMaxRenderDistance: how far ships are sent to players, in chunks (the mod's own default is 128).
const WORLD_RULES = { ssrdMaxRenderDistance: 14 }

ServerEvents.loaded(event => {
  const done = event.server.persistentData
  Object.keys(WORLD_RULES).forEach(rule => {
    const key = 'andesite_rule_' + rule
    if (done.getInt(key) == WORLD_RULES[rule]) return
    event.server.runCommandSilent('gamerule ' + rule + ' ' + WORLD_RULES[rule])
    done.putInt(key, WORLD_RULES[rule])
  })
})
