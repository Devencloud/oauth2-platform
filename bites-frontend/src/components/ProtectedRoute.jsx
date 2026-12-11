import { useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import { useApp } from '../context/AppContext'

export default function ProtectedRoute({ children }) {
  const { user, authLoading, startLogin } = useApp()
  const location = useLocation()
  const destination = `${location.pathname}${location.search}`

  useEffect(() => {
    if (!authLoading && !user) startLogin(destination)
  }, [authLoading, user, destination, startLogin])

  if (authLoading || !user) return <div className="page-loading"><span className="loader" />{authLoading ? 'Checking your session…' : 'Taking you to sign in…'}</div>
  return children
}
