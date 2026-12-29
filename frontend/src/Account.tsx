import { useEffect, useState, type FormEvent } from 'react'
import { ShieldCheck, UserRound } from 'lucide-react'
import { account, message, profile, type Profile } from './api'

export function Account({ explain }: { explain: (text: string) => void }) {
  const [user, setUser] = useState<Profile | null>(null)
  const [register, setRegister] = useState(false)
  const [busy, setBusy] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let current = true
    profile().then(person => {
      if (!current) return
      setUser(person)
      explain(person ? 'Elker recognised the signed-in customer and returned their profile.'
        : 'Elker checked the visitor’s sign-in status and kept the profile private.')
    }).catch(e => {
      if (current) {
        setError(message(e))
        explain(message(e))
      }
    })
      .finally(() => { if (current) setBusy(false) })
    return () => { current = false }
  }, [explain])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const values = new FormData(form)
    const email = String(values.get('email')).trim()
    const password = String(values.get('password'))
    setBusy(true)
    setError('')
    setNotice('')
    try {
      if (user) {
        await account('logout')
        setUser(null)
        explain('Elker ended the session. The customer needs to sign in again to see their profile.')
        setNotice('You have signed out.')
      } else if (register) {
        await account('register', { email, password })
        setRegister(false)
        setNotice('Account created. Sign in with the same email and password.')
        explain('Elker saved a customer account. It stores a protected version of the password and checks for duplicate emails.')
      } else {
        await account('login', { email, password })
        const person = await profile()
        if (!person) throw new Error()
        setUser(person)
        explain('Elker checked the password and opened the profile for this account. Signing out closes access.')
      }
    } catch (e) {
      setError(message(e))
      explain(message(e))
    } finally {
      const field = form.elements.namedItem('password')
      if (field instanceof HTMLInputElement) field.value = ''
      setBusy(false)
    }
  }

  async function checkGuest() {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      const person = await profile(true)
      if (person) throw new Error()
      setNotice('Check passed. Guests cannot see a profile.')
      explain('We asked for a profile without signing in. Elker refused the request and sent no customer details.')
    } catch {
      setError('We could not confirm guest access. Please check the service.')
      explain('The guest check could not be confirmed.')
    } finally {
      setBusy(false)
    }
  }

  return <form className="account-form" onSubmit={submit}>
    {user ? <>
      <h3><UserRound size={20}/> My profile</h3>
      <p>{user.email}</p>
      <p>{user.role === 'ADMIN' ? 'Administrator' : 'Customer'} · Account #{user.id}</p>
    </> : <>
      <h3>{register ? 'Create a customer account' : 'Sign in to Elker'}</h3>
      <label>Email address<input name="email" type="email" autoComplete="email" maxLength={254} required /></label>
      <label>Password<input name="password" type="password" autoComplete={register ? 'new-password' : 'current-password'}
        minLength={register ? 8 : undefined} required /></label>
      {register && <small>Use at least 8 characters. This saves an account in the local Elker database.</small>}
    </>}
    {error && <p role="alert">{error}</p>}
    {notice && <p role="status">{notice}</p>}
    <div className="auth-buttons">
      <button className="pill dark" disabled={busy}>{user ? 'Sign out' : register ? 'Create account' : 'Sign in'}</button>
      {!user && <button type="button" disabled={busy} onClick={() => {
        setRegister(!register)
        setError('')
        setNotice('')
        explain(register ? 'Elker checks the email and password before showing a personal profile.'
          : 'Elker checks the email, prevents duplicate accounts and gives each new customer standard access.')
      }}>{register ? 'Back to sign in' : 'Create account'}</button>}
    </div>
    <button className="guest-test" type="button" disabled={busy} onClick={checkGuest}>
      <ShieldCheck size={18}/>Check guest access
    </button>
  </form>
}
