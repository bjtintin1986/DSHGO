/**
 * dshgo-connector — browser half: 设置页里的「DSHGO 手机配对」面板。
 * 面板一打开就向中继取一个 6 位配对码（科技感暗色卡片），手机 DSHGO 输入这个码即可连接；
 * 下方同时列出 DSH 自带的配对请求（可批准/拒绝）。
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
        .dshgo-sub, .dshgo-hint, .dshgo-meta, .dshgo-note { color: #5a6b8c; }
        .dshgo-code-card { background: linear-gradient(135deg, rgba(77,107,254,.14), rgba(143,229,255,.18)); border-color: rgba(77,107,254,.35); box-shadow: inset 0 0 24px rgba(77,107,254,.12); }
        .dshgo-code-card::before { background: none; }
        .dshgo-code-label { color: #3a56c7; }
        .dshgo-code { color: #12244d; text-shadow: 0 0 14px rgba(77,107,254,.35); }
        .dshgo-req { background: #ffffff; border-color: #d3dff7; }
        .dshgo-req-code { color: #2c46b5; text-shadow: none; }
        .dshgo-sep { background: linear-gradient(90deg, rgba(77,107,254,.3), transparent); }
        .dshgo-btn-ghost { color: #3a56c7; border-color: rgba(77,107,254,.4); }
      }
      .dshgo-code-card::before { content: ''; position: absolute; inset: 0; border-radius: 14px; background: repeating-linear-gradient(90deg, rgba(143,229,255,.05) 0 1px, transparent 1px 14px); pointer-events: none; }
      .dshgo-code-label { font-size: 11px; letter-spacing: 1.5px; text-transform: uppercase; color: #8fe5ff; margin-bottom: 8px; }
      .dshgo-code { font-family: 'JetBrains Mono', ui-monospace, 'Cascadia Mono', Consolas, monospace; font-size: 34px; font-weight: 700; letter-spacing: 10px; color: #ffffff; text-shadow: 0 0 18px rgba(143,229,255,.75), 0 0 44px rgba(77,107,254,.55); }
      .dshgo-code-empty { opacity: .45; }
      .dshgo-row { display: flex; align-items: center; gap: 12px; margin-top: 12px; }
      .dshgo-btn { border: 0; border-radius: 10px; padding: 8px 16px; font-size: 13px; font-weight: 600; cursor: pointer; color: #fff; background: linear-gradient(135deg, #4D6BFE, #6f8dff); box-shadow: 0 4px 18px rgba(77,107,254,.45); transition: transform .12s ease, box-shadow .12s ease; }
      .dshgo-btn:hover { transform: translateY(-1px); box-shadow: 0 6px 22px rgba(77,107,254,.6); }
      .dshgo-btn:disabled { opacity: .6; cursor: default; transform: none; }
      .dshgo-btn-ghost { background: transparent; border: 1px solid rgba(143,229,255,.4); color: #8fe5ff; box-shadow: none; }
      .dshgo-btn-ghost:hover { box-shadow: none; background: rgba(143,229,255,.08); }
      .dshgo-err { color: #ff8a8a; font-size: 12px; margin-top: 8px; }
      .dshgo-hint { font-size: 12px; color: #8aa0c6; line-height: 1.7; margin: 0 0 14px; }
      .dshgo-sep { height: 1px; background: linear-gradient(90deg, rgba(143,229,255,.35), transparent); margin: 16px 0 14px; }
      .dshgo-req { display: flex; align-items: center; gap: 12px; border: 1px solid rgba(143,229,255,.25); border-radius: 12px; padding: 12px 14px; margin-bottom: 10px; background: rgba(12, 22, 42, .8); }
      .dshgo-req-code { font-family: 'JetBrains Mono', ui-monospace, Consolas, monospace; font-size: 22px; font-weight: 700; letter-spacing: 5px; color: #8fe5ff; text-shadow: 0 0 12px rgba(143,229,255,.6); }
      .dshgo-meta { font-size: 11px; color: #7b8fb3; margin-top: 2px; }
      .dshgo-empty { font-size: 12px; color: #6f83a6; }
      .dshgo-note { font-size: 12px; color: #9fb4d6; margin-top: 10px; }
    `

    function Panel() {
      const [rows, setRows] = React.useState([])
      const [err, setErr] = React.useState('')
      const [busy, setBusy] = React.useState('')
      const [note, setNote] = React.useState('')
      const [code, setCode] = React.useState('')
      const [codeErr, setCodeErr] = React.useState('')
      const [loading, setLoading] = React.useState(false)
      const [matchCode, setMatchCode] = React.useState('')
      const [matching, setMatching] = React.useState(false)
      const [matchMsg, setMatchMsg] = React.useState('')

      const matchPairCode = () => {
        if (matchCode.length !== 6) {
          setMatchMsg('配对码是 6 位数字')
          return
        }
        setMatching(true)
        setMatchMsg('')
        fetch(API + '/pair', {
          method: 'POST',
          headers: { 'content-type': 'application/json' },
          body: JSON.stringify({ code: matchCode }),
        })
          .then((r) => r.json())
          .then((j) => {
            if (j.ok) {
              setMatchMsg('已匹配并批准，手机几秒内就会登录')
              setMatchCode('')
              load()
            } else setMatchMsg(j.error || '没有匹配到这台手机')
          })
          .catch(() => setMatchMsg('匹配失败，请重试'))
          .finally(() => setMatching(false))
      }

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

      const load = React.useCallback(() => {
        fetch(API + '/pairing')
          .then((r) => r.json())
          .then((j) => {
            setRows(Array.isArray(j.requests) ? j.requests : [])
            setErr('')
          })
          .catch(() => setErr('读取配对请求失败'))
      }, [])

      React.useEffect(() => {
        fetchCode()
        load()
        const timer = setInterval(load, 2000)
        return () => clearInterval(timer)
      }, [fetchCode, load])

      const decide = (id, decision) => {
        setBusy(id)
        setNote('')
        fetch(API + '/pairing', {
          method: 'POST',
          headers: { 'content-type': 'application/json' },
          body: JSON.stringify({ id, decision }),
        })
          .then((r) => r.json())
          .then(() => {
            setNote(decision === 'allow' ? '已批准，手机几秒内会自动登录' : '已拒绝这条请求')
            load()
          })
          .catch(() => setNote('操作失败，请重试'))
          .finally(() => setBusy(''))
      }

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
          h('div', { className: 'dshgo-meta', style: { marginTop: 8 } }, '10 分钟内有效')
        ),
        h('p', { className: 'dshgo-hint' }, '在手机 DSHGO 首页的「配对码」框里输入上面这 6 位数字，点「配对」即可连接。'),
        h(
          'div',
          { className: 'dshgo-row', style: { justifyContent: 'center', marginBottom: 6 } },
          h('input', {
            className: 'dshgo-input',
            value: matchCode,
            onChange: (e) => setMatchCode(String(e.target.value).replace(/\D/g, '').slice(0, 6)),
            placeholder: '输入手机上的 6 位配对码',
            inputMode: 'numeric',
            style: {
              width: 190,
              padding: '8px 12px',
              borderRadius: 10,
              border: '1px solid rgba(143,229,255,.45)',
              background: 'transparent',
              color: 'inherit',
              letterSpacing: 4,
              textAlign: 'center',
              fontFamily: 'ui-monospace, Consolas, monospace',
            },
          }),
          h('button', { className: 'dshgo-btn', onClick: matchPairCode, disabled: matching }, matching ? '匹配中…' : '匹配')
        ),
        matchMsg ? h('div', { className: 'dshgo-note', style: { textAlign: 'center' } }, matchMsg) : null,
        h('div', { className: 'dshgo-sep' }),
        h('div', { className: 'dshgo-code-label', style: { marginBottom: 8 } }, 'DSH 自带配对请求'),
        err ? h('div', { className: 'dshgo-err' }, err) : null,
        rows.length === 0
          ? h('div', { className: 'dshgo-empty' }, '暂无待批准的配对请求（手机在「连接到此 Host」页点「申请配对」后会出现在这里）')
          : rows.map((r) =>
              h(
                'div',
                { key: r.id, className: 'dshgo-req' },
                h(
                  'div',
                  { style: { flex: 1 } },
                  h('div', { className: 'dshgo-req-code' }, String(r.code || '')),
                  h(
                    'div',
                    { className: 'dshgo-meta' },
                    '来源 ' +
                      String(r.sourceIp || '未知') +
                      (r.expiresInMs ? ' · ' + Math.max(0, Math.round(r.expiresInMs / 1000)) + ' 秒后过期' : '')
                  )
                ),
                h(
                  'button',
                  { className: 'dshgo-btn', disabled: busy === r.id, onClick: () => decide(r.id, 'allow') },
                  '批准'
                ),
                h(
                  'button',
                  { className: 'dshgo-btn dshgo-btn-ghost', disabled: busy === r.id, onClick: () => decide(r.id, 'deny') },
                  '拒绝'
                )
              )
            ),
        note ? h('div', { className: 'dshgo-note' }, note) : null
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
