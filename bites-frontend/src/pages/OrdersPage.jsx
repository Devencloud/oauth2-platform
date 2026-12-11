import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { apiRequest, getFriendlyError } from '../services/api'

function formatDate(value) {
  return new Date(value).toLocaleString(undefined, {
    day: 'numeric', month: 'short', year: 'numeric',
    hour: 'numeric', minute: '2-digit',
  })
}

export default function OrdersPage() {
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    apiRequest('/api/orders', {}, () => {
      localStorage.setItem('postLoginRedirect', '/orders')
      window.location.href = 'http://localhost:8081/oauth2/authorization/gateway'
    })
      .then(async (response) => {
        if (response.status === 401) return
        if (!response.ok) throw new Error(getFriendlyError(response.status))
        const data = await response.json()
        if (active) setOrders(data)
      })
      .catch((err) => { if (active) setError(err.message || 'Could not load your orders.') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  return (
    <main className="page-container inner-page orders-page">
      <Link to="/" className="back-link">BACK TO BITES</Link>
      <div className="page-title-row"><div><div className="eyebrow muted-eyebrow">THE GOOD MEMORIES</div><h1>Your <em>orders.</em></h1><p>Every great bite deserves a little replay.</p></div></div>
      {loading && <div className="page-loading"><span className="loader" />Gathering your orders…</div>}
      {error && <div className="error-panel"><span>!</span><div><strong>We couldn’t load your orders.</strong><p>{error}</p></div></div>}
      {!loading && !error && orders.length === 0 && <div className="empty-state orders-empty"><span>✳</span><h2>You have no orders yet</h2><p>Your next favourite meal is just around the corner.</p><Link className="primary-link-button" to="/">Find something tasty <span>→</span></Link></div>}
      {!loading && !error && orders.length > 0 && <div className="orders-list">{orders.map((order) => (
        <article className="order-card" key={order.id}>
          <div className="order-card-top"><div><span className="cart-label">ORDER NUMBER</span><h2>#{order.id}</h2></div><div className="order-date">{formatDate(order.createdAt)}</div><span className="order-status"><i /> PLACED</span></div>
          <div className="order-card-items">{order.items.map((item, index) => <div className="order-line" key={`${item.menuItemId}-${index}`}><span>{item.name} <b>× {item.quantity}</b></span><span>₹{(Number(item.unitPrice) * item.quantity).toLocaleString('en-IN')}</span></div>)}</div>
          <div className="order-card-total"><span>TOTAL PAID</span><strong>₹{Number(order.total).toLocaleString('en-IN')}</strong></div>
        </article>
      ))}</div>}
    </main>
  )
}
