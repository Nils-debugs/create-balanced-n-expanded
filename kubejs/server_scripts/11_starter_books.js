// STARTER BOOK: the quest book (FTB Quests) on first join. Runs on the integrated server too, so single player gets it as well.
PlayerEvents.loggedIn(event => {
  const player = event.player
  const data = player.persistentData
  if (data.getBoolean('kubejs_starter_books')) return
  data.putBoolean('kubejs_starter_books', true)
  player.give('ftbquests:book')
  player.tell(Text.gold('Welcome! Open the quest book whenever you wonder what to do next.'))
})

ServerEvents.recipes(event => {
  // lost it? book + string = quest book
  event.shapeless('ftbquests:book', ['minecraft:book', 'minecraft:string']).id('kubejs:starter/quest_book')
})
