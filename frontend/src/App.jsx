import { useEffect, useState } from 'react'
import Login from './components/Login'
import { decodeToken } from './auth'
import './App.css'

export default function App() {
  const [session, setSession] = useState(null)

  function handleLogin(response) {
    const claims = decodeToken(response.accessToken)

    setSession({
      token: response.accessToken,
      username: claims.sub,
      roles: claims.roles,
      expiresAt: claims.exp * 1000,
    })
  }

  function handleLogout() {
    setSession(null)
  }

  useEffect(() => {
    if (!session) return

    const timeout = setTimeout(
        () => setSession(null),
        Math.max(0, session.expiresAt - Date.now())
    )

    return () => clearTimeout(timeout)
  }, [session])

  if (!session) {
    return <Login onLogin={handleLogin} />
  }

  return (
      <main className="dashboard">
        <header>
          <h1>OpsFlow</h1>
          <button onClick={handleLogout}>Logout</button>
        </header>

        <h2>Welcome, {session.username}</h2>
        <p>Roles: {session.roles.join(', ')}</p>
        <p>You are successfully authenticated.</p>
      </main>
  )
}