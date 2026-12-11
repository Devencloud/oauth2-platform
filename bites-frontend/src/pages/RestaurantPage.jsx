import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useApp } from '../context/AppContext'
import QuantityStepper from '../components/QuantityStepper'
import { apiRequest, getFriendlyError } from '../services/api'

export default function RestaurantPage() {
  const { id } = useParams()
  const { cart, addItem, setItemQuantity } = useApp()
  const [restaurants, setRestaurants] = useState([])
  const [menu, setMenu] = useState([])
  const [loading, setLoading] = useState(true)
  const [notFound, setNotFound] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setNotFound(false)
    setError('')
    Promise.all([apiRequest('/api/restaurants'), apiRequest(`/api/restaurants/${id}/menu`)]).
      then(async ([restaurantsResponse, menuResponse]) => {
        if (menuResponse.status === 404) { if (active) setNotFound(true); return }
        if (!restaurantsResponse.ok) throw new Error(getFriendlyError(restaurantsResponse.status))
        if (!menuResponse.ok) throw new Error(getFriendlyError(menuResponse.status))
        const [restaurantData, menuData] = await Promise.all([restaurantsResponse.json(), menuResponse.json()])
        if (active) { setRestaurants(restaurantData); setMenu(menuData) }
      })
      .catch((err) => { if (active) setError(err.message || 'Could not load this menu.') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id])

  const restaurant = useMemo(() => restaurants.find((item) => String(item.id) === String(id)), [restaurants, id])

  if (loading) return <main className="page-container inner-page"><div className="page-loading"><span className="loader" />Getting the good stuff…</div></main>
  if (notFound || (!error && !restaurant)) return <main className="page-container inner-page"><div className="empty-state"><span>⌁</span><h2>Restaurant not found</h2><p>Looks like this spot isn’t on our menu.</p><Link className="text-link" to="/">Back to all restaurants</Link></div></main>
  if (error) return <main className="page-container inner-page"><div className="error-panel"><span>!</span><div><strong>We couldn’t load this menu.</strong><p>{error}</p><Link className="text-link" to="/">Back to restaurants</Link></div></div></main>

  return (
    <main className="page-container inner-page menu-page">
      <Link to="/" className="back-link">ALL RESTAURANTS</Link>
      <div className="menu-heading">
        <div><div className="eyebrow muted-eyebrow">GOOD CHOICE</div><h1>{restaurant.name}<span>.</span></h1><p>{restaurant.cuisine} <span className="menu-separator">·</span> Made for your cravings.</p></div>
        <div className="menu-heading-stamp">B.<br /><span>MENU</span></div>
      </div>
      <div className="menu-list-heading"><div><h2>On the menu</h2><p>The good stuff, made fresh.</p></div><span>{menu.length} ITEMS</span></div>
      <div className="menu-list">
        {menu.map((item, index) => {
          const cartItem = cart.restaurantId === restaurant.id ? cart.items.find((entry) => entry.menuItemId === item.id) : null
          return (
            <article className="menu-item" key={item.id}>
              <div className={`menu-item-art menu-art-${index % 4}`}><span>{['✳', '◒', '✦', '⌁'][index % 4]}</span><small>BITES PICK</small></div>
              <div className="menu-item-details"><h3>{item.name}</h3><p className="menu-price">₹{Number(item.price).toLocaleString('en-IN')}</p><p className="menu-item-description">A delicious choice for a very good day.</p></div>
              <div className="menu-item-action">{cartItem ? (
                <QuantityStepper compact quantity={cartItem.quantity} onDecrement={() => setItemQuantity(item.id, cartItem.quantity - 1)} onIncrement={() => setItemQuantity(item.id, cartItem.quantity + 1)} />
              ) : <button className="add-button" onClick={() => addItem(restaurant, item)}>ADD <span>+</span></button>}</div>
            </article>
          )
        })}
      </div>
    </main>
  )
}
