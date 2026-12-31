// Local-only practice aids. This module never sends microphone data to a server.
const MAX_RECORD_MS = 60_000;
const MAX_RECORD_BYTES = 8 * 1024 * 1024;
const THEME_KEY = 'railmock-mitra.theme';
const DB_NAME = 'railmock-mitra-self-review';
const STORE_NAME = 'recordings';
const RECORD_KEY = 'latest';

function localDateKey(date) {
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
}

function reminderDue(record, now = new Date()) {
  return Boolean(record && typeof record.day === 'string' && record.day < localDateKey(now) && !record.reviewed);
}

function remainingSeconds(start, now) {
  return Math.max(0, Math.min(60, Math.ceil((MAX_RECORD_MS - (now - start)) / 1000)));
}

function preference() {
  try { return localStorage.getItem(THEME_KEY) === 'dark' ? 'dark' : 'light'; }
  catch (_) { return 'light'; }
}

function applyTheme(theme) {
  const dark = theme === 'dark';
  const root = document.documentElement;
  const current = (root.getAttribute('theme') || '').split(/\s+/).filter(Boolean);
  const next = current.filter(t => t !== 'dark' && t !== 'light');
  if (dark) next.push('dark');
  if (next.length) root.setAttribute('theme', next.join(' '));
  else root.removeAttribute('theme');
  root.classList.toggle('railmock-dark', dark);
  try { localStorage.setItem(THEME_KEY, dark ? 'dark' : 'light'); } catch (_) {}
}

function openDb() {
  return new Promise((resolve, reject) => {
    if (!window.indexedDB) { reject(new Error('IndexedDB unavailable')); return; }
    const request = window.indexedDB.open(DB_NAME, 1);
    request.onupgradeneeded = () => request.result.createObjectStore(STORE_NAME);
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error || new Error('Unable to open local storage'));
    request.onblocked = () => reject(new Error('Local storage is blocked'));
  });
}

async function reviewRecord(method, value) {
  const db = await openDb();
  try {
    return await new Promise((resolve, reject) => {
      const transaction = db.transaction(STORE_NAME, method === 'get' ? 'readonly' : 'readwrite');
      const store = transaction.objectStore(STORE_NAME);
      let result;
      if (method === 'get' || method === 'put') {
        const request = method === 'get' ? store.get(RECORD_KEY) : store.put(value, RECORD_KEY);
        request.onsuccess = () => { result = request.result; };
      } else {
        // Prevent a stale tab from recreating a deleted recording or removing a newer one.
        const request = store.get(RECORD_KEY);
        request.onsuccess = () => {
          const current = request.result;
          if (!current || current.id !== value) { result = false; return; }
          if (method === 'review') store.put({...current, reviewed: true}, RECORD_KEY);
          else store.delete(RECORD_KEY);
          result = true;
        };
      }
      transaction.oncomplete = () => resolve(result);
      transaction.onabort = transaction.onerror = () => reject(transaction.error || new Error('Local storage transaction failed'));
    });
  } finally { db.close(); }
}

function examOrEnrollmentActive(host) {
  const root = host.closest('.mock-shell');
  return !host.isConnected || document.hidden || !root
    || root.classList.contains('exam-mode') || root._examActive === true
    || Boolean(root._proctorStream?.getTracks().some(t => t.readyState === 'live'));
}

function element(tag, text, classname) {
  const node = document.createElement(tag);
  if (text) node.textContent = text;
  if (classname) node.className = classname;
  return node;
}

function button(text, onclick) {
  const node = element('button', text, 'practice-tool-button');
  node.type = 'button'; node.addEventListener('click', onclick);
  return node;
}

let activeCapture = null;

function releaseCapture(capture) {
  clearTimeout(capture.timeout);
  clearInterval(capture.tick);
  capture.stream?.getTracks().forEach(track => track.stop());
}

function localToolsClass() {
  return class RailMockLocalTools extends HTMLElement {
    connectedCallback() {
      if (this.initialized) return;
      this.initialized = true;
      this.classList.add('practice-local-panel', 'panel');
      this.theme = button('', () => {
        applyTheme(document.documentElement.classList.contains('railmock-dark') ? 'light' : 'dark');
        this.updateTheme();
      });
      this.start = button('Start recording', () => this.beginCapture());
      this.stop = button('Stop and save', () => this.endCapture(false));
      this.remove = button('Delete recording', () => this.deleteCapture());
      this.reviewed = button('Mark reviewed', () => this.markReviewed());
      this.status = element('p', '', 'practice-tool-status');
      this.status.setAttribute('role', 'status');
      this.status.setAttribute('aria-live', 'polite');
      this.reminder = element('p', '', 'practice-review-reminder');
      this.audio = document.createElement('audio');
      this.audio.controls = true;
      this.audio.preload = 'none';
      this.audio.setAttribute('aria-label', 'Play saved self-review audio');
      this.audio.autoplay = false;
      this.audio.hidden = true;
      const themeRow = element('div', '', 'practice-tool-actions');
      themeRow.append(this.theme);
      const actions = element('div', '', 'practice-tool-actions');
      actions.append(this.start, this.stop, this.remove, this.reviewed);
      this.append(
        element('h3', 'Practice settings'),
        themeRow,
        element('h3', 'Optional voice self-review'),
        element('p', 'Record up to 60 seconds about what you learned. The microphone is enabled only after you press Start; the latest recording stays in this browser, replacing the previous one. Nothing is uploaded. Use playback controls when you want to listen.'),
        actions, this.status, this.reminder, this.audio
      );
      this.updateTheme();
      this.visibility = () => { if (document.hidden) this.endCapture(true); else this.renderRecord(); };
      document.addEventListener('visibilitychange', this.visibility);
      // Cancel before a different screen or exam can reuse the microphone.
      const shell = this.closest('.mock-shell');
      if (shell) {
        this.guard = new MutationObserver(() => {
          if (this.capture && examOrEnrollmentActive(this)) this.endCapture(true);
        });
        this.guard.observe(shell, {attributes: true, attributeFilter: ['class'], childList: true, subtree: true});
      }
      this.working = false;
      this.updateControls();
      this.renderRecord();
    }

    disconnectedCallback() {
      this.endCapture(true);
      this.guard?.disconnect();
      document.removeEventListener('visibilitychange', this.visibility);
      this.clearAudio();
    }

    updateTheme() {
      const dark = document.documentElement.classList.contains('railmock-dark');
      this.theme.textContent = dark ? 'Light mode' : 'Dark mode';
      this.theme.setAttribute('aria-pressed', String(dark));
    }

    clearAudio() {
      if (this.audio) {
        this.audio.pause();
        this.audio.removeAttribute('src');
        this.audio.load();
      }
      if (this.audioUrl) URL.revokeObjectURL(this.audioUrl);
      this.audioUrl = null;
    }

    async renderRecord() {
      const generation = this.renderGeneration = (this.renderGeneration || 0) + 1;
      let record = null;
      try {
        record = await reviewRecord('get');
        if (!this.isConnected || generation !== this.renderGeneration) return;
        this.storageReady = true;
      } catch (_) {
        if (!this.isConnected || generation !== this.renderGeneration) return;
        this.storageReady = false;
        this.status.textContent = 'Private recording storage is unavailable in this browser.';
      }
      this.record = record;
      this.updateControls();
      this.reminder.hidden = !reminderDue(record);
      this.reminder.textContent = reminderDue(record) ? 'Self-review due: play your saved reflection and mark it reviewed.' : '';
      if (this.audioRecord !== record?.id) {
        this.clearAudio();
        if (record?.blob instanceof Blob && record.blob.size) {
          this.audioUrl = URL.createObjectURL(record.blob);
          this.audio.src = this.audioUrl;
        }
        this.audioRecord = record?.id;
      }
      this.audio.hidden = !this.audioUrl;
      if (this.storageReady && !this.working && !this.notice) this.status.textContent = record
        ? 'Saved locally on ' + record.day + ' • ' + record.seconds + ' seconds'
        : 'No voice reflection stored.';
    }

    updateControls() {
      const ready = this.storageReady && Boolean(navigator.mediaDevices?.getUserMedia) && typeof MediaRecorder !== 'undefined';
      this.start.disabled = !ready || this.working || examOrEnrollmentActive(this);
      this.stop.disabled = !this.capture?.recorder || this.capture.finished;
      this.remove.disabled = !this.record || this.working;
      this.reviewed.hidden = !this.record || Boolean(this.record.reviewed);
      this.reviewed.disabled = this.working;
      if (this.storageReady && !ready && !this.working) this.status.textContent = 'Voice recording is unavailable in this browser.';
    }

    async beginCapture() {
      if (this.working || activeCapture || !this.storageReady || examOrEnrollmentActive(this)) return;
      if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
        this.status.textContent = 'Voice recording is unavailable in this browser.'; return;
      }
      this.working = true;
      this.notice = true;
      this.audio.pause();
      this.status.textContent = 'Waiting for microphone permission…';
      const capture = {owner: this, chunks: [], bytes: 0, finished: false, cancelled: false};
      activeCapture = this.capture = capture;
      this.updateControls();
      try {
        capture.stream = await navigator.mediaDevices.getUserMedia({audio: true, video: false});
        if (capture.cancelled || activeCapture !== capture || examOrEnrollmentActive(this)) {
          releaseCapture(capture);
          if (this.capture === capture) this.finishCapture(capture);
          return;
        }
        try { capture.recorder = new MediaRecorder(capture.stream, {audioBitsPerSecond: 48_000}); }
        catch (_) { capture.recorder = new MediaRecorder(capture.stream); }
        const recorder = capture.recorder;
        recorder.ondataavailable = event => {
          if (!capture.cancelled && event.data?.size) {
            capture.bytes += event.data.size;
            if (capture.bytes > MAX_RECORD_BYTES) { this.endCapture(true); return; }
            capture.chunks.push(event.data);
          }
        };
        recorder.onerror = () => this.endCapture(true);
        recorder.onstop = () => this.finishCapture(capture);
        capture.started = performance.now();
        recorder.start(1000);
        capture.timeout = setTimeout(() => this.endCapture(false), MAX_RECORD_MS - 100);
        capture.tick = setInterval(() => {
          if (examOrEnrollmentActive(this)) { this.endCapture(true); return; }
          const seconds = remainingSeconds(capture.started, performance.now());
          this.status.textContent = 'Recording • ' + seconds + ' seconds left';
          if (!seconds) this.endCapture(false);
        }, 200);
        this.status.textContent = 'Recording • 60 seconds left';
        this.updateControls();
      } catch (_) {
        capture.cancelled = true;
        releaseCapture(capture);
        this.status.textContent = 'Recording did not start. Check microphone permission.';
        this.finishCapture(capture, true);
      }
    }

    endCapture(cancel) {
      const capture = this.capture;
      if (!capture) return;
      // A later navigation can invalidate a just-stopped recording before persistence.
      capture.cancelled ||= cancel || examOrEnrollmentActive(this);
      if (capture.finished) { releaseCapture(capture); return; }
      capture.finished = true;
      capture.stopped = performance.now();
      if (capture.started != null && capture.stopped - capture.started > MAX_RECORD_MS) capture.cancelled = true;
      capture.seconds = Math.min(60, Math.max(0, Math.ceil((capture.stopped - (capture.started ?? capture.stopped)) / 1000)));
      if (capture.recorder && capture.recorder.state !== 'inactive') {
        try { capture.recorder.stop(); } catch (_) { capture.cancelled = true; this.finishCapture(capture); }
      } else this.finishCapture(capture);
      releaseCapture(capture);
      this.updateControls();
    }

    async finishCapture(capture, keepMessage = false) {
      if (capture.finalizing) return;
      capture.finalizing = true;
      // Discard instead of saving if a suspended/throttled browser exceeded the cap.
      const stopped = capture.stopped ?? performance.now();
      if (capture.started != null && stopped - capture.started > MAX_RECORD_MS) capture.cancelled = true;
      if (capture.started != null && capture.seconds == null) capture.seconds = Math.min(60, Math.max(0, Math.ceil((stopped - capture.started) / 1000)));
      releaseCapture(capture);
      if (activeCapture === capture) activeCapture = null;
      try {
        if (capture.cancelled || examOrEnrollmentActive(this)) {
          if (this.isConnected && !keepMessage) this.status.textContent = 'Recording cancelled. No new recording saved.';
        } else if (capture.chunks.length && capture.bytes <= MAX_RECORD_BYTES) {
          const type = capture.recorder.mimeType || capture.chunks[0].type || 'audio/webm';
          const blob = new Blob(capture.chunks, {type});
          const now = new Date();
          await reviewRecord('put', {
            id: now.getTime() + '-' + Math.random().toString(36).slice(2),
            day: localDateKey(now), seconds: capture.seconds || 1, reviewed: false, blob
          });
          if (this.isConnected) this.status.textContent = 'Voice reflection saved on this device.';
        } else if (this.isConnected) this.status.textContent = 'No audio was saved. Try recording again.';
      } catch (_) {
        if (this.isConnected) this.status.textContent = 'Could not save recording to this browser.';
      } finally {
        if (this.capture === capture) this.capture = null;
        capture.chunks.length = 0;
        this.working = false;
        if (this.isConnected) { this.updateControls(); this.renderRecord(); }
      }
    }

    async deleteCapture() {
      if (this.working || !this.record) return;
      this.notice = true;
      if (!window.confirm('Delete the voice reflection stored in this browser?')) return;
      this.working = true; this.updateControls();
      try {
        const deleted = await reviewRecord('delete', this.record.id);
        this.clearAudio();
        this.audioRecord = null;
        this.status.textContent = deleted ? 'Local recording deleted.' : 'The saved reflection changed in another tab. Check the latest recording.';
      }
      catch (_) { this.status.textContent = 'Could not delete the local recording.'; }
      finally { this.working = false; this.renderRecord(); }
    }

    async markReviewed() {
      if (this.working || !this.record) return;
      this.working = true; this.notice = true; this.updateControls();
      try {
        const reviewed = await reviewRecord('review', this.record.id);
        this.status.textContent = reviewed ? 'Marked reviewed.' : 'The saved reflection changed in another tab. Check the latest recording.';
      }
      catch (_) { this.status.textContent = 'Could not save review status.'; }
      finally { this.working = false; this.renderRecord(); }
    }
  };
}

let initialized = false;
function initialize() {
  if (initialized) return;
  initialized = true;
  applyTheme(preference());
  if (!customElements.get('railmock-local-tools')) customElements.define('railmock-local-tools', localToolsClass());
  // Only cache a standalone offline information page, never exam/client state or API data.
  if ('serviceWorker' in navigator && window.isSecureContext) {
    navigator.serviceWorker.getRegistration('/').then(registration => {
      if (!registration) return navigator.serviceWorker.register('/railmock-sw.js', {scope: '/'});
      return registration;
    }).catch(() => {}); // Offline fallback is optional; no impact on live practice.
  }
}

function mount(host) {
  initialize();
  if (!host.querySelector('railmock-local-tools')) host.appendChild(document.createElement('railmock-local-tools'));
}

if (typeof window !== 'undefined') window.RailMockTools = {initialize, mount};
if (typeof module !== 'undefined' && module.exports) module.exports = {localDateKey, reminderDue, remainingSeconds, MAX_RECORD_MS, examOrEnrollmentActive};
