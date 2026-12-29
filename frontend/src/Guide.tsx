import { useState } from 'react'
import { ArrowUpRight } from 'lucide-react'
import { products, type Product } from './catalog'

const examples = [
  { event: 'Party', items: [412319, 491090, 420575],
    tip: 'Start with a speaker and a DJ controller for the music. Add a moving light for the dance floor.' },
  { event: 'Wedding', items: [412319, 315734, 404358],
    tip: 'Use a speaker and a wireless mic for toasts. Add a warm glow to the walls with LED lights.' },
  { event: 'Presentation', items: [315734, 412319, 333823],
    tip: 'Pair a wireless mic with a speaker. A mixer helps when you need audio from a laptop too.' },
  { event: 'Live music', items: [105769, 333823, 412319],
    tip: 'Use a vocal microphone and a mixer to balance voices and instruments through the speaker.' },
]

export function Guide({ open }: { open: (item: Product) => void }) {
  const [example, setExample] = useState(examples[0])
  return <>
    <h3>What are you planning?</h3>
    <div className="choices">
      {examples.map(entry =>
        <button key={entry.event} className="pill" aria-pressed={entry === example}
          onClick={() => setExample(entry)}>{entry.event}</button>
      )}
    </div>
    <p>{example.tip}</p>
    {products.filter(item => example.items.includes(item.id)).map(item =>
      <div key={item.id} className="row">
        <button onClick={() => open(item)}>
          <img className="product-photo" src={'/images/' + item.id + '.jpg'} alt="" />
          <span>{item.name}<small>{item.type} · €{item.rate} / day</small></span>
          <ArrowUpRight size={18} />
        </button>
      </div>
    )}
  </>
}

export function Help({ page }: { page: 'How it works' | 'FAQ' }) {
  if (page === 'How it works') return <>
    <h3>1. Find your gear</h3>
    <p>Browse by category, search for a product or use “Help me choose” for a sample setup.</p>
    <h3>2. Save your picks</h3>
    <p>Select the heart to save a favorite. Use + to add an item to your rental list.</p>
    <h3>3. Review your list</h3>
    <p>Change quantities to see a daily estimate. This preview stops here. No booking is sent.</p>
  </>
  return <>
    <details open><summary>Can I reserve equipment here?</summary>
      <p>This is a design preview. Equipment and prices are examples. Live availability and booking are not connected.</p>
    </details>
    <details><summary>What does the daily estimate include?</summary>
      <p>It adds up the sample rental rates for one day. Delivery and setup are excluded.</p>
    </details>
    <details><summary>Where are my favorites saved?</summary>
      <p>Your browser keeps your favorites and rental list on this device when local storage is enabled.</p>
    </details>
  </>
}
