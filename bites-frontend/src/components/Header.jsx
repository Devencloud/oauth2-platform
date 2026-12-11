import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useApp } from '../context/AppContext'
import { logout } from '../services/api'

export default function Header() {
  const {
    user,
    authLoading,
    totalQuantity,
    startLogin,
  } = useApp()

  const navigate = useNavigate()
  const [signingOut, setSigningOut] = useState(false)

  const openCart = () => {
    if (authLoading) return

    if (user) {
      navigate('/cart')
    } else {
      startLogin('/cart')
    }
  }

  const signOut = () => {
    if (signingOut) return
    setSigningOut(true) // prevents a double submit
    logout()
  }

  return (
    <header className="site-header">
      <div className="header-inner">

        <Link to="/" className="brand" aria-label="Bites home">
          <span className="brand-mark">b.</span>
          <span>
            bites<span className="brand-period">.</span>
          </span>
        </Link>

        <nav className="header-nav" aria-label="Main navigation">

          {!authLoading && user && (
            <span className="user-email">
              {user.email}
            </span>
          )}

          <button
            type="button"
            className="nav-link cart-nav"
            onClick={openCart}
            disabled={authLoading}
          >
            <span className="nav-icon">⌑</span>
            Cart

            {totalQuantity > 0 && (
              <span className="cart-count">
                {totalQuantity}
              </span>
            )}
          </button>

          {!authLoading && (
            user ? (
              <>
                <Link
                  className="nav-link orders-nav"
                  to="/orders"
                >
                  Orders
                </Link>

                <button
                  type="button"
                  className="nav-link"
                  onClick={signOut}
                  disabled={signingOut}
                >
                  {signingOut ? 'Signing out…' : 'Sign Out'}
                </button>
              </>
            ) : (
              <button
                className="sign-in-button"
                onClick={() => startLogin('/')}
              >
                Sign in
              </button>
            )
          )}

        </nav>
      </div>
    </header>
  )
}