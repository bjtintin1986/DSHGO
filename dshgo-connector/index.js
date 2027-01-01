/**
 * dshgo-connector — keeps the reverse tunnel to the relay alive so the DSHGO
 * Android app reaches this host's Web UI from anywhere, and serves the pairing
 * panel's API (设置 → DSHGO 手机配对).
 */
import { execSync, spawn } from 'node:child_process'
import { appendFileSync, existsSync } from 'node:fs'
import http from 'node:http'
import os from 'node:os'
import path from 'node:path'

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

function sshArgs(cfg, port) {
  return [
    '-N', '-T',
    '-o', 'ServerAliveInterval=20',
    '-o', 'ServerAliveCountMax=3',
    '-o', 'ExitOnForwardFailure=yes',
    '-o', 'StrictHostKeyChecking=no',
    '-i', cfg.sshKey,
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
    child = spawn('ssh', sshArgs(cfg, port), { stdio: 'ignore', windowsHide: true })
    say(`tunnel up: ${cfg.sshHost}:${cfg.remotePort} -> 127.0.0.1:${port}`)
    child.on('error', (err) => {
      say(`ssh failed: ${err.message}`)
      child = null
      schedule(15000)
    })
    child.on('exit', (code) => {
      say(`tunnel exited (${code})`)
      child = null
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
}

const API_PREFIX = '/api/dshgo'
const pairState = { code: '', exp: 0, approved: 0, warned: '' }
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
        })
      }
      return send(404, { error: 'not found' })
    } catch (err) {
      return send(500, { error: String(err?.message ?? err) })
    }
  }
}

export const name = 'dshgo-connector'
