import { useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowRight, ArrowUpRight, CheckCircle2, ChevronRight, CircleDot,
  Database, FileDown, Headphones, Layers, Monitor, ShieldCheck, UserRound } from 'lucide-react'
import { Account } from './Account'
import { getEquipment, listEquipment, message, price, type Equipment } from './api'
import './report.css'

const steps = [
  { title: 'Find equipment', icon: Layers, value: 'Customers can compare daily rates before calling Elker.',
    action: 'Choose a category to see only the items in that group.' },
  { title: 'Check the price', icon: Headphones, value: 'Customers and staff can use the same item code and daily price.',
    action: 'Open another item to check its price and item code.' },
  { title: 'Customer account', icon: UserRound, value: 'Customers can view their own profile. Public sign-up gives no staff access.',
    action: 'Try “Check guest access”. It tests privacy without creating an account.' },
]

const rows = [
  ['Browse equipment', 'Visitors can see active items and compare daily rates without signing in.', 'Elker reads the current catalog and leaves out items that staff marked inactive.'],
  ['Find an item', 'Choose a group such as Speakers, then open a product to see its price and code.', 'Elker returns matching items and checks the chosen item again before showing details.'],
  ['Create an account', 'Customers can register with an email and password.', 'Elker checks the information, blocks duplicate emails and saves a protected form of the password.'],
  ['Keep profiles private', 'Customers can sign in, see their own profile and sign out.', 'Elker checks who is signed in. Guests cannot open a profile. Customer accounts have no staff access.'],
]

function Summary() {
  return <section className="summary">
    <h2>What works today</h2>
    <div className="summary-grid">
      <strong>Feature</strong><strong>What customers can do</strong><strong>What Elker does behind the scenes</strong>
      {rows.map(([title, front, back]) => <div key={title}>
        <b>{title}</b><p>{front}</p><p>{back}</p>
      </div>)}
    </div>
    <div className="evidence">
      <CheckCircle2 size={21}/><p><b>54 automated checks passed on 29 December 2026.</b> These covered the catalog, accounts, access rules and how the website exchanges information with Elker.</p>
    </div>
    <h2>What comes next</h2>
    <div className="plan-cards">
      <div><h3>Next · Staff tools</h3><p>Set up staff accounts and let staff update items and prices from a spreadsheet. They should be able to check changes before saving.</p></div>
      <div><h3>Later · Rental requests</h3><p>Customers will send a request and track the reply. Staff will review it. Email updates and an AI equipment guide are also planned.</p></div>
    </div>
    <p className="scope"><b>Design preview only.</b> Favorites, the rental list and preset suggestions use sample data. The site cannot reserve equipment or confirm availability yet.</p>
  </section>
}

function Illustration({ item }: {item: Equipment}) {
  const name = item.name.toLowerCase()
  const photo = name.includes('subwoofer') ? 475495
    : name.includes('speaker') && !name.includes('stand') ? 412319
    : name.includes('moving head') ? 420575
    : name.includes('par light') ? 404358
    : name.includes('wireless handheld') ? 315734
    : name.includes('vocal microphone') ? 105769 : null
  return <span className="illustration">{photo
    ? <img src={'/images/' + photo + '.jpg'} alt="" /> : <Layers size={24}/>}</span>
}

function Catalog({ shop }: { shop: boolean }) {
  const [all, setAll] = useState<Equipment[]>([])
  const [items, setItems] = useState<Equipment[]>([])
  const [choice, setChoice] = useState<Equipment | null>(null)
  const [category, setCategory] = useState<number>()
  const [step, setStep] = useState(0)
  const [busy, setBusy] = useState(true)
  const [error, setError] = useState('')
  const [result, explain] = useState('')
  const activeLoad = useRef(0)
  const groups = [...new Map(all.map(item => [item.category.id, item.category])).values()]
  const current = steps[step]

  async function load(id?: number) {
    const requestId = ++activeLoad.current
    setBusy(true)
    setError('')
    setStep(0)
    setChoice(null)
    setCategory(id)
    explain('')
    try {
      const list = await listEquipment(id)
      if (requestId !== activeLoad.current) return
      if (id == null) setAll(list)
      setItems(list)
      explain(id == null
        ? 'Elker found ' + list.length + ' active items in its catalog. Visitors can see these without an account.'
        : 'Elker checked the category and found ' + list.length + (list.length === 1 ? ' matching item.' : ' matching items.') + ' Other categories are hidden.')
    } catch (e) {
      if (requestId !== activeLoad.current) return
      setItems([])
      setError(message(e))
    } finally { if (requestId === activeLoad.current) setBusy(false) }
  }

  useEffect(() => { void load() }, [])

  async function details(item: Equipment) {
    setStep(1)
    setBusy(true)
    setError('')
    setChoice(null)
    explain('')
    try {
      const data = await getEquipment(item.id)
      setChoice(data)
      explain('Elker checked that ' + data.sku + ' is still listed. ' +
        (data.dailyRate == null ? 'The customer needs to ask for a price.' : 'The current rate is ' + price(data) + '.'))
    } catch (e) { setError(message(e)) }
    finally { setBusy(false) }
  }

  function go(index: number) {
    if (index === 0) void load(category)
    if (index === 1 && items.length) void details(items[0])
    if (index === 2) {
      setError('')
      setStep(2)
      explain('Checking whether this visitor has signed in…')
    }
  }

  return <>
    <div className="steps">
      {steps.map(({title, icon: Icon}, index) =>
        <button key={title} aria-pressed={step === index} disabled={busy || (index === 1 && !items.length)}
          onClick={() => { if (index !== step) go(index) }}><Icon size={18}/>{title}</button>)}
    </div>
    <div className="walkthrough">
      <section className="demo-window">
        {!shop && <div className="eyebrow"><Monitor size={17}/>What the customer sees</div>}
        {step === 2 ? <Account explain={explain}/> : <>
          {error && <div role="alert">{error} <button className="pill dark" onClick={() => load()}>Reload catalog</button></div>}
          {busy && <p role="status">Checking Elker’s catalog…</p>}
          {step === 0 && !error && <>
            <div className="filters">
              <button disabled={busy} aria-pressed={category == null} onClick={() => load()}>All items</button>
              {groups.map(group => <button key={group.id} disabled={busy}
                aria-pressed={group.id === category} onClick={() => load(group.id)}>{group.name}</button>)}
            </div>
            {!busy && <div className="live-items">
              {!items.length && <p>No items are listed here.</p>}
              {items.map(item => <button className="live-item" key={item.id} onClick={() => details(item)}>
                <Illustration item={item}/>
                <span>{item.name}<small>{item.category.name}</small></span>
                <b>{price(item)}</b><ChevronRight size={17}/>
              </button>)}
            </div>}
          </>}
          {step === 1 && choice && <div className="live-detail">
            <button onClick={() => go(0)}><ArrowLeft size={16}/>Back to results</button>
            <div>
              <Illustration item={choice}/>
              <div><small>{choice.category.name} · {choice.sku}</small><h3>{choice.name}</h3>
                <b>{price(choice)}</b></div>
            </div>
            {choice.description && <p>{choice.description}</p>}
            <p>Photos are examples. Contact Elker to confirm the model and available dates.</p>
          </div>}
        </>}
      </section>
      {!shop && <aside>
        <div className="eyebrow"><Database size={16}/>Behind the scenes</div>
        <h3 aria-live="polite">{busy ? 'Checking the catalog…' : error || result}</h3>
        <b>Why it matters</b><p>{current.value}</p>
        <div className="tip"><CircleDot size={17}/>{current.action}</div>
        <button className="pill" disabled={busy} onClick={() => go(step === 0 && !items.length ? 2 : (step + 1) % 3)}>
          {step === 2 ? 'Back to catalog' : step === 1 || !items.length ? 'Try customer accounts' : 'Open first item'}<ArrowRight size={17}/>
        </button>
      </aside>}
    </div>
  </>
}

export default function Report({shop}: {shop: boolean}) {
  return <div className={'report wrap' + (shop ? ' shop' : '')}>
    <header>
      <a className="brand" href="#report"><img src="/mark.svg" alt="" />ELKER</a>
      <div className="report-actions">
        <a href={shop ? '#report' : '#catalog'}>{shop ? 'Project report' : 'Customer view'}<ArrowUpRight size={16}/></a>
        <a href="#preview">Design preview<ArrowUpRight size={16}/></a>
        {!shop && <button className="pill dark" onClick={() => window.print()}><FileDown size={17}/>Print / PDF</button>}
      </div>
      <span className="paper-only">Project update · 29 December 2026</span>
    </header>
    <main>
      <div className="report-banner">
        <div className="eyebrow">{shop ? 'Elker · Riga, Latvia' : 'Project update · 29 December 2026'}</div>
        <h1>{shop ? 'Equipment rental' : 'Rental website progress'}</h1>
        <p>{shop ? 'Compare daily rates and manage your account. Photos are examples.'
          : 'Customers can browse equipment, check daily prices and manage an account. Booking is the next major customer feature.'}</p>
      </div>
      <div className="interactive"><Catalog shop={shop}/></div>
      {!shop && <Summary/>}
    </main>
    <footer><span>Elker · Equipment rental</span><span><ShieldCheck size={16}/>Local demonstration · No bookings</span></footer>
  </div>
}
