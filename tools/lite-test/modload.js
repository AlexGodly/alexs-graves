// Starts a modded server with the Vanilla Edition mod jar and checks that its functions loaded.
const { spawn } = require('child_process');
const [cmdline] = [process.argv.slice(2)];
const sleep = ms => new Promise(r => setTimeout(r, ms));
const log = [];
const srv = spawn(cmdline[0], cmdline.slice(1), { cwd: 'server' });
srv.stdout.on('data', d => { log.push(d.toString()); process.stdout.write('[srv] ' + d); });
srv.stderr.on('data', d => process.stdout.write('[srv!] ' + d));
const cmd = c => srv.stdin.write(c + '\n');
(async () => {
  for (let i = 0; i < 1500 && !/Done \(/.test(log.join('')); i++) await sleep(200);
  await sleep(3000);
  cmd('datapack list enabled');
  cmd('function alexs_graves:view');
  cmd('gamerule keepInventory');
  cmd('gamerule keep_inventory');
  cmd('scoreboard objectives list');
  await sleep(3000);
  const all = log.join('');
  const r = {
    started: /Done \(/.test(all),
    packListed: /enabled:.*(alexgodly_graves_vanilla|mod_data|fabric|mod_resources|alexs)/i.test(all),
    functionExists: !/Unknown function alexs_graves:view|Unknown or incomplete command.*alexs_graves:view/i.test(all) && /Running function alexs_graves:view|alexs_graves:view/.test(all),
    unknownFunction: /Unknown function/i.test(all),
    keepInventory: (all.match(/keep_?[Ii]nventory is currently set to: (\w+)/) || [])[1],
    objectives: /ag\.deaths/.test(all),
  };
  console.log('AGMOD ' + process.env.LABEL + ' ' + JSON.stringify(r));
  console.log((all.match(/enabled data packs?:.*|data pack\(s\) enabled:.*/gi) || []).join('\n'));
  cmd('stop'); await sleep(5000); process.exit(r.objectives ? 0 : 1);
})();
