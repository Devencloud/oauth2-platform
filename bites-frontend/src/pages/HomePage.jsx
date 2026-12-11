
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { apiRequest, getFriendlyError } from '../services/api'

const restaurantStyles = [
  { tone: 'tone-coral', symbol: '✳', note: 'A little slice of joy' },
  { tone: 'tone-gold', symbol: '⌁', note: 'Big flavour, no fuss' },
  { tone: 'tone-rose', symbol: '✦', note: 'Crispy. Juicy. Happy.' },
  { tone: 'tone-lilac', symbol: '◒', note: 'Made for sharing' },
  { tone: 'tone-sage', symbol: '❋', note: 'Comfort in every bite' },
]

export default function HomePage() {
  const [restaurants, setRestaurants] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    apiRequest('/api/restaurants')
      .then(async (response) => {
        if (!response.ok) {
          throw new Error(getFriendlyError(response.status))
        }

        const data = await response.json()
        if (active) setRestaurants(data)
      })
      .catch((err) => {
        if (active) setError(err.message || 'Could not load restaurants.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  return (
    <main>
      <section className="hero-section">
        <div className="hero-content">
          <div className="eyebrow">
            <span /> GOOD FOOD, GOOD MOOD
          </div>

          <h1>
            Something delicious
            <br />
            <em>is on its way.</em>
          </h1>

          <p>
            Big cravings? Little treat? Find your next favourite bite
            right here.
          </p>

          <a className="hero-scroll" href="#restaurants">
            EXPLORE THE MENU
          </a>
        </div>

        <div className="hero-art" aria-hidden="true">
          <div className="hero-orbit orbit-one" />
          <div className="hero-orbit orbit-two" />

          <div className="hero-sticker sticker-top">
            MADE TO
            <br />
            MAKE YOU
            <br />
            <b>HAPPY</b>
          </div>

          <div className="hero-plate">
            <div className="plate-inner">
              <span className="plate-leaf">✳</span>
              <span className="plate-word">
                BITE
                <br />
                INTO
                <br />
                <i>JOY.</i>
              </span>
              <span className="plate-spark">✦</span>
            </div>
          </div>

          <div className="hero-sticker sticker-bottom">
            FRESH
            <br />
            FINDS
          </div>

          <span className="hero-doodle doodle-one">✳</span>
          <span className="hero-doodle doodle-two">✦</span>
        </div>

        <div className="hero-bottom-note">
          <span>
            {restaurants.length > 0
              ? `${restaurants.length} PLACES TO EXPLORE`
              : 'FRESH FINDS AHEAD'}
          </span>
          <span>GOOD THINGS ARE COOKING</span>
        </div>
      </section>

      <section
        className="restaurant-section page-container"
        id="restaurants"
      >
        <div className="section-heading">
          <div>
            <div className="eyebrow muted-eyebrow">
              THE GOOD STUFF
            </div>

            <h2>
              Pick your <em>pleasure.</em>
            </h2>

            <p>
              Handpicked spots for whatever you’re in the mood for.
            </p>
          </div>

          <span className="section-index">THE BITES COLLECTION</span>
        </div>

        {loading && (
          <div className="loading-grid">
            {[1, 2, 3].map((n) => (
              <div className="skeleton-card" key={n} />
            ))}
          </div>
        )}

        {error && (
          <div className="error-panel">
            <span>!</span>
            <div>
              <strong>We hit a little snag.</strong>
              <p>{error}</p>
            </div>
          </div>
        )}

        {!loading && !error && restaurants.length === 0 && (
          <div className="empty-state">
            <span>✳</span>
            <h3>No restaurants just yet</h3>
            <p>Check back soon for something delicious.</p>
          </div>
        )}

        {!loading && !error && restaurants.length > 0 && (
          <div className="restaurant-grid">
            {restaurants.map((restaurant, index) => {
              const visual =
                restaurantStyles[index % restaurantStyles.length]

              return (
                <Link
                  to={`/restaurants/${restaurant.id}`}
                  className="restaurant-card"
                  key={restaurant.id}
                >
                  <div className={`restaurant-art ${visual.tone}`}>
                    <span className="restaurant-art-symbol">
                      {visual.symbol}
                    </span>

                    <span className="restaurant-art-caption">
                      BITES / CLUB
                    </span>
                  </div>

                  <div className="restaurant-card-info">
                    <div>
                      <h3>{restaurant.name}</h3>
                      <p>{restaurant.cuisine}</p>
                    </div>
                  </div>

                  <span className="restaurant-note">
                    {visual.note}
                  </span>
                </Link>
              )
            })}
          </div>
        )}
      </section>

      <section className="little-note page-container">
        <span className="note-star">✳</span>
        <p>Good food tastes even better when it finds you.</p>

      </section>
    </main>
  )
}
