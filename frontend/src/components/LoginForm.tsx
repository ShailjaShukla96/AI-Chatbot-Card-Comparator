import { useState, type FormEvent } from 'react'

interface LoginFormProps {
  onSubmit: (username: string, password: string) => void
  busy: boolean
  message: string | null
}

export function LoginForm({ onSubmit, busy, message }: LoginFormProps) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    onSubmit(username, password)
  }

  return (
    <form className="panel" onSubmit={handleSubmit}>
      <h2>Sign in (demo account)</h2>
      <label>
        Username
        <input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required />
      </label>
      <label>
        Password
        <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
          autoComplete="current-password" required />
      </label>
      <button type="submit" disabled={busy}>Sign in</button>
      {busy && <p role="status">Signing in...</p>}
      {message && <p role="alert" className="error">{message}</p>}
    </form>
  )
}
