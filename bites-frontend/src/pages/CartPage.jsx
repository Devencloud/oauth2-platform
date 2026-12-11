import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useApp } from '../context/AppContext'
import QuantityStepper from '../components/QuantityStepper'
import { apiRequest, getFriendlyError } from '../services/api'

export default function CartPage() {
  const { cart, selectedItems, selectedQuantity, selectedTotal, setItemQuantity, toggleItemSelected, removeItems, startLogin } = useApp()
  const [placingOrder, setPlacingOrder] = useState(false)
  const [message, setMessage] = useState('')
  const navigate = useNavigate()

  const placeOrder = async () => {
    if (!selectedItems.length || placingOrder) return
    setPlacingOrder(true)
    setMessage('')
    try {
      const response = await apiRequest('/api/orders', {
        method: 'POST',
        body: JSON.stringify({ items: selectedItems.map((item) => ({ menuItemId: item.menuItemId, quantity: item.quantity })) }),
      }, () => startLogin('/cart'))

      if (response.status === 201) {
        removeItems(selectedItems.map((item) => item.menuItemId))
        setMessage('Order placed successfully')
        window.setTimeout(() => navigate('/orders', { replace: true }), 1800)
      } else if (response.status === 400) {
        setMessage('Could not place order. Please check your cart.')
      } else if (response.status === 403) {
        setMessage('Something went wrong, please refresh and try again.')
      } else if (response.status !== 401) {
        setMessage(getFriendlyError(response.status))
      }
    } catch {
      setMessage('We couldn’t reach the server. Please try again.')
    } finally {
      setPlacingOrder(false)
    }
  }

  return (
    <main className="page-container inner-page cart-page">
      <Link to="/" className="back-link">KEEP EXPLORING</Link>
      <div className="page-title-row"><div><div className="eyebrow muted-eyebrow">ALMOST THERE</div><h1>Your <em>basket.</em></h1><p>A few good choices, all in one place.</p></div></div>

      {cart.items.length === 0 ? (
        <div className="empty-state cart-empty"><span>⌁</span><h2>Your cart is empty</h2><p>Looks like you haven’t added anything delicious yet.</p><Link className="primary-link-button" to="/">Explore restaurants <span>→</span></Link></div>
      ) : (
        <>
          <div className="cart-restaurant-heading"><div><span className="cart-label">ORDERING FROM</span><h2>{cart.restaurantName}</h2></div><span className="cart-item-count">{cart.items.length} {cart.items.length === 1 ? 'ITEM' : 'ITEMS'}</span></div>
          <div className="cart-items-list">
            {cart.items.map((item) => (
              <article className={`cart-item${item.selected ? '' : ' cart-item-muted'}`} key={item.menuItemId}>
                <label className="select-control"><input type="checkbox" checked={item.selected} onChange={() => toggleItemSelected(item.menuItemId)} /><span /></label>
                <div className="cart-item-copy"><h3>{item.name}</h3><p>₹{Number(item.price).toLocaleString('en-IN')} <span>per item</span></p></div>
                <QuantityStepper compact quantity={item.quantity} onDecrement={() => setItemQuantity(item.menuItemId, item.quantity - 1)} onIncrement={() => setItemQuantity(item.menuItemId, item.quantity + 1)} />
                <strong className="cart-line-total">₹{(item.price * item.quantity).toLocaleString('en-IN')}</strong>
              </article>
            ))}
          </div>
          {message && <div className={`order-message${message === 'Order placed successfully' ? ' order-message-success' : ''}`}>{message}</div>}
          <div className="cart-bottom-spacer" />
          <section className="cart-summary-bar">
            <div className="summary-inner"><div className="summary-copy"><span className="cart-label">YOUR TOTAL</span><strong>₹{selectedTotal.toLocaleString('en-IN')}</strong><p>{selectedQuantity} {selectedQuantity === 1 ? 'item' : 'items'} selected <span>·</span> Taxes included where applicable</p></div><button className="place-order-button" disabled={selectedItems.length === 0 || placingOrder || message === 'Order placed successfully'} onClick={placeOrder}>{placingOrder ? 'Placing order…' : message === 'Order placed successfully' ? 'Order placed ✓' : 'Place order'} <span>→</span></button></div>
          </section>
        </>
      )}
    </main>
  )
}
