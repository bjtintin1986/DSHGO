/**
 * dshgo-connector — keeps the reverse tunnel to the relay alive so the DSHGO
 * Android app reaches this host's Web UI from anywhere.
 */
import { spawn } from 'node:child_process'
import { existsSync } from 'node:fs'
import os from 'node:os'
import path from 'node:path'

const DEFAULTS = {
  enabled: true,
  sshUser: 'administrator',
  sshHost: '134.175.134.173',
  sshKey: path.join(os.homedir(), '.ssh', 'id_ed25519_main'),
  remotePort: 20001,
  localPort: 6528,
  retryMs: 5000,
}

function sshArgs(cfg) {
  return [
    '-N', '-T',
    '-o', 'ServerAliveInterval=20',
    '-o', 'ServerAliveCountMax=3',
    '-o', 'ExitOnForwardFailure=yes',
    '-o', 'StrictHostKeyChecking=no',
    '-i', cfg.sshKey,
    '-R', `${cfg.remotePort}:127.0.0.1:${cfg.localPort}`,
    `${cfg.sshUser}@${cfg.sshHost}`,
  ]
}

export function apply(ctx, config = {}) {
  const cfg = { ...DEFAULTS, ...config }
  const say = (msg) => {
    try {
      console.log(`[dshgo-connector] ${msg}`)
    } catch {
      /* nothing to log to */
    }
  }

  let child = null
  let timer = null
  let stopped = false

  const schedule = (ms) => {
    if (stopped) return
    clearTimeout(timer)
    timer = setTimeout(start, ms)
  }

  const start = () => {
    if (stopped || !cfg.enabled) return
    if (!existsSync(cfg.sshKey)) {
      say(`ssh key not found at ${cfg.sshKey}; set config.sshKey`)
      schedule(60000)
      return
    }
    child = spawn('ssh', sshArgs(cfg), { stdio: 'ignore', windowsHide: true })
    say(`tunnel up: ${cfg.sshHost}:${cfg.remotePort} -> 127.0.0.1:${cfg.localPort}`)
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
    if (child) {
      child.kill()
      child = null
    }
  }

  if (typeof ctx.effect === 'function') {
    ctx.effect(() => {
      start()
      return stop
    })
  } else {
    start()
    ctx.on?.('dispose', stop)
  }
}

export const name = 'dshgo-connector'
