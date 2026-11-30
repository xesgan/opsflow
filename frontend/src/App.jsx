import { useCallback, useEffect, useState } from 'react'
import Login from './components/Login'
import Dashboard from './components/Dashboard'
import { decodeToken } from './auth'
import './App.css'

export default function App() {
  const [session, setSession] = useState(null)

  function handleLogin(response) {
    const claims = decodeToken(response.accessToken)

    setSession({
      token: response.accessToken,
      username: claims.sub,
      roles: claims.roles.filter(role => role.startsWith('ROLE_')),
      expiresAt: claims.exp * 1000,
    })
  }

  const handleLogout = useCallback(() => {
    setSession(null)
  }, [])

  useEffect(() => {
    if (!session) return

    const timeout = setTimeout(
        handleLogout,
        Math.max(0, session.expiresAt - Date.now())
    )

    return () => clearTimeout(timeout)
  }, [session, handleLogout])

  if (!session) {
    return <Login onLogin={handleLogin} />
  }

  return (
      <Dashboard
          session={session}
          onLogout={handleLogout}
      />
  )
}