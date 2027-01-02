/**
 * dshgo-connector — browser half: 设置页里的「DSHGO 手机配对」面板。
 * 面板只展示一个 6 位数字配对码：手机 DSHGO 输入这个码后自动进入连接页，
 * 主机插件在配对码有效期内自动批准 DSH 的配对请求，无需在电脑上再点一次。
 */
window.__ModuleLoader__.load({
  id: 'dshgo-connector',
  factory(require) {
    const React = require('react')
    const h = React.createElement
    const API = '/api/dshgo'

    const CSS = `
      .dshgo-panel { background: radial-gradient(120% 120% at 0% 0%, #16233f 0%, #0b1220 60%, #070b14 100%); color: #e6edf7; border-radius: 16px; padding: 20px 22px; border: 1px solid #1f2f52; box-shadow: 0 10px 40px rgba(3, 10, 25, .55); font-family: ui-sans-serif, system-ui, -apple-system, 'Segoe UI', sans-serif; }
      .dshgo-title { margin: 0 0 4px; font-size: 16px; font-weight: 700; letter-spacing: .5px; }
      .dshgo-sub { margin: 0 0 16px; font-size: 12px; color: #8aa0c6; }
      .dshgo-code-card { position: relative; border-radius: 14px; padding: 18px 20px; background: linear-gradient(135deg, rgba(77,107,254,.22), rgba(143,229,255,.10)); border: 1px solid rgba(143,229,255,.35); box-shadow: inset 0 0 28px rgba(77,107,254,.25); margin-bottom: 14px; display: flex; flex-direction: column; align-items: center; text-align: center; }
      @media (prefers-color-scheme: light) {
        .dshgo-panel { background: linear-gradient(135deg, #f6f9ff 0%, #e9f0ff 100%); color: #12244d; border-color: #cddaf5; box-shadow: 0 8px 28px rgba(30, 60, 120, .12); }
        .dshgo-sub, .dshgo-meta, .dshgo-note { color: #5a6b8c; }
        .dshgo-code-card { background: linear-gradient(135deg, rgba(77,107,254,.14), rgba(143,229,255,.18)); border-color: rgba(77,107,254,.35); box-shadow: inset 0 0 24px rgba(77,107,254,.12); }
        .dshgo-code-card::before { background: none; }
        .dshgo-code-label { color: #3a56c7; }
        .dshgo-code { color: #12244d; text-shadow: 0 0 14px rgba(77,107,254,.35); }
      }
      .dshgo-code-card::before { content: ''; position: absolute; inset: 0; border-radius: 14px; background: repeating-linear-gradient(90deg, rgba(143,229,255,.05) 0 1px, transparent 1px 14px); pointer-events: none; }
      .dshgo-code-label { font-size: 11px; letter-spacing: 1.5px; text-transform: uppercase; color: #8fe5ff; margin-bottom: 8px; }
      .dshgo-code { font-family: 'JetBrains Mono', ui-monospace, 'Cascadia Mono', Consolas, monospace; font-size: 34px; font-weight: 700; letter-spacing: 10px; color: #ffffff; text-shadow: 0 0 18px rgba(143,229,255,.75), 0 0 44px rgba(77,107,254,.55); }
      .dshgo-code-empty { opacity: .45; }
      .dshgo-row { display: flex; align-items: center; gap: 12px; margin-top: 12px; }
      .dshgo-btn { border: 0; border-radius: 10px; padding: 8px 16px; font-size: 13px; font-weight: 600; cursor: pointer; color: #fff; background: linear-gradient(135deg, #4D6BFE, #6f8dff); box-shadow: 0 4px 18px rgba(77,107,254,.45); transition: transform .12s ease, box-shadow .12s ease; }
      .dshgo-btn:hover { transform: translateY(-1px); box-shadow: 0 6px 22px rgba(77,107,254,.6); }
      .dshgo-btn:disabled { opacity: .6; cursor: default; transform: none; }
      .dshgo-err { color: #ff8a8a; font-size: 12px; margin-top: 8px; }
      .dshgo-hint { font-size: 12px; color: #8aa0c6; line-height: 1.7; margin: 0; text-align: center; }
      .dshgo-meta { font-size: 11px; color: #7b8fb3; margin-top: 8px; text-align: center; }
      .dshgo-note { font-size: 12px; color: #9fb4d6; margin-top: 8px; text-align: center; }
      .dshgo-alert { margin-top: 10px; padding: 10px 12px; border-radius: 10px; background: rgba(255,180,84,.14); border: 1px solid rgba(255,180,84,.55); color: #ffcf8a; font-size: 12px; line-height: 1.6; text-align: center; }
    `

    function Panel() {
      const [code, setCode] = React.useState('')
      const [codeErr, setCodeErr] = React.useState('')
      const [loading, setLoading] = React.useState(false)
      const [state, setState] = React.useState(null)

      React.useEffect(() => {
        const style = document.createElement('style')
        style.setAttribute('data-plugin', 'dshgo-connector')
        style.textContent = CSS
        document.head.appendChild(style)
        return () => style.remove()
      }, [])

      const fetchCode = React.useCallback(() => {
        setLoading(true)
        setCodeErr('')
        fetch(API + '/code')
          .then((r) => r.json())
          .then((j) => {
            if (j.code) setCode(String(j.code))
            else setCodeErr(j.error || '取配对码失败')
          })
          .catch(() => setCodeErr('取配对码失败'))
          .finally(() => setLoading(false))
      }, [])

      const loadState = React.useCallback(() => {
        fetch(API + '/state')
          .then((r) => r.json())
          .then(setState)
          .catch(() => {})
      }, [])

      React.useEffect(() => {
        fetchCode()
        loadState()
        const timer = setInterval(loadState, 2000)
        return () => clearInterval(timer)
      }, [fetchCode, loadState])

      const approved = Number(state?.approved || 0)
      const status = !state
        ? '正在检查主机配对服务…'
        : state.pairing === false
          ? 'DSH 配对服务未就绪，手机暂时无法自动批准'
          : approved > 0
            ? '已自动批准 ' + approved + ' 台设备，手机几秒内即可进入会话'
            : '主机自动批准已开启：手机输入上面的码即可直接进入会话'

      return h(
        'div',
        { className: 'dshgo-panel' },
        h('h3', { className: 'dshgo-title' }, 'DSHGO 手机配对'),
        h('p', { className: 'dshgo-sub' }, 'AUTO SYNC · 134 RELAY · 6-DIGIT PAIR CODE'),
        h(
          'div',
          { className: 'dshgo-code-card' },
          h('div', { className: 'dshgo-code-label' }, 'PAIR CODE'),
          h(
            'div',
            { className: 'dshgo-code' + (code ? '' : ' dshgo-code-empty') },
            code ? code.split('').join(' ') : '· · · · · ·'
          ),
          codeErr ? h('div', { className: 'dshgo-err' }, codeErr) : null,
          h(
            'div',
            { className: 'dshgo-row', style: { justifyContent: 'center' } },
            h(
              'button',
              { className: 'dshgo-btn', onClick: fetchCode, disabled: loading },
              loading ? '生成中…' : '换一个码'
            )
          ),
          h('div', { className: 'dshgo-meta' }, '10 分钟内有效')
        ),
        h('p', { className: 'dshgo-hint' }, '在手机 DSHGO 首页的「配对码」框里输入上面这 6 位数字，点「配对」即可自动进入会话。'),
        h('div', { className: 'dshgo-note' }, status),
        state && state.recentPair
          ? h(
              'div',
              { className: 'dshgo-alert' },
              '有设备正在连接：配对码 ' + state.recentPair.code + '（已自动批准）。若不是本人操作，请点「换一个码」并检查谁在用你的手机。'
            )
          : null
      )
    }

    return {
      inject: ['slots'],
      name: 'dshgo-connector',
      apply(ctx) {
        ctx.slots.inject('settings.section', () =>
          ctx.slots.register(
            { name: 'settings.section', id: 'dshgo-connector', order: 45, label: () => 'DSHGO 手机配对' },
            Panel
          )
        )
      },
    }
  },
})
