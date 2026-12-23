// Ridisegna in WebGL (Chromium senza schermo) i fotogrammi registrati da GlDump, con gli shader del telefono.
// node render.js <cartella fotogrammi> <cartella texture> <larghezza> <altezza> nome1 nome2 ...
// Per ogni nome scrive <cartella fotogrammi>/<nome>_gl.png.
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

(async () => {
  const [frames, texDir, w, h, ...names] = process.argv.slice(2);
  const here = __dirname;
  const browser = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const page = await browser.newPage({ viewport: { width: +w, height: +h } });
  page.on('console', (m) => { if (/status of 404/.test(m.text())) return; if (m.type() === 'error' || /error|shader|link/i.test(m.text())) console.log('[pagina]', m.text()); });
  await page.route('http://glview/**', (route) => {
    const u = new URL(route.request().url());
    let f;
    if (u.pathname === '/view.html') f = path.join(here, 'view.html');
    else if (u.pathname.startsWith('/frames/')) f = path.join(frames, path.basename(u.pathname));
    else if (u.pathname.startsWith('/tex/')) f = path.join(texDir, path.basename(u.pathname));
    if (!f || !fs.existsSync(f)) return route.fulfill({ status: 404, body: 'no' });
    const type = f.endsWith('.html') ? 'text/html' : f.endsWith('.json') ? 'application/json' : f.endsWith('.png') ? 'image/png' : f.endsWith('.jpg') ? 'image/jpeg' : 'application/octet-stream';
    route.fulfill({ status: 200, body: fs.readFileSync(f), contentType: type });
  });
  let failed = 0;
  for (const n of names) {
    const t0 = Date.now();
    await page.goto(`http://glview/view.html?frame=${encodeURIComponent(n)}&w=${w}&h=${h}`);
    await page.waitForFunction(() => document.title === 'done' || document.title.startsWith('error'), null, { timeout: 300000 });
    const title = await page.title();
    if (title !== 'done') { console.log(n + ': ' + title); failed++; continue; }
    const data = await page.evaluate(() => document.getElementById('c').toDataURL('image/png'));
    fs.writeFileSync(path.join(frames, n + '_gl.png'), Buffer.from(data.split(',')[1], 'base64'));
    console.log(n + ': ok (' + ((Date.now() - t0) / 1000).toFixed(1) + ' s)');
  }
  await browser.close();
  process.exit(failed ? 1 : 0);
})();
