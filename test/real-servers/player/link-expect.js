// What /link should show the player with this id, from the forum's MongoDB
// database: "unlink-first" if the player is linked and the forum doesn't let
// players be shared, so that /link says to unlink first and shows no link;
// otherwise "link".
//
//   node link-expect.js <player id>
//
// NODEBB_DIR is the forum's folder, for its mongodb driver. MONGO_URL defaults
// to mongodb://127.0.0.1:27017/nodebb.
const id = process.argv[2]
const { MongoClient } = require(require.resolve('mongodb', { paths: [process.env.NODEBB_DIR] }))

;(async () => {
  const client = await MongoClient.connect(process.env.MONGO_URL || 'mongodb://127.0.0.1:27017/nodebb')
  const objects = client.db().collection('objects')
  const settings = await objects.findOne({ _key: 'settings:minecraft-integration' })
  const values = settings ? (typeof settings._ === 'string' ? JSON.parse(settings._) : settings._) || {} : {}
  const shared = parseInt(values.allowSharedPlayers, 10) !== 0
  const linked = await objects.countDocuments({ _key: `yuuid:${id}:uids` })
  await client.close()
  console.log(!shared && linked ? 'unlink-first' : 'link')
})().catch(e => { console.error(e.message); process.exit(1) })
