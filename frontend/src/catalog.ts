export const categories = ['All equipment', 'Sound', 'Lighting', 'DJ gear', 'Microphones', 'Effects'] as const
export type Category = typeof categories[number]

export type Product = {
  id: number
  name: string
  category: Exclude<Category, 'All equipment'>
  type: string
  rate: number
  description: string
}

// Local examples for exploring the design. IDs correspond to the preview photos.
export const products: Product[] = [
  { id: 412319, name: 'QSC K12.2', category: 'Sound', type: 'Powered PA speaker', rate: 49,
    description: 'A portable speaker for music, speeches and live sets. Pair two for a wider stereo setup.' },
  { id: 420575, name: 'Stairville BSW-100', category: 'Lighting', type: 'LED moving head', rate: 35,
    description: 'A moving light that can switch between sharp beams and a soft wash of colour on stage.' },
  { id: 491090, name: 'Hercules Inpulse 500', category: 'DJ gear', type: 'DJ controller', rate: 39,
    description: 'A two-deck DJ controller for mixing tracks from your laptop. Add headphones to preview your next track.' },
  { id: 105769, name: 'Shure SM58 S', category: 'Microphones', type: 'Dynamic vocal microphone', rate: 9,
    description: 'A handheld wired microphone with an on/off switch for singing, speeches and event hosts.' },
  { id: 333823, name: 'Yamaha MG10XU', category: 'Sound', type: 'Audio mixer', rate: 25,
    description: 'Mix microphones and instruments together and adjust the level of each input for a live show.' },
  { id: 404358, name: 'Stairville Retro Flat PAR', category: 'Lighting', type: 'LED stage light', rate: 19,
    description: 'A slim LED fixture for adding colour to walls, backdrops and small stages.' },
  { id: 379291, name: 'Sennheiser HD 25', category: 'DJ gear', type: 'DJ headphones', rate: 12,
    description: 'Lightweight on-ear headphones for checking the next track while the current song is playing.' },
  { id: 326263, name: 'Stairville Hz-200', category: 'Effects', type: 'Compact hazer', rate: 29,
    description: 'Adds a fine haze to help light beams stand out. Check with your venue before using haze.' },
  { id: 475495, name: 'QSC KS118', category: 'Sound', type: 'Powered subwoofer', rate: 59,
    description: 'Adds deep bass to a PA system for dance music and live shows.' },
  { id: 315734, name: 'Shure BLX24/SM58', category: 'Microphones', type: 'Wireless microphone set', rate: 29,
    description: 'A wireless handheld mic and receiver for presenters and performers who move around the stage.' },
  { id: 305148, name: 'Stairville AF-150', category: 'Effects', type: 'Fog machine', rate: 24,
    description: 'Creates bursts of fog for stage reveals. Check with your venue before using fog.' },
  { id: 577721, name: 'RØDE NT1 Signature', category: 'Microphones', type: 'Studio microphone', rate: 22,
    description: 'A condenser microphone for recording vocals and spoken audio in a quiet room.' },
]

export function searchCatalog(query: string, category: Category, order: string) {
  const result = products.filter(item =>
    (category === 'All equipment' || item.category === category) &&
    [item.name, item.type, item.category].join(' ').toLowerCase().includes(query.trim().toLowerCase())
  )
  if (order === 'low') result.sort((a, b) => a.rate - b.rate)
  if (order === 'high') result.sort((a, b) => b.rate - a.rate)
  return result
}
