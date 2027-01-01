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
      ctx.effect?.(() => server.register({ kind: 'prefix', path: API_PREFIX, auth: 'required', handler: createApi(ctx, cfg) }))
    })
  }
}

const API_PREFIX = '/api/dshgo'

function readBody(req) {
  return new Promise((resolve) => {
    let data = ''
    req.on('data', (chunk) => {
      data += chunk
      if (data.length > 8192) req.destroy()
    })
    req.on('end', () => {
      try {
        resolve(data ? JSON.parse(data) : {})
      } catch {
        resolve({})
      }
    })
  })
}

function createApi(ctx, cfg) {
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
      let remote
      try {
        remote = ctx.remoteConnection ?? ctx.get?.('remoteConnection')
      } catch {
        remote = undefined
      }
      if (method === 'GET' && routePath === '/code') {
        const r = await fetch(cfg.relayUrl + '/__paircode?k=' + encodeURIComponent(cfg.gateKey), { method: 'POST' })
        const j = await r.json()
        return send(200, { code: j.code, expiresAt: j.expiresAt })
      }
      const pairing = remote?.pairing
      if (method === 'GET' && routePath === '/state') {
        return send(200, { port: activePort, tunnel: !!child })
      }
      if (!pairing) return send(200, { requests: [], pairing: false })
      if (method === 'GET' && routePath === '/pairing') return send(200, { requests: pairing.list() })
      if (method === 'POST' && routePath === '/pairing') {
        const body = await readBody(req)
        const id = String(body.id ?? '')
        const decision = body.decision === 'deny' ? 'deny' : 'allow'
        if (!id) return send(400, { error: 'id required' })
        return send(200, { ok: true, result: pairing.decide(id, decision) })
      }
      if (method === 'POST' && routePath === '/pair') {
        const body = await readBody(req)
        const want = String(body.code ?? '').replace(/\D/g, '')
        if (want.length !== 6) return send(400, { ok: false, error: '配对码是 6 位数字' })
        if (!pairing) return send(200, { ok: false, error: 'DSH 配对服务未就绪，请用上方的配对码在手机端连接' })
        const hit = pairing.list().find((r) => String(r.code ?? '').toUpperCase() === want.toUpperCase())
        if (!hit) return send(200, { ok: false, error: '没有找到匹配的配对请求（请让手机先点「申请配对」）' })
        const result = pairing.decide(hit.id, 'allow')
        return send(200, { ok: result === 'approved', result })
      }
      return send(404, { error: 'not found' })
    } catch (err) {
      return send(500, { error: String(err?.message ?? err) })
    }
  }
}

export const name = 'dshgo-connector'
