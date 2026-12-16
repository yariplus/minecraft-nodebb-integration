// Acts on the forum as a signed-in user, for the tests a real player runs.
//
//   node forum-user.js webchat <sid> <message>   sends web chat from the forum's chat page
//   node forum-user.js link <link url>           confirms a /link link, prints the player id
//   node forum-user.js unlink <player id>        unlinks the player from the user
//   node forum-user.js linked <player id>        exits 0 if the user has the player linked
//
// FORUM_URL (default http://localhost:4567/), FORUM_USER and FORUM_PASSWORD
// name the forum and the user. NODEBB_DIR is the forum's folder, for its
// socket.io client, so that the client matches the forum's server.
const forum = process.env.FORUM_URL || 'http://localhost:4567/'
const { FORUM_USER: username, FORUM_PASSWORD: password, NODEBB_DIR } = process.env
const [command, ...args] = process.argv.slice(2)

const die = (message) => { console.error(message); process.exit(1) }
if (!username || !password) die('Set FORUM_USER and FORUM_PASSWORD.')

// A cookie jar of one site.
const cookies = new Map()
async function request (path, options = {}) {
  const res = await fetch(new URL(path, forum), {
    redirect: 'manual',
    ...options,
    headers: { ...options.headers, cookie: [...cookies].map(([k, v]) => `${k}=${v}`).join('; ') },
  })
  for (const c of res.headers.getSetCookie()) {
    const [pair] = c.split(';')
    const i = pair.indexOf('=')
    cookies.set(pair.slice(0, i), pair.slice(i + 1))
  }
  return res
}

const csrf = async () => (await (await request('api/config')).json()).csrf_token

// The session is kept between runs, as each sign-in counts towards the forum
// locking the address out (ipLoginAttempts, per hour).
const sessionFile = require('path').join(__dirname, '.forum-session')
const fs = require('fs')

async function login () {
  try {
    const saved = JSON.parse(fs.readFileSync(sessionFile, 'utf8'))
    if (saved.forum === forum && saved.username === username) {
      for (const [k, v] of saved.cookies) cookies.set(k, v)
      const me = await (await request('api/self')).json().catch(() => ({}))
      if (me.uid) return me
      cookies.clear()
    }
  } catch {}

  const token = await csrf()
  const res = await request('login', {
    method: 'POST',
    headers: { 'content-type': 'application/x-www-form-urlencoded', 'x-csrf-token': token },
    body: new URLSearchParams({ username, password, _csrf: token }),
  })
  if (res.status >= 400) die(`Can't sign in as ${username}: ${res.status} ${await res.text()}`)
  const me = await (await request('api/self')).json().catch(() => ({}))
  if (!me.uid) die(`Can't sign in as ${username}.`)
  fs.writeFileSync(sessionFile, JSON.stringify({ forum, username, cookies: [...cookies] }), { mode: 0o600 })
  return me
}

// Calls a forum socket method as the signed-in user.
async function emit (event, data) {
  if (!NODEBB_DIR) die('Set NODEBB_DIR to the forum folder.')
  const { io } = require(require.resolve('socket.io-client', { paths: [NODEBB_DIR] }))
  // NodeBB takes a socket only with the session's CSRF token.
  const token = await csrf()
  const socket = io(forum, {
    query: { _csrf: token },
    transports: ['polling', 'websocket'],
    extraHeaders: { origin: new URL(forum).origin, cookie: [...cookies].map(([k, v]) => `${k}=${v}`).join('; ') },
  })
  try {
    return await new Promise((resolve, reject) => {
      socket.on('connect_error', reject)
      socket.emit(event, data, (err, result) => err ? reject(new Error(err.message || err)) : resolve(result))
      setTimeout(() => reject(new Error(`No answer to ${event}`)), 10000)
    })
  } finally {
    socket.close()
  }
}

// Links are not in the forum's API, so they are read from its MongoDB database.
// MONGO_URL defaults to mongodb://127.0.0.1:27017/nodebb.
async function isLinked (uid, id) {
  if (!NODEBB_DIR) die('Set NODEBB_DIR to the forum folder.')
  const { MongoClient } = require(require.resolve('mongodb', { paths: [NODEBB_DIR] }))
  const client = await MongoClient.connect(process.env.MONGO_URL || 'mongodb://127.0.0.1:27017/nodebb')
  try {
    return !!await client.db().collection('objects').findOne({ _key: `yuuid:${id}:uids`, value: String(uid) })
  } finally {
    await client.close()
  }
}

;(async () => {
  const me = await login()
  switch (command) {
    case 'webchat': {
      const [sid, ...words] = args
      await emit('plugins.MinecraftIntegration.eventWebChat', { sid: +sid, message: words.join(' ') })
      console.log(`sent web chat as ${username}`)
      break
    }
    case 'link': {
      const url = new URL(args[0])
      const key = decodeURIComponent(url.pathname.split('/').pop())
      const token = await csrf()
      const res = await request(`m/link/${encodeURIComponent(key)}`, {
        method: 'POST',
        headers: { 'content-type': 'application/x-www-form-urlencoded', 'x-csrf-token': token },
        body: new URLSearchParams({ _csrf: token }),
      })
      if (res.status >= 400) die(`The forum refused the link: ${res.status}`)
      // On success the page goes to the user's players; a problem goes back to the link page.
      const to = res.headers.get('location') || ''
      if (to.includes('/m/link/')) {
        const page = await (await request(`api${new URL(to, forum).pathname}`)).json().catch(() => ({}))
        die(`The forum didn't link the player: ${page.problem || page.error || to}`)
      }
      console.log(`linked as ${username}`)
      break
    }
    case 'unlink':
      await emit('plugins.MinecraftIntegration.unlink', { id: args[0] })
      console.log(`unlinked ${args[0]} from ${username}`)
      break
    case 'linked': {
      const linked = await isLinked(me.uid, args[0])
      console.log(linked ? 'linked' : 'not linked')
      process.exit(linked ? 0 : 1)
    }
    default:
      die('usage: forum-user.js <webchat|link|unlink|linked> ...')
  }
})().catch(err => die(err.message))
