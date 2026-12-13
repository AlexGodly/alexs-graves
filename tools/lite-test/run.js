// Plays one death on a real server and checks that Alex's Graves (Vanilla Edition) keeps the items.
// Usage: node run.js <server.jar> <minecraft version>
const { spawn } = require('child_process');
const mineflayer = require('mineflayer');
const [jar, version] = process.argv.slice(2);
const sleep = ms => new Promise(r => setTimeout(r, ms));
const log = [];
const results = {};
process.on('uncaughtException', e => console.log('IGNORED ' + e.message));
process.on('unhandledRejection', e => console.log('IGNORED ' + (e && e.message)));

const srv = spawn('java', ['-Xmx2G', '-jar', jar, 'nogui'], { cwd: 'server' });
srv.stdout.on('data', d => { const t = d.toString(); log.push(t); process.stdout.write('[srv] ' + t); });
srv.stderr.on('data', d => process.stdout.write('[srv!] ' + d));
const cmd = c => srv.stdin.write(c + '\n');
const waitLog = async (re, ms = 20000) => {
  const start = log.length;
  for (let i = 0; i < ms / 200; i++) {
    const hit = log.slice(start).join('').match(re) || log.join('').match(re);
    if (hit) return hit;
    await sleep(200);
  }
  return null;
};
const countItems = bot => bot.inventory.slots.filter(Boolean).reduce((n, s) => n + s.count, 0);

(async () => {
  if (!await waitLog(/Done \(/, 240000)) throw new Error('server did not start');
  await sleep(2000);
  cmd('datapack list enabled');
  results.packEnabled = !!(await waitLog(/data pack\(s\) enabled:.*alexs_graves/i, 5000));
  const bot = mineflayer.createBot({ host: '127.0.0.1', port: 25565, username: 'Tester', version, auth: 'offline' });
  bot.on('death', () => setTimeout(() => { try { bot.respawn(); } catch (e) {} }, 1500));
  bot.on('kicked', r => console.log('KICKED', r));
  bot.on('error', e => console.log('BOT ERROR', e.message));
  bot._client.on('error', e => console.log('CLIENT ERROR', e.message));
  await new Promise((res, rej) => { bot.once('spawn', res); setTimeout(() => rej(new Error('bot did not spawn')), 60000); });
  await sleep(3000);
  bot.physicsEnabled = false;
  cmd('op Tester');
  cmd('gamemode survival Tester');
  cmd('clear Tester');
  cmd('give Tester minecraft:diamond_sword 1');
  cmd('give Tester minecraft:dirt 32');
  cmd('give Tester minecraft:golden_apple 3');
  cmd('item replace entity Tester armor.head with minecraft:iron_helmet');
  cmd('item replace entity Tester weapon.offhand with minecraft:shield');
  cmd('xp add Tester 10 levels');
  await sleep(2500);
  results.itemsBefore = countItems(bot);
  const scenario = process.env.SCENARIO || 'kill';
  results.scenario = scenario;
  if (scenario === 'kill') cmd('kill Tester');
  else {
    // Away from spawn so the respawn isn't inside the rock.
    cmd('tp Tester 100 -60 100');
    await sleep(1500);
    cmd('fill 94 -63 94 106 -20 106 minecraft:stone');
    if (scenario === 'tunnel') cmd('fill 101 -60 94 101 -59 106 minecraft:air');
    await sleep(500);
    cmd('damage Tester 1000 minecraft:in_wall');
    await sleep(700);
    cmd('execute as @e[tag=ag.gpart] run say AGEARLY PART');
    cmd('data get storage alexs_graves:main graves[0].x');
    cmd('data get storage alexs_graves:main graves[0].y');
    cmd('data get storage alexs_graves:main graves[0].z');
    cmd('execute positioned 100 -60 100 run say AGHERE');
    cmd('execute if block 100 -60 100 minecraft:air run say AGAIR_FEET');
    cmd('execute if block 100 -59 100 minecraft:air run say AGAIR_HEAD');
  }
  await sleep(6000);
  results.itemsAfterDeath = countItems(bot);
  cmd('execute if entity @e[type=minecraft:interaction,tag=ag.grave] run say AGTEST GRAVE_ENTITY_OK');
  cmd('execute if data storage alexs_graves:main graves[0] run say AGTEST STORAGE_OK');
  cmd('data get storage alexs_graves:main graves[0].n');
  cmd('execute as @e[tag=ag.gpart] run say AGTEST PART');
  cmd('data get entity @e[type=minecraft:interaction,tag=ag.grave,limit=1] Pos');
  cmd('execute at @e[type=minecraft:interaction,tag=ag.grave] unless block ~ ~ ~ #alexs_graves:open run say AGTEST BURIED');
  await sleep(2000);
  const all = log.join('');
  results.graveEntity = all.includes('AGTEST GRAVE_ENTITY_OK');
  results.storage = all.includes('AGTEST STORAGE_OK');
  results.parts = (all.match(/AGTEST PART/g) || []).length;
  results.gravePos = (all.match(/Interaction has the following entity data: (\[[^\]]*\])/) || [])[1];
  results.buried = all.includes('AGTEST BURIED');
  // Walk to the grave and right-click it.
  cmd('effect give Tester minecraft:resistance 120 255 true');
  cmd('execute as Tester at @e[type=minecraft:interaction,tag=ag.grave,limit=1] run tp @s ~1.5 ~ ~ facing entity @e[type=minecraft:interaction,tag=ag.grave,limit=1]');
  await sleep(2500);
  const g = bot.nearestEntity(e => e.name === 'interaction');
  results.botSeesGrave = !!g;
  if (g) {
    await bot.lookAt(g.position.offset(0, 0.7, 0), true);
    try { bot.activateEntity(g); } catch (e) { results.clickError = e.message; }
    await sleep(3000);
    if (countItems(bot) === 0) { try { bot.activateEntity(g); } catch (e) {} await sleep(3000); }
  }
  results.itemsAfterBotClick = countItems(bot);
  cmd('data get entity @e[type=minecraft:interaction,tag=ag.grave,limit=1] interaction');
  await sleep(1000);
  if (countItems(bot) === 0) {
    // Server-side click, in case the bot's click packet didn't arrive.
    cmd('data modify storage agtest:t x set value {timestamp:1L}');
    cmd('data modify storage agtest:t x.player set from entity Tester UUID');
    cmd('data modify entity @e[type=minecraft:interaction,tag=ag.grave,limit=1] interaction set from storage agtest:t x');
    cmd('execute as Tester at @s run function alexs_graves:grave/clicked');
    await sleep(3000);
    results.itemsAfterServerClick = countItems(bot);
  }
  results.itemsAfterClaim = countItems(bot);
  results.helmet = !!bot.inventory.slots[5];
  // Ask the server what the player really has (1.20.5+), since the bot can misread newer item data.
  const checks = [['container.*', 'minecraft:diamond_sword', 'SWORD'], ['container.*', 'minecraft:dirt', 'DIRT'], ['container.*', 'minecraft:golden_apple', 'APPLE'],
                  ['armor.head', 'minecraft:iron_helmet', 'HELMET'], ['weapon.offhand', 'minecraft:shield', 'SHIELD']];
  for (const [slot, item, tag] of checks) cmd(`execute if items entity Tester ${slot} ${item} run say AGHAS ${tag}`);
  cmd('xp query Tester levels');
  await sleep(2000);
  const tail = log.join('');
  results.serverHas = checks.map(c => c[2]).filter(t => tail.includes('AGHAS ' + t));
  results.levels = (tail.match(/Tester has (\d+) experience levels/g) || []).pop();
  // Probe how this version can hand an item to a player.
  cmd('clear Tester');
  cmd('summon armor_stand ~ ~ ~ {Tags:["probe_a"],Marker:1b,Invisible:1b,NoGravity:1b}');
  cmd('data get entity @e[tag=probe_a,limit=1] HandItems');
  cmd('data modify entity @e[tag=probe_a,limit=1] HandItems[0] set value {id:"minecraft:dirt",count:5}');
  cmd('data get entity @e[tag=probe_a,limit=1] HandItems');
  cmd('item replace entity Tester hotbar.5 from entity @e[tag=probe_a,limit=1] weapon.mainhand');
  cmd('summon item_display ~ ~ ~ {Tags:["probe_d"],item:{id:"minecraft:stone",count:7}}');
  cmd('item replace entity Tester hotbar.6 from entity @e[tag=probe_d,limit=1] contents');
  await sleep(2500);
  results.probeArmorStand = !!bot.inventory.slots[36 + 5];
  results.probeItemDisplay = !!bot.inventory.slots[36 + 6];
  results.ok = results.packEnabled && results.itemsBefore > 0 && results.graveEntity && (results.itemsAfterClaim >= results.itemsBefore || results.serverHas.length === 5);
  console.log('AGRESULT ' + version + ' ' + JSON.stringify(results));
  const errs = all.split('\n').filter(l => /alexs_graves|Failed to load function|Couldn't load|parse/i.test(l) && /ERROR|WARN|Failed|Couldn't/.test(l));
  if (errs.length) console.log('AGERRORS\n' + errs.slice(0, 40).join('\n'));
  bot.quit(); cmd('stop');
  await sleep(4000);
  process.exit(results.ok ? 0 : 1);
})().catch(e => { console.log('AGRESULT ' + version + ' FAILED ' + e.message + ' ' + JSON.stringify(results)); cmd('stop'); setTimeout(() => process.exit(1), 3000); });
