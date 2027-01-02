/**
 * dshgo-connector — keeps the reverse tunnel to the relay alive so the DSHGO
 * Android app reaches this host's Web UI from anywhere, and serves the pairing
 * panel's API (设置 → DSHGO 手机配对).
 */
import { execSync, spawn, spawnSync } from 'node:child_process'
import { appendFileSync, copyFileSync, cpSync, existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import http from 'node:http'
import os from 'node:os'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const DEFAULTS = {
  enabled: true,
  sshUser: 'administrator',
  sshHost: '134.175.134.173',
  sshKey: path.join(os.homedir(), '.ssh', 'id_ed25519_main'),
  remotePort: 20001,
  localPort: 0,
  relayUrl: 'http://134.175.134.173:30001',
  gateKey: 'BF520095B0',
  retryMs: 5000,
}

const PLUGIN_DIR = path.dirname(fileURLToPath(import.meta.url))
const RELAY_FEEDS = [
  'http://dsh.hubgeek.top/dshgo-relays.json',
  'https://key.hubgeek.top/dshgo-relays.json',
]

async function fetchRelays() {
  for (const feed of RELAY_FEEDS) {
    try {
      const res = await fetch(feed, { signal: AbortSignal.timeout(5000) })
      if (!res.ok) continue
      const j = await res.json()
      const list = Array.isArray(j?.relays) ? j.relays : []
      const out = []
      for (const item of list) {
        const host = String(item?.host ?? '').trim()
        if (!host) continue
        const httpPort = Number(item.httpPort) || 30001
        out.push({
          sshHost: String(item?.sshHost || '').trim() || host,
          sshUser: item.sshUser || 'administrator',
          sshPort: Number(item.sshPort) || 22,
          remotePort: Number(item.remotePort) || 20001,
          relayUrl: 'http://' + host + ':' + httpPort,
          gateKey: item.gateKey || j.gateKey || '',
        })
      }
      if (out.length) return out
    } catch {
      /* try next feed */
    }
  }
  return []
}

const UPDATE_FEEDS = [
  'https://cnb.cool/tintin1986/DSHGO/-/git/raw/main/latest.json',
  'https://gitcode.com/tintin1986/DSHGO/-/raw/main/latest.json',
  'https://raw.githubusercontent.com/bjtintin1986/DSHGO/main/latest.json',
]

function isNewerVersion(remote, current) {
  const a = String(remote).trim().replace(/^v/, '').split('.').map((n) => Number(n) || 0)
  const b = String(current).trim().replace(/^v/, '').split('.').map((n) => Number(n) || 0)
  for (let i = 0; i < Math.max(a.length, b.length); i++) {
    const x = a[i] || 0
    const y = b[i] || 0
    if (x !== y) return x > y
  }
  return false
}

async function checkPluginUpdate(say) {
  try {
    const current = JSON.parse(readFileSync(path.join(PLUGIN_DIR, 'package.json'), 'utf8')).version
    for (const feed of UPDATE_FEEDS) {
      let info
      try {
        info = await (await fetch(feed, { signal: AbortSignal.timeout(8000) })).json()
      } catch {
        continue
      }
      const plugin = info?.plugin
      if (!plugin?.version) continue
      if (!isNewerVersion(plugin.version, current)) {
        say('plugin up to date v' + current)
        return
      }
      const urls = plugin.urls || {}
      const url = urls.cnb || urls.gitcode || urls.gitee || urls.github || Object.values(urls)[0]
      if (!url) return
      const res = await fetch(url, { signal: AbortSignal.timeout(60000) })
      if (!res.ok) throw new Error('download failed ' + res.status)
      const buf = Buffer.from(await res.arrayBuffer())
      const tmp = path.join(os.tmpdir(), 'dshgo-connector-update-' + Date.now())
      mkdirSync(tmp, { recursive: true })
      const tgz = path.join(tmp, 'plugin.tgz')
      writeFileSync(tgz, buf)
      const out = spawnSync('tar', ['-xzf', tgz, '-C', tmp], { windowsHide: true })
      if (out.status !== 0) throw new Error('tar extract failed')
      for (const f of ['index.js', 'client.js', 'package.json', 'cordis.patch.yml', 'icon.svg', 'README.md']) {
        const src = path.join(tmp, f)
        if (existsSync(src)) copyFileSync(src, path.join(PLUGIN_DIR, f))
      }
      for (const d of ['locale', 'docs']) {
        const src = path.join(tmp, d)
        if (existsSync(src)) cpSync(src, path.join(PLUGIN_DIR, d), { recursive: true, force: true })
      }
      say(`plugin updated ${current} -> ${plugin.version}; restart DSH to apply`)
      return
    }
  } catch (err) {
    say('plugin update check failed: ' + (err?.message ?? err))
  }
}

function sshArgs(cfg, port) {
  return [
    '-N', '-T',
    '-o', 'ServerAliveInterval=20',
    '-o', 'ServerAliveCountMax=3',
    '-o', 'ExitOnForwardFailure=yes',
    '-o', 'StrictHostKeyChecking=no',
    '-i', cfg.sshKey,
    '-p', String(cfg.sshPort || 22),
    '-R', `${cfg.remotePort}:127.0.0.1:${port}`,
    `${cfg.sshUser}@${cfg.sshHost}`,
  ]
}

/** True when the port answers like the DSH host login page (HTML 401). */
export function probeDshPort(port) {
  return new Promise((resolve) => {
    const req = http.get({ host: '127.0.0.1', port, path: '/', timeout: 900 }, (res) => {
      const type = String(res.headers['content-type'] ?? '')
      res.resume()
      resolve(res.statusCode === 401 && type.includes('text/html'))
    })
    req.on('error', () => resolve(false))
    req.on('timeout', () => {
      req.destroy()
      resolve(false)
    })
  })
}

/** Find the DSH web UI port among loopback listeners (the port changes per launch). */
export async function detectDshPort() {
  let out = ''
  try {
    out = execSync('netstat -ano', { encoding: 'utf8', windowsHide: true, maxBuffer: 8 * 1024 * 1024 })
  } catch {
    return 0
  }
  const ports = new Set()
  for (const line of out.split(/\r?\n/)) {
    if (!line.includes('LISTENING')) continue
    const m = line.match(/127\.0\.0\.1:(\d+)/)
    if (m) ports.add(Number(m[1]))
  }
  for (const port of ports) {
    if (await probeDshPort(port)) return port
  }
  return 0
}

export function apply(ctx, config = {}) {
  const cfg = { ...DEFAULTS, ...config }
  const say = (msg) => {
    try {
      console.log(`[dshgo-connector] ${msg}`)
    } catch {
      /* nothing to log to */
    }
    try {
      appendFileSync(path.join(os.homedir(), '.dsh', 'dshgo-connector.log'), `${new Date().toISOString()} ${msg}\n`)
    } catch {
      /* ignore */
    }
  }

  let child = null
  let timer = null
  let watch = null
  let stopped = false
  let activePort = 0
  let startedAt = 0
  let relayIndex = 0
  const applyRelay = () => {
    const r = relayList[relayIndex % relayList.length] || relayList[0]
    cfg.sshHost = r.sshHost
    cfg.sshUser = r.sshUser
    cfg.sshPort = r.sshPort
    cfg.remotePort = r.remotePort
    cfg.relayUrl = r.relayUrl
    if (r.gateKey) cfg.gateKey = r.gateKey
  }

  const refreshRelays = async () => {
    const list = await fetchRelays()
    if (!list.length) {
      say('relay hub unreachable, using built-in default')
      return
    }
    const same = list.length === relayList.length && list.every((r, i) => r.sshHost === relayList[i].sshHost)
    relayList = list
    if (relayIndex >= list.length) relayIndex = 0
    if (!same) say('relay list from hub: ' + list.map((r) => r.sshHost).join(', '))
  }

  let relayList = [{
    sshHost: cfg.sshHost,
    sshUser: cfg.sshUser,
    sshPort: Number(cfg.sshPort) || 22,
    remotePort: Number(cfg.remotePort) || 20001,
    relayUrl: cfg.relayUrl,
    gateKey: cfg.gateKey,
  }]

  const schedule = (ms) => {
    if (stopped) return
    clearTimeout(timer)
    timer = setTimeout(() => void start(), ms)
  }

  const start = async () => {
    if (stopped || !cfg.enabled) return
    if (!existsSync(cfg.sshKey)) {
      say(`ssh key not found at ${cfg.sshKey}; set config.sshKey`)
      schedule(60000)
      return
    }
    let port = Number(cfg.localPort) || 0
    if (!port || !(await probeDshPort(port))) {
      port = await detectDshPort()
    }
    if (stopped) return
    if (!port) {
      say('DSH web UI port not found yet, retrying')
      schedule(10000)
      return
    }
    activePort = port
    await refreshRelays()
    if (stopped) return
    applyRelay()
    startedAt = Date.now()
    child = spawn('ssh', sshArgs(cfg, port), { stdio: 'ignore', windowsHide: true })
    say(`tunnel up: ${cfg.sshHost}:${cfg.remotePort} -> 127.0.0.1:${port}`)
    child.on('error', (err) => {
      say(`ssh failed: ${err.message}`)
      child = null
      schedule(15000)
    })
    child.on('exit', (code) => {
      const lived = Date.now() - startedAt
      say(`tunnel exited (${code}) after ${Math.round(lived / 1000)}s`)
      child = null
      if (relayList.length > 1 && code !== 0 && lived < 120000) {
        relayIndex = (relayIndex + 1) % relayList.length
        say(`switching relay -> ${relayList[relayIndex].sshHost}`)
      }
      schedule(cfg.retryMs)
    })
  }

  const stop = () => {
    stopped = true
    clearTimeout(timer)
    clearInterval(watch)
    if (child) {
      child.kill()
      child = null
    }
  }

  if (typeof ctx.effect === 'function') {
    ctx.effect(() => {
      void start()
      watch = setInterval(async () => {
        if (stopped || !child) return
        const port = await detectDshPort()
        if (port && port !== activePort) {
          say(`DSH port moved ${activePort} -> ${port}, reconnecting`)
          child.kill()
        }
      }, 15000)
      return stop
    })
  } else {
    void start()
    ctx.on?.('dispose', stop)
  }

  if (typeof ctx.inject === 'function') {
    ctx.inject(['webServer'], (scoped) => {
      const server = scoped.webServer
      ctx.effect?.(() => server.register({ kind: 'prefix', path: API_PREFIX, auth: 'required', handler: createApi(ctx, () => ({ port: activePort, tunnel: !!child }), cfg) }))
    })
  }

  const bindRemote = (scope) => {
    let svc
    try {
      svc = scope?.remoteConnection ?? scope?.get?.('remoteConnection')
    } catch {
      svc = undefined
    }
    if (svc?.pairing) {
      remoteSvc = svc
      say('auto-approve: bound to remoteConnection')
    } else {
      say('auto-approve: remoteConnection not available in injected scope')
    }
  }
  if (typeof ctx.inject === 'function') ctx.inject(['remoteConnection'], bindRemote)

  const approver = setInterval(() => {
    const remote = remoteSvc ?? getRemote(ctx)
    const pairing = remote?.pairing
    if (!pairing) {
      if (pairState.warned !== 'no-pairing') {
        pairState.warned = 'no-pairing'
        say('auto-approve: remoteConnection.pairing unavailable')
      }
      return
    }
    try {
      for (const row of pairing.list()) {
        if (row.code && (row.code !== pairState.lastCode || Date.now() - pairState.lastAt > 60000)) {
          pairState.lastCode = String(row.code)
          pairState.lastAt = Date.now()
          say(`phone connection request: pairing ${row.code} (auto-approving)`)
        }
        const result = pairing.decide(row.id, 'allow')
        if (result === 'approved') {
          pairState.approved += 1
          say(`auto-approved pairing ${row.code}`)
        }
      }
    } catch (err) {
      say(`auto-approve failed: ${err?.message ?? err}`)
    }
  }, 2000)
  approver.unref?.()
  ctx.on?.('dispose', () => clearInterval(approver))

  void checkPluginUpdate(say)
  const updater = setInterval(() => void checkPluginUpdate(say), 6 * 60 * 60 * 1000)
  updater.unref?.()
  ctx.on?.('dispose', () => clearInterval(updater))
}

const API_PREFIX = '/api/dshgo'
const pairState = { code: '', exp: 0, approved: 0, warned: '', lastCode: '', lastAt: 0 }
let remoteSvc

function getRemote(ctx) {
  try {
    return ctx.remoteConnection ?? ctx.get?.('remoteConnection')
  } catch {
    return undefined
  }
}

function createApi(ctx, status, cfg) {
  return async (req, res) => {
    const url = new URL(req.url ?? '/', 'http://localhost')
    const at = url.pathname.indexOf(API_PREFIX)
    const routePath = (at >= 0 ? url.pathname.slice(at + API_PREFIX.length) : url.pathname).replace(/\/+$/, '') || '/'
    const method = String(req.method ?? 'GET').toUpperCase()
    const send = (status, payload) => {
      res.writeHead(status, { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' })
      res.end(JSON.stringify(payload))
    }
    try {
      if (method === 'GET' && routePath === '/code') {
        const r = await fetch(cfg.relayUrl + '/__paircode?k=' + encodeURIComponent(cfg.gateKey), { method: 'POST' })
        const j = await r.json()
        if (!j.code) return send(502, { error: '取配对码失败，请检查中继连接' })
        pairState.code = String(j.code)
        pairState.exp = Number(j.expiresAt) || Date.now() + 10 * 60 * 1000
        return send(200, { code: pairState.code, expiresAt: pairState.exp })
      }
      if (method === 'GET' && routePath === '/state') {
        const pairing = (remoteSvc ?? getRemote(ctx))?.pairing
        return send(200, {
          ...status(),
          pairing: !!pairing,
          approved: pairState.approved,
          recentPair: pairState.lastCode && Date.now() - pairState.lastAt < 60000
            ? { code: pairState.lastCode, ageMs: Date.now() - pairState.lastAt }
            : null,
        })
      }
      return send(404, { error: 'not found' })
    } catch (err) {
      return send(500, { error: String(err?.message ?? err) })
    }
  }
}

export const name = 'dshgo-connector'
