// Minimal RCON client: node rcon.js <port> <password> <command>
const net = require('net')
const [port, pass, ...cmd] = process.argv.slice(2)
const pkt = (id, type, body) => { const b = Buffer.from(body, 'utf8'); const p = Buffer.alloc(14 + b.length); p.writeInt32LE(10 + b.length, 0); p.writeInt32LE(id, 4); p.writeInt32LE(type, 8); b.copy(p, 12); return p }
const s = net.connect(+port, '127.0.0.1', () => s.write(pkt(1, 3, pass)))
let authed = false
s.on('data', d => {
  const id = d.readInt32LE(4)
  if (!authed) { if (id === -1) { console.log('auth failed'); s.end(); return } authed = true; s.write(pkt(2, 2, cmd.join(' '))); return }
  console.log(d.slice(12, d.length - 2).toString('utf8')); s.end()
})
s.on('error', e => { console.log('rcon error', e.message); process.exit(1) })
// Forge 26 sends no reply at all to a command with no output, such as say,
// where Minecraft sends an empty one. So no reply in time is an empty one.
setTimeout(() => { if (authed) process.exit(0); console.log('rcon timed out'); process.exit(1) }, 5000).unref()
