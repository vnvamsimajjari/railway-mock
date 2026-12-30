const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const {localDateKey, reminderDue, remainingSeconds, MAX_RECORD_MS, examOrEnrollmentActive} = require('../../main/frontend/practice-tools.js');

assert.equal(MAX_RECORD_MS, 60_000);
assert.equal(localDateKey(new Date(2027, 0, 5, 23, 59)), '2027-01-05');
assert.equal(remainingSeconds(1000, 1000), 60);
assert.equal(remainingSeconds(1000, 60_001), 1);
assert.equal(remainingSeconds(1000, 61_000), 0);
assert.equal(remainingSeconds(1000, 62_000), 0);
const recording = {day: '2027-01-05', reviewed: false};
assert.equal(reminderDue(recording, new Date(2027, 0, 5, 23, 59)), false);
assert.equal(reminderDue(recording, new Date(2027, 0, 6, 0, 0)), true);
assert.equal(reminderDue({...recording, reviewed: true}, new Date(2027, 0, 6, 0, 0)), false);
assert.equal(reminderDue(null), false);

global.document = {hidden:false};
const mockShell = {classList:{contains:()=>false},_examActive:false};
const host = {closest:()=>mockShell,isConnected:true};
assert.equal(examOrEnrollmentActive(host),false);
assert.equal(examOrEnrollmentActive({...host,isConnected:false}),true);
mockShell._examActive = true;
assert.equal(examOrEnrollmentActive(host),true);
mockShell._examActive = false;
mockShell._proctorStream={getTracks:()=>[{readyState:'live'}]};
assert.equal(examOrEnrollmentActive(host),true);
mockShell._proctorStream=null;
mockShell.classList.contains = cls => cls==='exam-mode';
assert.equal(examOrEnrollmentActive(host),true);
mockShell.classList.contains = ()=>false;
document.hidden=true;
assert.equal(examOrEnrollmentActive(host),true);
delete global.document;

// Verify the offline worker only stores the public information file and never
// intercepts data, API, media, third-party or non-navigation app requests.
const callbacks = {};
const added = [];
const deleted = [];
const caches = {
  open: async name => ({add: async url => added.push([name,url])}),
  keys: async () => ['railmock-offline-info-v0', 'unrelated', 'railmock-offline-info-v1'],
  delete: async key => deleted.push(key),
  match: async key => key
};
const self = {
  location: {origin: 'https://example.test'},
  addEventListener: (name, cb) => {callbacks[name] = cb;},
  skipWaiting: async () => {}, clients: {claim: async () => {}}
};
vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/META-INF/resources/railmock-sw.js'),'utf8'), {
  self, caches, URL, fetch: async () => {throw new Error('offline');}
});
(async () => {
  let task;
  callbacks.install({waitUntil: result => {task = result;}});
  await task;
  assert.deepEqual(added, [['railmock-offline-info-v1', '/railmock-offline.html']]);
  callbacks.activate({waitUntil: result => {task = result;}});
  await task;
  assert.deepEqual(deleted, ['railmock-offline-info-v0']);
  function fetchResult(url, mode='navigate', method='GET') {
    let response;
    callbacks.fetch({request:{url, mode, method}, respondWith: promise => {response = promise;}});
    return response;
  }
  assert.equal(await fetchResult('https://example.test/'), '/railmock-offline.html');
  assert.equal(await fetchResult('https://example.test/railmock-offline.html'), '/railmock-offline.html');
  assert.equal(fetchResult('https://example.test/?v-r=init'), undefined);
  assert.equal(fetchResult('https://example.test/', 'cors'), undefined);
  assert.equal(fetchResult('https://example.test/', 'navigate', 'POST'), undefined);
  assert.equal(fetchResult('https://example.test/proctor/face-api.min.js', 'cors'), undefined);
  assert.equal(fetchResult('https://example.test/VAADIN/dynamic/resource/123'), undefined);
  assert.equal(fetchResult('https://attacker.test/railmock-offline.html'), undefined);
  console.log('PASS: voice cap, exam/enrollment guard and local-date reminder; static-only offline cache scope');
})().catch(error => {console.error(error); process.exitCode = 1;});
