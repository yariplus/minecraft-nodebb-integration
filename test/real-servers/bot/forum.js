// Checks what a test sent reached the forum.
//
//   node forum.js <forum url> <sid> <tag> [score]
//
// Without a score, the test was run from the console: no player chatted, so
// only /say and the status are checked.
//
// Scoreboards are not in the forum's API, so they are read from its MongoDB
// database when NODEBB_DIR names the forum's folder (for its mongodb driver).
// MONGO_URL defaults to mongodb://127.0.0.1:27017/nodebb.
const [forum, sid, tag, score] = process.argv.slice(2)
const api = (path) => fetch(new URL(`api/minecraft-integration/${path}`, forum)).then(r => r.json())
const lines = []
const pass = (ok, text) => { lines.push(`${ok ? 'PASS' : 'FAIL'} ${text}`); return ok }

;(async () => {
  const chats = (await api(`sid/${sid}/chat/50`)).data.chats.filter(c => c.message.includes(tag))
  if (score) pass(chats.some(c => c.type === 'player'), `chat reached the forum (${chats.filter(c => c.type === 'player').length}x)`)
  pass(chats.some(c => c.type === 'broadcast'), `/say reached the forum (${chats.filter(c => c.type === 'broadcast').length}x)`)

  const s = (await api(`server/${sid}`)).data
  pass(s.isServerOnline, `status: ${s.version}, online ${s.isServerOnline}, ${s.onlinePlayers}/${s.maxPlayers}, TPS ${s.tps}`)
  pass(Array.isArray(s.modList) && s.modList.length > 0, `mod list: ${(s.modList || []).map(m => m.name + ' ' + m.version).join(', ')}`)

  if (score && process.env.NODEBB_DIR) {
    const { MongoClient } = require(require.resolve('mongodb', { paths: [process.env.NODEBB_DIR] }))
    const client = await MongoClient.connect(process.env.MONGO_URL || 'mongodb://127.0.0.1:27017/nodebb')
    const doc = await client.db().collection('objects').findOne({ _key: `mi:server:${sid}:objective:testobj` })
    await client.close()
    pass(!!doc && JSON.parse(doc.entriesJSON).some(e => e.score === +score), `scoreboard score ${score} reached the forum`)
  } else if (score) {
    lines.push('SKIP scoreboard: set NODEBB_DIR to check it')
  }

  console.log(lines.join('\n'))
  process.exit(lines.some(l => l.startsWith('FAIL')) ? 1 : 0)
})().catch(e => { console.log('FAIL', e.message); process.exit(1) })
