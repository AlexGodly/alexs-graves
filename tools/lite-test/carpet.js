// Same death test as run.js, for versions the test bot can't join: a Carpet fake player dies on a Fabric server.
// Usage: node carpet.js <server.jar>
const { spawn } = require('child_process');
const jar = process.argv[2];
const sleep = ms => new Promise(r => setTimeout(r, ms));
const log = [];
const results = {};
const srv = spawn('java', ['-Xmx2G', '-jar', jar, 'nogui'], { cwd: 'server' });
srv.stdout.on('data', d => { const t = d.toString(); log.push(t); process.stdout.write('[srv] ' + t); });
srv.stderr.on('data', d => process.stdout.write('[srv!] ' + d));
const cmd = c => srv.stdin.write(c + '\n');
const has = t => log.join('').includes(t);
const waitLog = async (re, ms) => { for (let i = 0; i < ms / 200; i++) { if (re.test(log.join(''))) return true; await sleep(200); } return false; };
const checks = [['container.*', 'minecraft:diamond_sword', 'SWORD'], ['container.*', 'minecraft:dirt', 'DIRT'], ['container.*', 'minecraft:golden_apple', 'APPLE'],
                ['armor.head', 'minecraft:iron_helmet', 'HELMET'], ['weapon.offhand', 'minecraft:shield', 'SHIELD']];
const inventory = async label => {
  for (const [slot, item, tag] of checks) cmd(`execute if items entity Tester ${slot} ${item} run say AG${label} ${tag}`);
  await sleep(1500);
  return checks.map(c => c[2]).filter(t => has(`AG${label} ${t}`));
};
(async () => {
  if (!await waitLog(/Done \(/, 300000)) throw new Error('server did not start');
  await sleep(2000);
  results.packEnabled = /data pack file\/alexs_graves|data pack\(s\) enabled:.*alexs_graves/i.test(log.join(''));
  results.carpet = /carpet/i.test(log.join(''));
  cmd('player Tester spawn at 0 -60 0');
  await sleep(4000);
  cmd('gamemode survival Tester');
  cmd('give Tester minecraft:diamond_sword 1');
  cmd('give Tester minecraft:dirt 32');
  cmd('give Tester minecraft:golden_apple 3');
  cmd('item replace entity Tester armor.head with minecraft:iron_helmet');
  cmd('item replace entity Tester weapon.offhand with minecraft:shield');
  cmd('xp add Tester 10 levels');
  await sleep(2000);
  results.before = await inventory('B');
  const scenario = process.env.SCENARIO || 'kill';
  results.scenario = scenario;
  if (scenario === 'wall') {
    // Deep underground: solid stone from the bedrock up to y=-20, player stuck inside it.
    cmd('fill -6 -63 -6 6 -20 6 minecraft:stone');
    cmd('damage Tester 1000 minecraft:in_wall');
  } else if (scenario === 'tunnel') {
    // A mining tunnel: the player is pushed into the tunnel wall and suffocates.
    cmd('fill -6 -63 -6 6 -20 6 minecraft:stone');
    cmd('fill 1 -60 -6 1 -59 6 minecraft:air');
    cmd('damage Tester 1000 minecraft:in_wall');
  } else cmd('kill Tester');
  await sleep(3000);
  // Carpet removes a fake player when it dies; log it back in, as a real player would respawn.
  cmd('player Tester spawn at 20 -60 20');
  await sleep(3000);
  cmd('scoreboard players get Tester ag.deaths');
  cmd('scoreboard players get #now ag.cfg');
  await sleep(1000);
  // A fake player's death may not count in deathCount; mark it the way a real death does.
  if (!/Tester has [1-9]\d* \[ag\.deaths\]/.test(log.join(''))) { results.simulatedDeathScore = true; cmd('scoreboard players set Tester ag.deaths 1'); }
  await sleep(3000);
  results.afterDeath = await inventory('D');
  cmd('execute if entity @e[type=minecraft:interaction,tag=ag.grave] run say AGTEST GRAVE_ENTITY_OK');
  cmd('execute if data storage alexs_graves:main graves[0] run say AGTEST STORAGE_OK');
  cmd('execute as @e[tag=ag.gpart] run say AGTEST PART');
  await sleep(1500);
  results.graveEntity = has('AGTEST GRAVE_ENTITY_OK');
  results.storage = has('AGTEST STORAGE_OK');
  results.parts = (log.join('').match(/AGTEST PART/g) || []).length;
  cmd('execute at @e[type=minecraft:interaction,tag=ag.grave] unless block ~ ~ ~ #alexs_graves:open run say AGTEST BURIED');
  cmd('data get entity @e[type=minecraft:interaction,tag=ag.grave,limit=1] Pos');
  await sleep(1500);
  results.buried = has('AGTEST BURIED');
  results.gravePos = (log.join('').match(/Interaction has the following entity data: (\[[^\]]*\])/) || [])[1];
  cmd('gamemode creative Tester');
  cmd('execute as Tester at @e[type=minecraft:interaction,tag=ag.grave,limit=1] run tp @s ~ ~ ~');
  await sleep(1500);
  cmd('data modify storage agtest:t x set value {timestamp:1L}');
  cmd('data modify storage agtest:t x.player set from entity Tester UUID');
  cmd('data modify entity @e[type=minecraft:interaction,tag=ag.grave,limit=1] interaction set from storage agtest:t x');
  cmd('execute as Tester at @s run function alexs_graves:grave/clicked');
  await sleep(3000);
  results.afterClaim = await inventory('C');
  cmd('xp query Tester levels');
  await sleep(1000);
  results.levels = (log.join('').match(/Tester has (\d+) experience levels/g) || []).pop();
  results.ok = results.packEnabled && results.before.length === 5 && results.graveEntity && results.afterClaim.length === 5;
  const errs = log.join('').split('\n').filter(l => /ERROR|Failed to load|Couldn't|Display entity/.test(l)).slice(0, 25);
  console.log('AGRESULT ' + process.env.MC + ' ' + JSON.stringify(results));
  if (errs.length) console.log('AGERRORS\n' + errs.join('\n'));
  cmd('stop'); await sleep(4000); process.exit(results.ok ? 0 : 1);
})().catch(e => { console.log('AGRESULT ' + process.env.MC + ' FAILED ' + e.message + ' ' + JSON.stringify(results)); cmd('stop'); setTimeout(() => process.exit(1), 3000); });
