import { useEffect, useRef, useState } from 'react'
import {
  ArrowDownUp, ArrowLeft, ArrowRight, ArrowUpRight, ChevronDown, Disc3, Heart,
  LayoutGrid, MapPin, Menu, MicVocal, Minus, Plus, Search, ShoppingBag,
  Sparkles, Speaker, Spotlight, Wind, X,
} from 'lucide-react'
import { categories, products, searchCatalog, type Category, type Product } from './catalog'
import { Guide, Help } from './Guide'

const icons = [LayoutGrid, Speaker, Spotlight, Disc3, MicVocal, Wind]
const slides = [
  { image: 'stage', title: 'Sound & lighting', line: 'for every event', action: 'Help me choose' },
  { image: 'crowd', title: 'Take control', line: 'of the dance floor', action: 'Explore DJ gear', category: 'DJ gear' },
  { image: 'lights', title: 'Set the mood', line: 'with lighting', action: 'Explore lighting', category: 'Lighting' },
] as const

type View = 'Rental list' | 'Favorites' | 'How it works' | 'FAQ' | 'Equipment guide' | 'Menu' | Product
type Quantities = Record<number, number>

function useLocalList(name: string) {
  const key = 'elker-preview-' + name
  const [values, setValues] = useState<Quantities>(() => {
    try {
      const data = JSON.parse(localStorage.getItem(key) || '{}')
      return Object.fromEntries(products.filter(({ id }) =>
        Number.isSafeInteger(data[id]) && data[id] > 0
      ).map(({ id }) => [id, data[id]]))
    } catch { return {} }
  })
  useEffect(() => {
    try { localStorage.setItem(key, JSON.stringify(values)) }
    catch { /* The preview also works in memory when storage is disabled. */ }
  }, [key, values])
  return [values, setValues] as const
}

function Photo({ item }: { item: Product }) {
  return <img className="product-photo" src={'/images/' + item.id + '.jpg'} alt={item.type} />
}

export default function App() {
  const [slide, setSlide] = useState(0)
  const [category, setCategory] = useState<Category>('All equipment')
  const [query, setQuery] = useState('')
  const [order, setOrder] = useState('featured')
  const [favorites, setFavorites] = useLocalList('favorites')
  const [bag, setBag] = useLocalList('bag')
  const [view, setView] = useState<View | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const hero = slides[slide]
  const results = searchCatalog(query, category, order)
  const selected = products.filter(item => bag[item.id])
  const count = selected.reduce((sum, item) => sum + bag[item.id], 0)
  const daily = selected.reduce((sum, item) => sum + item.rate * bag[item.id], 0)
  const saved = products.filter(item => favorites[item.id])

  useEffect(() => {
    const element = dialog.current!
    if (view === null) element.close()
    else {
      element.showModal()
      element.scrollTop = 0
      element.querySelector('button')?.focus()
    }
  }, [view])

  function browse(next: Category = 'All equipment') {
    setView(null)
    setCategory(next)
    setQuery('')
    document.getElementById('equipment')?.scrollIntoView()
  }

  function adjust(item: Product, change: number) {
    setBag(old => ({ ...old, [item.id]: Math.max(0, (old[item.id] || 0) + change) }))
    setView('Rental list')
  }

  function favorite(item: Product) {
    const active = !!favorites[item.id]
    return <button className="favorite circle" aria-label={'Favorite ' + item.name} aria-pressed={active}
      onClick={() => setFavorites({ ...favorites, [item.id]: active ? 0 : 1 })}>
      <Heart size={19} fill={active ? 'currentColor' : 'none'} />
    </button>
  }

  const links = <>
    <a href="#equipment" onClick={() => setView(null)}>Equipment</a>
    <button onClick={() => setView('How it works')}>How it works</button>
    <button onClick={() => setView('FAQ')}>FAQ</button>
    <a href="#report">Project report</a>
  </>

  return <>
    <header className="wrap">
      <a className="brand" href="#preview" aria-label="Elker home"><img src="/mark.svg" alt="" />ELKER</a>
      <nav>{links}</nav>
      <div className="actions">
        <button className="saved" aria-label={'Favorites, ' + saved.length} onClick={() => setView('Favorites')}>
          <Heart size={23} />{saved.length > 0 && <span>{saved.length}</span>}
        </button>
        <button className="pill dark" aria-label={'Rental list, ' + count} onClick={() => setView('Rental list')}>
          <ShoppingBag size={18} /><span>Rental list</span><b>{count}</b>
        </button>
        <button className="menu" aria-label="Menu" onClick={() => setView('Menu')}><Menu /></button>
      </div>
    </header>
    <main className="wrap">
      <a className="preview-label" href="#report">Design preview · Sample data · Return to project report <ArrowUpRight size={16}/></a>
      <section className={'hero ' + hero.image} aria-label="Rental highlights">
        <img key={hero.image} src={'/images/' + hero.image + '.jpg'} alt="" />
        <div className="copy" aria-live="polite">
          <div className="location"><MapPin size={16}/>Riga, Latvia</div>
          <h1>{hero.title}<br/>{hero.line}<span>.</span></h1>
          <button className="pill" onClick={() =>
            'category' in hero ? browse(hero.category) : setView('Equipment guide')}>
            {slide === 0 && <Sparkles size={19} />}{hero.action}<ArrowUpRight size={18} />
          </button>
        </div>
        <div className="carousel">
          <div className="dots">{slides.map((entry, i) =>
            <button key={entry.image} aria-label={'Show slide ' + (i + 1)} aria-pressed={slide === i}
              onClick={() => setSlide(i)} />)}</div>
          <button className="circle" aria-label="Previous slide"
            onClick={() => setSlide((slide + slides.length - 1) % slides.length)}><ArrowLeft /></button>
          <button className="circle" aria-label="Next slide"
            onClick={() => setSlide((slide + 1) % slides.length)}><ArrowRight /></button>
        </div>
      </section>
      <section id="equipment" aria-label="Equipment catalog">
        <div className="catalog-title">
          <h2>Equipment catalog</h2>
          <label className="search"><Search size={20} />
            <input type="search" aria-label="Search equipment" placeholder="Search equipment..."
              value={query} onChange={event => setQuery(event.target.value)} />
          </label>
        </div>
        <div className="toolbar">
          <div className="categories">
            {categories.map((name, i) => {
              const Icon = icons[i]
              return <button key={name} className="pill" aria-pressed={category === name}
                onClick={() => setCategory(name)}><Icon size={18} />{name}</button>
            })}
          </div>
          <label className="sort">
            <ArrowDownUp size={17} />
            <span>{order === 'featured' ? 'Sort by' : order === 'low' ? 'Price: low first' : 'Price: high first'}</span>
            <ChevronDown size={16} />
            <select aria-label="Sort by" value={order} onChange={e => setOrder(e.target.value)}>
              <option value="featured">Featured</option>
              <option value="low">Price: low to high</option>
              <option value="high">Price: high to low</option>
            </select>
          </label>
        </div>
        <div className="grid">
          {results.map(item => <article key={item.id}>
            <button className="details" onClick={() => setView(item)}>
              <div className="photo"><Photo item={item} /></div>
              <strong>{item.name}</strong>
              <span>{item.type}</span>
            </button>
            {favorite(item)}
            <div className="pricing"><div><strong>€{item.rate}</strong> / day</div>
              <button className="circle add" aria-label={'Add ' + item.name + ' to rental list'}
                onClick={() => adjust(item, 1)}><Plus size={20} /></button>
            </div>
          </article>)}
        </div>
        {!results.length && <div className="empty">
          <p>No equipment matches your search in this category.</p>
          <button className="pill dark" onClick={() => browse()}>Clear filters</button>
        </div>}
      </section>
    </main>
    <footer className="wrap">Elker · Riga, Latvia <span>Preview only · Sample equipment and prices</span></footer>
    <dialog ref={dialog} aria-labelledby="dialog-title" onCancel={() => setView(null)}
      onClick={event => { if (event.target === dialog.current) setView(null) }}>
      <div className="panel">
        <div className="panel-title">
          <h2 id="dialog-title">{typeof view === 'string' ? view : view?.name}</h2>
          <button className="circle" aria-label="Close" onClick={() => setView(null)}><X size={20} /></button>
        </div>
        {view === 'Menu' && <nav>{links}</nav>}
        {view === 'Equipment guide' && <Guide open={setView} />}
        {(view === 'How it works' || view === 'FAQ') && <Help page={view} />}
        {view && typeof view === 'object' && <>
          <div className="photo"><Photo item={view} />{favorite(view)}</div>
          <h3>{view.type}</h3>
          <p>{view.description}</p>
          <div className="pricing"><div><strong>€{view.rate}</strong> / day</div>
            <button className="pill dark" onClick={() => adjust(view, 1)}><Plus size={18} />Add to rental list</button>
          </div>
        </>}
        {(view === 'Rental list' || view === 'Favorites') && <>
          {(view === 'Favorites' ? saved : selected).map(item =>
            <div className="row" key={item.id}>
              <button onClick={() => setView(item)}><Photo item={item} />
                <span>{item.name}<small>€{item.rate} / day</small></span>
              </button>
              {view === 'Favorites' ? favorite(item) : <div className="quantity">
                <button aria-label={'Remove one ' + item.name} onClick={() => adjust(item, -1)}><Minus size={16} /></button>
                {bag[item.id]}
                <button aria-label={'Add one ' + item.name} onClick={() => adjust(item, 1)}><Plus size={16} /></button>
              </div>}
            </div>
          )}
          {view === 'Rental list' && (count > 0 ? <>
            <h3 className="total">Daily estimate <span>€{daily}</span></h3>
            <p>This sample list stays in your browser. It does not reserve equipment.</p>
          </> : <p>Your rental list is empty. Use the + button on any item to add it here.</p>)}
          {view === 'Favorites' && !saved.length && <p>Tap the heart on an item to save it here.</p>}
          <button className="pill dark" onClick={() => setView(null)}>Continue browsing <ArrowRight size={17} /></button>
        </>}
      </div>
    </dialog>
  </>
}
