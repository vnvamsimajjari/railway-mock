// Optional integration test: run with local Chromium + Playwright installed.
// A synthetic Chromium audio device is used; the user's microphone is never accessed.
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
let chromium;
try { ({chromium} = require('playwright')); }
catch (_) { console.log('SKIP: Playwright is not installed'); process.exit(0); }
const executablePath = process.env.CHROMIUM_PATH || (
  fs.existsSync(chromium.executablePath()) ? chromium.executablePath() :
  fs.existsSync('/usr/lib/chromium/chromium') ? '/usr/bin/chromium' : null
);
if (!executablePath) { console.log('SKIP: Chromium executable unavailable'); process.exit(0); }
const main = path.resolve(__dirname, '../../main');
const fixture = `<!doctype html><meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="stylesheet" href="/mock.css">
<div class="mock-shell"><div id="tools"></div></div>
<script src="/practice-tools.js"></script><script>
window.RailMockTools.initialize();
window.RailMockTools.mount(document.getElementById('tools'));
</script>`;
const files = {
  '/practice-tools.js': ['frontend/practice-tools.js', 'text/javascript'],
  '/mock.css': ['frontend/styles/mock.css', 'text/css'],
  '/railmock-sw.js': ['resources/META-INF/resources/railmock-sw.js', 'text/javascript'],
  '/railmock-offline.html': ['resources/META-INF/resources/railmock-offline.html', 'text/html']
};

(async () => {
  const server = http.createServer((req,res) => {
    if (files[req.url]) {
      const [file,type] = files[req.url]; res.writeHead(200, {'Content-Type': type});
      res.end(fs.readFileSync(path.join(main,file)));
    } else if (req.url === '/') {
      res.writeHead(200, {'Content-Type':'text/html'}); res.end(fixture);
    } else { res.writeHead(404); res.end(); }
  });
  await new Promise((resolve,reject) => {server.once('error',reject);server.listen(0,'127.0.0.1',resolve);});
  let browser;
  try {
    browser = await chromium.launch({
      executablePath,
      args: ['--no-sandbox', '--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream']
    });
    const context = await browser.newContext({viewport:{width:360,height:800}, permissions:['microphone']});
    const page = await context.newPage();
    const origin = 'http://127.0.0.1:' + server.address().port;
    const messages = [];
    page.on('pageerror', error=>messages.push(error.message));
    await page.goto(origin + '/');
    const start = page.getByRole('button',{name:'Start recording'});
    const status = page.getByRole('status');
    await page.waitForFunction(()=>!document.querySelector('railmock-local-tools').start.disabled);

    await page.getByRole('button',{name:'Dark mode'}).click();
    assert.equal(await page.locator('html').getAttribute('theme'),'dark');
    await page.reload();
    assert.equal(await page.locator('html').getAttribute('theme'),'dark');

    await start.click();
    await page.waitForFunction(()=>document.querySelector('[role=status]').textContent.includes('Recording •'));
    await page.waitForTimeout(650);
    await page.getByRole('button',{name:'Stop and save'}).click();
    await page.waitForFunction(()=>document.querySelector('[role=status]').textContent.includes('saved on this device'));
    await page.waitForFunction(()=>!!document.querySelector('audio').src);
    assert.equal(await page.locator('audio').evaluate(audio=>audio.paused && !audio.autoplay),true);

    // A local date change triggers a visible next-day reminder, not autoplay.
    await page.evaluate(()=>new Promise((resolve,reject)=>{
      const request=indexedDB.open('railmock-mitra-self-review',1);
      request.onerror=()=>reject(request.error);
      request.onsuccess=()=>{
        const db=request.result,tx=db.transaction('recordings','readwrite'),store=tx.objectStore('recordings');
        const get=store.get('latest');
        get.onsuccess=()=>{store.put({...get.result,day:'2020-01-01'},'latest');};
        tx.oncomplete=()=>{db.close();resolve();};tx.onerror=()=>reject(tx.error);
      };
    }));
    await page.reload();
    await page.getByText('Self-review due:',{exact:false}).waitFor();
    assert.equal(await page.locator('audio').evaluate(audio=>audio.paused),true);
    await page.getByRole('button',{name:'Mark reviewed'}).click();
    await page.getByText('Self-review due:',{exact:false}).waitFor({state:'hidden'});
    page.once('dialog', dialog=>dialog.accept());
    await page.getByRole('button',{name:'Delete recording'}).click();
    await page.waitForFunction(()=>document.querySelector('[role=status]').textContent.includes('recording deleted'));
    assert.equal(await page.locator('audio').evaluate(audio=>!audio.getAttribute('src')),true);

    // Explicit start followed by an exam transition must discard the capture.
    await start.click();
    await page.waitForFunction(()=>document.querySelector('[role=status]').textContent.includes('Recording •'));
    await page.locator('.mock-shell').evaluate(shell=>shell.classList.add('exam-mode'));
    await page.waitForFunction(()=>document.querySelector('[role=status]').textContent.includes('Recording cancelled'));
    await page.waitForFunction(()=>!document.querySelector('railmock-local-tools').capture);
    await page.reload();
    assert.equal(await page.locator('audio').getAttribute('src'),null);

    await page.evaluate(()=>navigator.serviceWorker.ready);
    await page.waitForFunction(()=>!!navigator.serviceWorker.controller);
    await context.setOffline(true);
    await page.goto(origin+'/');
    await page.getByRole('heading',{name:'You are offline'}).waitFor();
    assert.equal(messages.length,0,messages.join('\n'));
    console.log('PASS: Chromium synthetic mic, no autoplay, IndexedDB storage/delete, next-day reminder, exam cancellation, persistent theme, offline fallback');
  } finally { if (browser) await browser.close(); await new Promise(resolve=>server.close(resolve)); }
})().catch(error=>{console.error(error);process.exitCode=1;});
