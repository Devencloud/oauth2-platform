import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { apiRequest, startLogin } from '../services/api'

const AppContext = createContext(null)

function readStoredCart() {
  try {
    const parsed = JSON.parse(localStorage.getItem('cart') || 'null')
    if (parsed && Array.isArray(parsed.items) && parsed.items.length > 0) return parsed
  } catch {
    // Ignore malformed local cart data and start with an empty cart.
  }
  return { items: [] }
}

export function AppProvider({ children }) {
  const [user, setUser] = useState(null)
  const [authLoading, setAuthLoading] = useState(true)
  const [cart, setCart] = useState(readStoredCart)
  const [continueBarDismissed, setContinueBarDismissed] = useState(false)

  useEffect(() => {
    const loadSession = async () => {
      try {
        const response = await apiRequest('/gw/me')
        if (response.ok) {
          const data = await response.json()
          setUser(data.claims || null)
        } else if (response.status !== 401) {
          console.error('Could not check the current session:', response.status)
        }
      } catch (error) {
        console.error('Could not reach the gateway:', error)
      } finally {
        setAuthLoading(false)
      }
    }
    loadSession()
  }, [])

  useEffect(() => {
    if (cart.items.length > 0) localStorage.setItem('cart', JSON.stringify(cart))
    else localStorage.removeItem('cart')
  }, [cart])

  const addItem = useCallback((restaurant, menuItem) => {
    let current = cart
    if (current.items.length > 0 && current.restaurantId !== restaurant.id) {
      const shouldReplace = window.confirm(
        `Your cart has items from ${current.restaurantName}. Replace cart?`,
      )
      if (!shouldReplace) return
      current = { items: [] }
    }

    const existing = current.items.find((item) => item.menuItemId === menuItem.id)
    const items = existing
      ? current.items.map((item) => item.menuItemId === menuItem.id
          ? { ...item, quantity: item.quantity + 1 }
          : item)
      : [...current.items, {
          menuItemId: menuItem.id,
          name: menuItem.name,
          price: menuItem.price,
          quantity: 1,
          selected: true,
        }]

    setCart({ restaurantId: restaurant.id, restaurantName: restaurant.name, items })
    setContinueBarDismissed(false)
  }, [cart])

  const setItemQuantity = useCallback((menuItemId, quantity) => {
    setCart((current) => {
      const items = quantity <= 0
        ? current.items.filter((item) => item.menuItemId !== menuItemId)
        : current.items.map((item) => item.menuItemId === menuItemId ? { ...item, quantity } : item)
      return items.length ? { ...current, items } : { items: [] }
    })
  }, [])

  const toggleItemSelected = useCallback((menuItemId) => {
    setCart((current) => ({
      ...current,
      items: current.items.map((item) => item.menuItemId === menuItemId
        ? { ...item, selected: !item.selected }
        : item),
    }))
  }, [])

  const removeItems = useCallback((menuItemIds) => {
    const ids = new Set(menuItemIds)
    setCart((current) => {
      const items = current.items.filter((item) => !ids.has(item.menuItemId))
      return items.length ? { ...current, items } : { items: [] }
    })
  }, [])

  const totalQuantity = cart.items.reduce((sum, item) => sum + item.quantity, 0)
  const selectedItems = cart.items.filter((item) => item.selected)
  const selectedQuantity = selectedItems.reduce((sum, item) => sum + item.quantity, 0)
  const selectedTotal = selectedItems.reduce((sum, item) => sum + item.price * item.quantity, 0)

  const value = useMemo(() => ({
    user,
    setUser,
    authLoading,
    cart,
    totalQuantity,
    selectedItems,
    selectedQuantity,
    selectedTotal,
    continueBarDismissed,
    setContinueBarDismissed,
    addItem,
    setItemQuantity,
    toggleItemSelected,
    removeItems,
    startLogin,
  }), [
    user, authLoading, cart, totalQuantity, selectedItems, selectedQuantity,
    selectedTotal, continueBarDismissed, addItem, setItemQuantity,
    toggleItemSelected, removeItems,
  ])

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>
}

export function useApp() {
  const context = useContext(AppContext)
  if (!context) throw new Error('useApp must be used inside AppProvider')
  return context
}
