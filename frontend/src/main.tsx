import { StrictMode, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import '@fontsource-variable/dm-sans'
import './styles.css'
import App from './App'
import Report from './Report'

function Website() {
  const [page, setPage] = useState(location.hash)
  useEffect(() => {
    function changePage() {
      setPage(location.hash)
      if (location.hash !== '#equipment') window.scrollTo(0, 0)
    }
    window.addEventListener('hashchange', changePage)
    return () => window.removeEventListener('hashchange', changePage)
  }, [])
  const preview = page === '#preview' || page === '#equipment'
  useEffect(() => {
    document.title = preview ? 'Elker design preview' : page === '#catalog' ? 'Elker rental catalog' : 'Elker rental website progress'
  }, [page, preview])
  return preview ? <App/> : <Report shop={page === '#catalog'}/>
}

createRoot(document.getElementById('root')!).render(
  <StrictMode><Website /></StrictMode>,
)
