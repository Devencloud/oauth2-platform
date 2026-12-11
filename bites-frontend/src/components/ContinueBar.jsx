import { useLocation, useNavigate } from 'react-router-dom'
import { useApp } from '../context/AppContext'

export default function ContinueBar() {
  const { user, cart, totalQuantity, continueBarDismissed, setContinueBarDismissed, startLogin } = useApp()
  const location = useLocation()
  const navigate = useNavigate()
  const visibleRoute = location.pathname === '/' || location.pathname.startsWith('/restaurants/')

  if (!visibleRoute || cart.items.length === 0 || continueBarDismissed) return null

  const continueToCart = () => {
    if (user) navigate('/cart')
    else startLogin('/cart')
  }

  return (
    <div className="continue-bar-wrap">
      <div className="continue-bar">
        <div className="continue-copy">
          <span className="continue-dot" />
          <strong>{totalQuantity} {totalQuantity === 1 ? 'item' : 'items'} added</strong>
          <span className="continue-subtext">Your picks are waiting</span>
        </div>
        <button className="continue-button" onClick={continueToCart}>
          Continue
        </button>
        <button className="continue-close" aria-label="Close cart bar" onClick={() => setContinueBarDismissed(true)}>×</button>
      </div>
    </div>
  )
}
