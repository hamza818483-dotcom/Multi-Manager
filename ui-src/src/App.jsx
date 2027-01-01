import { useEffect, useMemo, useState } from 'react'

// Native bridge (Android JS interface). Browser preview te mock data.
const bridge = () => window.Android || null
const mock = ['Muse-01', 'Muse-02', 'Muse-03', 'Muse-04', 'Muse-05']
const mockClaude = ['Claude-01', 'Claude-02']

function loadTags(segment = 'muse') {
  try {
    const b = bridge()
    if (b?.getAccountTags) return JSON.parse(b.getAccountTags(segment))
  } catch (e) { /* ignore */ }
  return {}
}

function loadAccounts(segment = 'muse') {
  try {
    const b = bridge()
    if (b?.getAccountsFor) return JSON.parse(b.getAccountsFor(segment))
    if (segment === 'muse' && b?.getAccounts) return JSON.parse(b.getAccounts())
  } catch (e) { /* ignore */ }
  return segment === 'claude' ? mockClaude : mock
}

const AVATAR_COLORS = ['#3B5BFF', '#7C3AED', '#0891B2', '#16A34A', '#EA580C', '#DB2777', '#0F766E', '#9333EA']

function MuseLogo({ size = 30 }) {
  return (
    <div
      className="shrink-0 overflow-hidden flex items-center justify-center text-white"
      style={{
        width: size, height: size, borderRadius: Math.round(size * 0.3),
        background: 'linear-gradient(135deg,#3B5BFF,#312E81)',
      }}
    >
      <img src="logo.png" alt="Muse" className="w-full h-full object-contain"
        onError={(e) => { e.currentTarget.style.display = 'none' }} />
    </div>
  )
}

function TopBar({ count }) {
  return (
    <header className="sticky top-0 z-40 bg-[#F8FAFC]/95 backdrop-blur-md border-b border-border">
      <div className="mx-auto max-w-[600px] px-3 py-2 flex items-center gap-2">
        <MuseLogo size={30} />
        <span className="font-bold text-[15px] tracking-tight flex-1 truncate min-w-0">Multi Manager</span>
        <span className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded-full border border-border bg-card px-3 text-xs font-bold shadow-sm">
          <span className="w-2 h-2 rounded-full bg-success" /> {count} Accounts
        </span>
      </div>
    </header>
  )
}

function StatCard({ label, value, delay }) {
  return (
    <div className="anim-fade-up min-w-0 rounded-2xl border border-border bg-card px-4 py-3 shadow-sm transition-all hover:-translate-y-0.5 hover:shadow-md"
      style={{ animationDelay: `${delay}ms` }}>
      <div className="text-[11px] font-bold uppercase tracking-wider text-muted-foreground truncate">{label}</div>
      <div className="text-[22px] leading-7 font-extrabold tracking-tight truncate">{value}</div>
    </div>
  )
}

function AccountCard({ name, gmail, index, delay, onOpen, onMenu }) {
  const num = (name.match(/(\d+)\s*$/) || [])[1] || String(index + 1)
  const color = AVATAR_COLORS[index % AVATAR_COLORS.length]
  return (
    <div
      role="button" tabIndex={0}
      onClick={() => onOpen(name)}
      onKeyDown={(e) => e.key === 'Enter' && onOpen(name)}
      className="anim-fade-up group relative flex min-w-0 flex-col gap-3 rounded-2xl border border-border bg-card p-4 shadow-sm cursor-pointer select-none
        transition-all duration-200 hover:-translate-y-1 hover:shadow-lg hover:border-primary/30 active:scale-[0.98]"
      style={{ animationDelay: `${delay}ms`, minHeight: 132 }}
    >
      <div className="flex items-start justify-between gap-2 min-w-0">
        <div className="w-12 h-12 rounded-full flex items-center justify-center shrink-0 transition-transform duration-200 group-hover:scale-105"
          style={{ background: '#EEF1FF' }}>
          <span className="text-[17px] font-extrabold" style={{ color }}>{num}</span>
        </div>
        <button
          aria-label={`${name} options`}
          onClick={(e) => { e.stopPropagation(); onMenu(name) }}
          className="w-9 h-9 -mr-1 -mt-1 rounded-full flex items-center justify-center text-muted-foreground text-lg leading-none
            transition-colors hover:bg-muted hover:text-foreground active:scale-95"
        >⋮</button>
      </div>
      <div className="min-w-0">
        <div className="text-[16px] font-bold tracking-tight truncate">{name}</div>
        {gmail ? (
          <div className="mt-1.5 max-w-full">
            <span className="inline-block max-w-full truncate align-middle rounded-full bg-[#EEF1FF] px-2.5 py-1 text-[11px] font-semibold text-[#3B5BFF]">{gmail}</span>
          </div>
        ) : null}
        <div className="mt-1 flex items-center gap-1.5 text-[12px] font-medium text-muted-foreground whitespace-nowrap overflow-hidden">
          <span className="w-2 h-2 rounded-full bg-success shrink-0" />
          <span className="truncate">Session saved</span>
        </div>
      </div>
    </div>
  )
}

function Sheet({ title, children, onClose }) {
  return (
    <div className="fixed inset-0 z-50">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="anim-slide-up absolute left-0 right-0 bottom-0 mx-auto max-w-[600px] rounded-t-3xl bg-card p-5 pb-7 shadow-xl">
        <div className="mx-auto mb-4 h-1.5 w-12 rounded-full bg-border" />
        <h3 className="text-[17px] font-bold tracking-tight mb-3 truncate">{title}</h3>
        {children}
      </div>
    </div>
  )
}

const primaryBtn = 'h-12 w-full rounded-full bg-primary text-white text-[14px] font-bold shadow-sm transition-all hover:bg-primary-dark hover:shadow-md active:scale-[0.98]'
const ghostBtn = 'h-12 w-full rounded-full border border-border bg-card text-[14px] font-bold shadow-sm transition-all hover:bg-muted active:scale-[0.98]'
const inputCls = 'h-12 w-full rounded-xl border border-border bg-card px-4 text-[15px] outline-none shadow-sm transition-all focus:border-primary focus:ring-2 focus:ring-primary/20'

export default function App() {
  const [segment, setSegment] = useState('muse')
  const [accounts, setAccounts] = useState(() => loadAccounts('muse'))
  const [tags, setTags] = useState(() => loadTags('muse'))
  const [query, setQuery] = useState('')
  const [ram, setRam] = useState('—')
  const [version, setVersion] = useState('')
  const [sheet, setSheet] = useState(null) // {type:'add'|'menu'|'rename'|'delete', name?}
  const [input, setInput] = useState('')

  const refresh = (seg = segment) => { setAccounts(loadAccounts(seg)); setTags(loadTags(seg)) }
  const switchSegment = (seg) => { setSegment(seg); setQuery(''); setAccounts(loadAccounts(seg)); setTags(loadTags(seg)) }

  useEffect(() => {
    const tick = () => {
      try {
        const b = bridge()
        if (b?.getRam) setRam(`${b.getRam()} MB`)
        if (b?.getVersion) setVersion(b.getVersion())
      } catch (e) { /* ignore */ }
    }
    tick()
    const id = setInterval(tick, 3000)
    const onFocus = () => { refresh(); tick() }
    window.addEventListener('focus', onFocus)
    return () => { clearInterval(id); window.removeEventListener('focus', onFocus) }
  }, [])

  const shown = useMemo(
    () => accounts.filter((a) => a.toLowerCase().includes(query.trim().toLowerCase())
      || (tags[a] || '').toLowerCase().includes(query.trim().toLowerCase())),
    [accounts, query, tags],
  )

  const open = (name) => { const b = bridge(); if (b?.openAccountFor) b.openAccountFor(segment, name); else b?.openAccount?.(name) }
  const split = () => { bridge()?.openSplit?.() }

  const doAdd = () => {
    const name = input.trim()
    if (!name) return
    const b = bridge(); if (b?.addAccountFor) b.addAccountFor(segment, name); else b?.addAccount?.(name)
    if (!bridge()) setAccounts((p) => (p.includes(name) ? p : [...p, name]))
    setSheet(null); refresh()
  }
  const doRename = (old) => {
    const name = input.trim()
    if (!name || name === old) { setSheet(null); return }
    const b = bridge(); if (b?.renameAccountFor) b.renameAccountFor(segment, old, name); else b?.renameAccount?.(old, name)
    if (!bridge()) setAccounts((p) => p.map((a) => (a === old ? name : a)))
    setSheet(null); refresh()
  }
  const doDelete = (name) => {
    const b = bridge(); if (b?.deleteAccountFor) b.deleteAccountFor(segment, name); else b?.deleteAccount?.(name)
    if (!bridge()) setAccounts((p) => p.filter((a) => a !== name))
    setSheet(null); refresh()
  }

  const nextName = `${segment === 'claude' ? 'Claude' : 'Muse'}-${String(accounts.length + 1).padStart(2, '0')}`

  return (
    <div className="min-h-[100dvh] bg-background">
      <TopBar count={accounts.length} />
      <main className="mx-auto max-w-[600px] px-4 pt-5 pb-10">
        {/* Hero strip: Muse logo + title, fb home moto clean */}
        <div className="anim-fade-up flex items-center gap-3 mb-5 min-w-0">
          <MuseLogo size={48} />
          <div className="min-w-0">
            <h1 className="text-[20px] leading-6 font-extrabold tracking-tight truncate">{segment === 'claude' ? 'Multi Claude' : 'Multi Muse'}</h1>
            <p className="text-[13px] text-muted-foreground truncate">{segment === 'claude' ? 'Claude account — Continue with Google login' : 'Sob account ek app e — session saved'}</p>
          </div>
        </div>

        <div className="anim-fade-up grid grid-cols-2 gap-1 rounded-full border border-border bg-muted p-1 mb-5" role="tablist" aria-label="Segment">
          {[['muse', 'Multi Muse'], ['claude', 'Multi Claude']].map(([seg, label]) => (
            <button key={seg} role="tab" aria-selected={segment === seg}
              onClick={() => switchSegment(seg)}
              className={`h-11 rounded-full text-[14px] font-bold truncate transition-all active:scale-[0.98] ${segment === seg ? 'bg-primary text-white shadow-sm' : 'text-muted-foreground hover:text-foreground'}`}>
              {label}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-3 gap-2.5 mb-5">
          <StatCard label="Accounts" value={accounts.length} delay={0} />
          <StatCard label="App RAM" value={ram} delay={60} />
          <StatCard label="Session" value="Saved" delay={120} />
        </div>

        <div className="anim-fade-up relative mb-6" style={{ animationDelay: '140ms' }}>
          <span className="absolute left-4 top-1/2 -translate-y-1/2 text-muted-foreground text-[16px]">⌕</span>
          <input
            value={query} onChange={(e) => setQuery(e.target.value)}
            placeholder="Account search koro..."
            className={`${inputCls} pl-11`}
          />
        </div>

        <h2 className="text-xs font-bold uppercase tracking-wider text-muted-foreground mb-3.5">Accounts</h2>
        {shown.length === 0 ? (
          <div className="rounded-2xl border border-border bg-card p-8 text-center shadow-sm">
            <p className="text-[14px] font-semibold">Kono account mile nai</p>
            <p className="text-[13px] text-muted-foreground mt-1">Search change kore dekho, ba notun account add koro.</p>
          </div>
        ) : (
          <div className="grid grid-cols-2 gap-2.5">
            {shown.map((name, i) => (
              <AccountCard key={name} name={name} gmail={tags[name]} index={accounts.indexOf(name)}
                delay={160 + i * 50} onOpen={open}
                onMenu={(n) => setSheet({ type: 'menu', name: n })} />
            ))}
          </div>
        )}

        <div className="mt-6 flex flex-col gap-2.5">
          {segment === 'muse' && (
            <button onClick={split} className={primaryBtn}>⧉&nbsp; Split View — 2 account eksathe</button>
          )}
          <button onClick={() => { setInput(nextName); setSheet({ type: 'add' }) }} className={ghostBtn}>
            +&nbsp; Add New Account
          </button>
        </div>

        <p className="mt-8 text-center text-[12px] text-muted-foreground">
          Multi Manager{version ? ` v${version}` : ''} · Owner: Amir Hamza Rafi
        </p>
      </main>

      {sheet?.type === 'add' && (
        <Sheet title="Add New Account" onClose={() => setSheet(null)}>
          <input autoFocus value={input} onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && doAdd()} className={inputCls} placeholder="Account name" />
          <div className="mt-4 flex flex-col gap-2.5">
            <button onClick={doAdd} className={primaryBtn}>Add Account</button>
            <button onClick={() => setSheet(null)} className={ghostBtn}>Cancel</button>
          </div>
        </Sheet>
      )}

      {sheet?.type === 'menu' && (
        <Sheet title={sheet.name} onClose={() => setSheet(null)}>
          <div className="flex flex-col gap-2.5">
            <button onClick={() => { const n = sheet.name; setSheet(null); open(n) }} className={primaryBtn}>Open Chat</button>
            <button onClick={() => { setInput(sheet.name); setSheet({ type: 'rename', name: sheet.name }) }} className={ghostBtn}>Rename</button>
            <button onClick={() => setSheet({ type: 'delete', name: sheet.name })}
              className="h-12 w-full rounded-full border border-destructive/30 bg-destructive/10 text-destructive text-[14px] font-bold transition-all hover:bg-destructive/15 active:scale-[0.98]">
              Delete Account
            </button>
            <button onClick={() => setSheet(null)} className={ghostBtn}>Cancel</button>
          </div>
        </Sheet>
      )}

      {sheet?.type === 'rename' && (
        <Sheet title={`Rename ${sheet.name}`} onClose={() => setSheet(null)}>
          <input autoFocus value={input} onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && doRename(sheet.name)} className={inputCls} />
          <div className="mt-4 flex flex-col gap-2.5">
            <button onClick={() => doRename(sheet.name)} className={primaryBtn}>Save</button>
            <button onClick={() => setSheet(null)} className={ghostBtn}>Cancel</button>
          </div>
        </Sheet>
      )}

      {sheet?.type === 'delete' && (
        <Sheet title={`${sheet.name} delete korba?`} onClose={() => setSheet(null)}>
          <p className="text-[13.5px] text-muted-foreground mb-4">Account ta list theke chole jabe. Abar add kore login korte parba.</p>
          <div className="flex flex-col gap-2.5">
            <button onClick={() => doDelete(sheet.name)}
              className="h-12 w-full rounded-full bg-destructive text-white text-[14px] font-bold shadow-sm transition-all hover:shadow-md active:scale-[0.98]">
              Ha, Delete Koro
            </button>
            <button onClick={() => setSheet(null)} className={ghostBtn}>Cancel</button>
          </div>
        </Sheet>
      )}
    </div>
  )
}
