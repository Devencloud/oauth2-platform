export default function QuantityStepper({ quantity, onDecrement, onIncrement, compact = false }) {
  return (
    <div className={`quantity-stepper${compact ? ' quantity-stepper-compact' : ''}`}>
      <button type="button" aria-label="Decrease quantity" onClick={onDecrement}>−</button>
      <span>{quantity}</span>
      <button type="button" aria-label="Increase quantity" onClick={onIncrement}>+</button>
    </div>
  )
}
