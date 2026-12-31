export default function CreditCardVisual({ type='PLATINUM',maskedNumber='•••• •••• •••• 8241',holder='DEMO CUSTOMER' }) {
  return <div className={'credit-art credit-'+type.toLowerCase()} aria-label={type+' demonstration card'}>
    <div className="credit-top"><strong>SmartCredit</strong><span>{type}</span></div>
    <span className="credit-chip"/>
    <div className="credit-number">{maskedNumber}</div>
    <div className="credit-bottom"><span><small>CARDHOLDER</small>{holder}</span><span>DEMO CARD</span></div>
  </div>
}
