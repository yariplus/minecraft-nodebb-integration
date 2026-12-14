// Joins a real server as an offline-mode player and does what the mod reports
// to the forum: chat, /say, /link (logging whether it is clickable), /nodebb
// and a scoreboard score.
//
//   node bot.js <port> <minecraft version> <tag> <score> [stay ms]
//
// Exits with 3 if mineflayer cannot join this version.
const mineflayer = require('mineflayer')
const [port, version, tag, score, stay] = process.argv.slice(2)

if (!require('minecraft-data').supportedVersions.pc.includes(version)) {
  console.log(`mineflayer cannot join Minecraft ${version}`)
  process.exit(3)
}

const bot = mineflayer.createBot({ host: 'localhost', port: +port, username: 'ChatTestBot', auth: 'offline', version })
bot.on('message', (msg) => {
  const click = JSON.stringify(msg.json).match(/"(?:clickEvent|click_event)":\{[^}]*\}/)
  console.log('[game]', msg.toString(), click ? '  CLICK=' + click[0] : '')
})
bot.once('spawn', () => {
  console.log('joined')
  setTimeout(() => bot.chat('test-chat ' + tag), 1500)
  setTimeout(() => bot.chat('/say test-say ' + tag), 3000)
  setTimeout(() => bot.chat('/link'), 4500)
  setTimeout(() => bot.chat('/nodebb name'), 6000)
  setTimeout(() => bot.chat('/scoreboard objectives add testobj dummy'), 7000)
  setTimeout(() => bot.chat(`/scoreboard players set ChatTestBot testobj ${score}`), 7500)
  setTimeout(() => bot.quit(), +(stay || 75000))
})
bot.on('kicked', r => { console.log('kicked', JSON.stringify(r)); process.exit(1) })
bot.on('error', e => { console.log('error', e.message); process.exit(1) })
bot.on('end', () => { console.log('left'); process.exit(0) })
