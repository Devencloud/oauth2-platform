import { useEffect } from 'react'
import { Link, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import Header from './components/Header'
import ContinueBar from './components/ContinueBar'
import ProtectedRoute from './components/ProtectedRoute'
import HomePage from './pages/HomePage'
import RestaurantPage from './pages/RestaurantPage'
import CartPage from './pages/CartPage'
import OrdersPage from './pages/OrdersPage'
import { useApp } from './context/AppContext'

function LoginRedirectHandler() {
  const { user, authLoading } = useApp()
  const location = useLocation()
  const navigate = useNavigate()

  useEffect(() => {
    if (authLoading || !user) return
    const destination = localStorage.getItem('postLoginRedirect')
    if (destination) {
      localStorage.removeItem('postLoginRedirect')
      if (destination !== `${location.pathname}${location.search}`) navigate(destination, { replace: true })
    }
  }, [user, authLoading, location.pathname, location.search, navigate])

  return null
}

function NotFoundPage() {
  return <main className="page-container inner-page"><div className="empty-state"><span>404</span><h2>Well, this is awkward.</h2><p>We couldn’t find the page you were looking for.</p><a className="text-link" href="/">Back to Bites ↗</a></div></main>
}

export default function App() {
  return (
    <>
      <LoginRedirectHandler />
      <Header />
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/restaurants/:id" element={<RestaurantPage />} />
        <Route path="/cart" element={<ProtectedRoute><CartPage /></ProtectedRoute>} />
        <Route path="/orders" element={<ProtectedRoute><OrdersPage /></ProtectedRoute>} />
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
      <ContinueBar />
      <footer className="site-footer"><div className="footer-inner"><Link to="/" className="footer-brand">bites<span>.</span></Link><span>GOOD FOOD. GOOD MOOD.</span><span>MADE WITH A LITTLE EXTRA LOVE ✳</span></div></footer>
    </>
  )
}
