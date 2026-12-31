import { Landmark, RotateCw, ShieldCheck, Wifi } from 'lucide-react'
import { useRef, useState } from 'react'

function ChipSvg({ light = false }) {
  const gradId = light ? 'chipGradLight' : 'chipGradWarm'
  return (
    <svg className="cc-chip-svg" viewBox="0 0 54 40" fill="none" aria-hidden="true">
      <defs>
        <linearGradient id={gradId} x1="0" y1="0" x2="54" y2="40" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor={light ? '#f5f5f4' : '#f7e9c0'} />
          <stop offset="50%" stopColor={light ? '#d6d3d1' : '#cfa85a'} />
          <stop offset="100%" stopColor={light ? '#a8a29e' : '#8c6928'} />
        </linearGradient>
      </defs>
      <rect
        x="1"
        y="1"
        width="52"
        height="38"
        rx="7"
        fill={`url(#${gradId})`}
        stroke={light ? '#78716c' : '#6b4e18'}
        strokeWidth="1"
        strokeOpacity="0.45"
      />
      <path
        d="M18 1V39M36 1V39M1 14H18M36 14H53M1 26H18M36 26H53"
        stroke={light ? '#57534e' : '#5c4112'}
        strokeWidth="1.2"
        strokeOpacity="0.45"
      />
      <rect
        x="21"
        y="11"
        width="12"
        height="18"
        rx="3"
        stroke={light ? '#57534e' : '#5c4112'}
        strokeWidth="1.2"
        strokeOpacity="0.4"
        fill="none"
      />
    </svg>
  )
}

function GuillochePattern() {
  return (
    <svg className="cc-guilloche" viewBox="0 0 420 264" fill="none" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <circle cx="375" cy="40" r="145" stroke="currentColor" strokeWidth="0.9" />
      <circle cx="375" cy="40" r="118" stroke="currentColor" strokeWidth="0.9" />
      <circle cx="375" cy="40" r="91" stroke="currentColor" strokeWidth="0.9" />
      <circle cx="375" cy="40" r="64" stroke="currentColor" strokeWidth="0.9" />
      <circle cx="36" cy="252" r="126" stroke="currentColor" strokeWidth="0.9" strokeDasharray="3 6" />
      <circle cx="36" cy="252" r="98" stroke="currentColor" strokeWidth="0.9" />
    </svg>
  )
}

export default function CreditCardVisual({
  type = 'PLATINUM',
  maskedNumber = '•••• •••• •••• 8241',
  holder = 'DEMO CUSTOMER',
  expiry = '12/30',
  interactive = true,
  showHint = true
}) {
  const normalized = String(type || 'PLATINUM').toLowerCase()
  const cardTheme = ['platinum', 'pearl', 'gold', 'visa'].includes(normalized) ? normalized : 'platinum'
  const isPearl = cardTheme === 'pearl'
  const displayType =
    cardTheme === 'pearl'
      ? 'PEARL'
      : cardTheme === 'visa'
        ? 'VISA'
        : String(type || 'PLATINUM').toUpperCase()
  const isVisa = cardTheme === 'visa'
  const sceneRef = useRef(null)

  const [flipped, setFlipped] = useState(false)
  const [tilt, setTilt] = useState({ rx: 0, ry: 0, gx: 50, gy: 50, active: false })

  const handleMove = (event) => {
    if (!interactive || !sceneRef.current) return
    const rect = sceneRef.current.getBoundingClientRect()
    const x = (event.clientX - rect.left) / rect.width
    const y = (event.clientY - rect.top) / rect.height
    setTilt({
      rx: (0.5 - y) * 12,
      ry: (x - 0.5) * 16,
      gx: x * 100,
      gy: y * 100,
      active: true
    })
  }

  const handleLeave = () => {
    setTilt({ rx: 0, ry: 0, gx: 50, gy: 50, active: false })
  }

  const handleFlip = () => {
    if (!interactive) return
    setFlipped(prev => !prev)
  }

  const handleKeyDown = (event) => {
    if (!interactive) return
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault()
      setFlipped(prev => !prev)
    }
  }

  const baseRotateY = flipped ? 180 : 0
  const transformStyle = `rotateX(${tilt.rx}deg) rotateY(${baseRotateY + tilt.ry}deg)`

  return (
    <div className="cc-scene" ref={sceneRef}>
      <div
        className={'cc-flipper ' + (tilt.active ? 'is-tilting' : '')}
        style={{ transform: transformStyle }}
        onMouseMove={handleMove}
        onMouseLeave={handleLeave}
        onClick={handleFlip}
        onKeyDown={handleKeyDown}
        role={interactive ? 'button' : 'img'}
        tabIndex={interactive ? 0 : undefined}
        aria-label={`${displayType} demonstration credit card for ${holder}. ${flipped ? 'Showing back side.' : 'Showing front side.'} ${interactive ? 'Press Enter to flip.' : ''}`}
      >
        {/* Front Face */}
        <div className={'cc-face cc-' + cardTheme}>
          <GuillochePattern />
          <div className="cc-sheen" aria-hidden="true" />
          <div
            className="cc-glare"
            aria-hidden="true"
            style={{
              opacity: tilt.active ? 1 : 0,
              background: `radial-gradient(circle at ${tilt.gx}% ${tilt.gy}%, rgba(255,255,255,0.42), transparent 58%)`
            }}
          />

          <div className="cc-top">
            <span className="cc-brand">
              <span className="cc-brand-dot">
                <Landmark size={14} strokeWidth={2.2} />
              </span>
              <strong>SmartCredit</strong>
            </span>
            <span className="cc-tier-badge">{displayType}</span>
          </div>

          <div className="cc-mid">
            <ChipSvg light={isPearl} />
            <Wifi
              size={19}
              className="cc-nfc"
              style={{ transform: 'rotate(90deg)' }}
              aria-hidden="true"
            />
          </div>

          <div className="cc-number">{maskedNumber}</div>

          <div className="cc-bottom">
            <div className="cc-meta-group">
              <span className="cc-meta">
                <small>Cardholder</small>
                <span>{holder || 'DEMO CUSTOMER'}</span>
              </span>
              <span className="cc-meta">
                <small>Valid thru</small>
                <span>{expiry}</span>
              </span>
            </div>

            <div className="cc-network" aria-hidden="true">
              {isVisa ? (
                <span className="cc-network-word">VISA</span>
              ) : (
                <span className="cc-network-circles">
                  <i />
                  <i />
                </span>
              )}
            </div>
          </div>
        </div>

        {/* Back Face */}
        <div className={'cc-face cc-back cc-' + cardTheme}>
          <GuillochePattern />
          <div className="cc-magstripe" aria-hidden="true" />

          <div className="cc-back-body">
            <div className="cc-sig-row">
              <div className="cc-sig-strip">{holder || 'Demo Customer'}</div>
              <div className="cc-cvv-box" title="Demonstration CVV">842</div>
            </div>

            <p className="cc-back-info">
              Issued by SmartCredit Platform Sandbox. This visual card is for demonstration only and holds no real financial value.
            </p>

            <div className="cc-back-foot">
              <span className="cc-hologram">
                <ShieldCheck size={11} />
                VERIFIED
              </span>
              <span className="cc-tier-badge">{displayType}</span>
            </div>
          </div>
        </div>
      </div>

      {interactive && showHint && (
        <button type="button" className="cc-flip-hint" onClick={handleFlip}>
          <RotateCw size={12} />
          {flipped ? 'Show card front' : 'Click card to flip'}
        </button>
      )}
    </div>
  )
}
