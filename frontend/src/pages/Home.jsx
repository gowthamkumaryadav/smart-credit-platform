import {
  Activity,
  ArrowRight,
  Check,
  CheckCircle2,
  ChevronRight,
  Clock,
  CreditCard,
  FileText,
  KeyRound,
  Layers,
  Lock,
  ShieldCheck,
  SlidersHorizontal
} from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import CreditCardVisual from '../components/CreditCardVisual'
import { calculateScore, cardDecision } from '../services/demoApi'
import { money } from '../utils/format'

const featureNav = [
  { id: 'deck', label: '3D Card Studio', Icon: Layers },
  { id: 'simulator', label: 'Eligibility', Icon: SlidersHorizontal },
  { id: 'pipeline', label: 'Workflow', Icon: Activity },
  { id: 'tiers', label: 'Card Tiers', Icon: CreditCard },
  { id: 'closing', label: 'Security', Icon: ShieldCheck }
]

const heroPhrases = [
  { text: 'applied in minutes.', stage: 0, target: 'pipeline' },
  { text: 'scored instantly.', stage: 1, target: 'simulator' },
  { text: 'tracked in real time.', stage: 1, target: 'pipeline' },
  { text: 'protected by PIN.', stage: 2, target: 'pipeline' }
]

const deckCards = [
  { key: 'PEARL', label: 'Pearl', swatch: '#f3f4f2', limit: '₹40,000', score: '500', holder: 'SMART MEMBER', last4: '4820', tagline: 'Ceramic white flagship' },
  { key: 'PLATINUM', label: 'Graphite', swatch: '#222423', limit: '₹40,000', score: '500', holder: 'DEMO CUSTOMER', last4: '8241', tagline: 'Brushed matte titanium' },
  { key: 'GOLD', label: 'Gold', swatch: '#a67c2e', limit: '₹20,000', score: '300', holder: 'DEMO CUSTOMER', last4: '6390', tagline: 'Champagne metal finish' },
  { key: 'VISA', label: 'Emerald', swatch: '#0f5c45', limit: '₹10,000', score: '150', holder: 'DEMO CUSTOMER', last4: '1904', tagline: 'Deep forest reserve' }
]

const marqueeItems = [
  { label: 'Event-Driven Architecture', target: 'pipeline', stage: 1 },
  { label: 'Eligibility Engine', target: 'simulator' },
  { label: 'SHA-256 Vault Hashing', target: 'pipeline', stage: 2 },
  { label: 'One-Time PIN Handoff', target: 'pipeline', stage: 2 },
  { label: 'Up to ₹40,000 Limit', target: 'tiers', tier: 'PLATINUM' },
  { label: 'Real-Time Status Sync', target: 'pipeline', stage: 1 },
  { label: 'Audit-Logged Security', target: 'closing' },
  { label: 'Interactive 3D Cards', target: 'deck' }
]

const workflowStages = [
  {
    id: 'apply',
    num: '01',
    title: 'Guided Application',
    subtitle: 'Three structured steps',
    description: 'Applicants complete personal, financial, and identity details with instant inline validation and a live embossed card preview.',
    Icon: FileText,
    meta: 'Step 1 of 3 · ~45 seconds',
    previewRows: [
      { label: 'Applicant profile', value: 'Validated', tone: 'ok' },
      { label: 'Income & card count', value: '₹2,50,000 · 0 cards', tone: 'neutral' },
      { label: 'Identity check', value: 'Ready to submit', tone: 'ok' }
    ]
  },
  {
    id: 'score',
    num: '02',
    title: 'Automated Assessment',
    subtitle: 'Deterministic scoring engine',
    description: 'An asynchronous workflow evaluates eligibility against transparent rules, assigns your credit score, and publishes the decision.',
    Icon: Activity,
    meta: 'Step 2 of 3 · < 3 seconds',
    previewRows: [
      { label: 'Credit score assigned', value: '500 / 500', tone: 'ok' },
      { label: 'Eligible card tier', value: 'Platinum', tone: 'neutral' },
      { label: 'Approved credit limit', value: '₹40,000 INR', tone: 'ok' }
    ]
  },
  {
    id: 'pin',
    num: '03',
    title: 'Vaulted PIN Activation',
    subtitle: 'One-time credential handoff',
    description: 'Approved members reveal their initial credentials once, set a private 4-digit PIN, and generate an immutable audit entry.',
    Icon: KeyRound,
    meta: 'Step 3 of 3 · Encrypted',
    previewRows: [
      { label: 'Initial credentials', value: 'Single-view reveal', tone: 'neutral' },
      { label: 'PIN storage', value: 'SHA-256 hashed', tone: 'ok' },
      { label: 'Audit log entry', value: 'PIN_CHANGED', tone: 'ok' }
    ]
  }
]

const tierShowcase = [
  {
    key: 'PLATINUM',
    name: 'Platinum',
    score: '500',
    limit: '₹40,000',
    rule: 'Salary > ₹2,00,000 · < 2 cards',
    bar: 100,
    finish: 'linear-gradient(135deg, #2e312f 0%, #151716 100%)',
    perks: ['Highest available credit limit', 'Priority digital card issuance', 'Full 3D front & back preview']
  },
  {
    key: 'GOLD',
    name: 'Gold',
    score: '300',
    limit: '₹20,000',
    rule: '2 or more existing cards',
    bar: 50,
    finish: 'linear-gradient(135deg, #b08434 0%, #5c4318 100%)',
    perks: ['Balanced mid-tier credit limit', 'Designed for multi-card holders', 'One-time PIN onboarding flow']
  },
  {
    key: 'VISA',
    name: 'Visa Emerald',
    score: '150',
    limit: '₹10,000',
    rule: 'Salary ₹50,000–₹2,00,000 · < 2 cards',
    bar: 25,
    finish: 'linear-gradient(135deg, #176c52 0%, #0a3829 100%)',
    perks: ['Clean everyday credit foundation', 'Transparent approval criteria', 'Instant status tracking console']
  }
]

function useReveal() {
  const ref = useRef(null)
  const [visible, setVisible] = useState(() => typeof IntersectionObserver === 'undefined')

  useEffect(() => {
    const node = ref.current
    if (!node || typeof IntersectionObserver === 'undefined') return
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setVisible(true)
          observer.disconnect()
        }
      },
      { threshold: 0.14, rootMargin: '0px 0px -30px 0px' }
    )
    observer.observe(node)
    return () => observer.disconnect()
  }, [])

  return [ref, visible]
}

function Reveal({ children, className = '', delay = 0, id }) {
  const [ref, visible] = useReveal()
  return (
    <div
      id={id}
      ref={ref}
      className={'lp-reveal ' + (visible ? 'is-visible ' : '') + className}
      style={{ transitionDelay: delay ? `${delay}ms` : undefined }}
    >
      {children}
    </div>
  )
}

function AnimatedNumber({ target, prefix = '', suffix = '', duration = 680 }) {
  const [value, setValue] = useState(target)
  const prevRef = useRef(target)

  useEffect(() => {
    const from = prevRef.current
    prevRef.current = target
    if (from === target) return
    let rafId = 0
    const start = performance.now()
    const step = (now) => {
      const progress = Math.min(1, (now - start) / duration)
      const eased = 1 - Math.pow(1 - progress, 3)
      setValue(Math.round(from + (target - from) * eased))
      if (progress < 1) rafId = requestAnimationFrame(step)
    }
    rafId = requestAnimationFrame(step)
    return () => cancelAnimationFrame(rafId)
  }, [target, duration])

  return (
    <>
      {prefix}
      {value.toLocaleString('en-IN')}
      {suffix}
    </>
  )
}

function TierCard3D({ tier, spotlight, onSelect }) {
  const cardRef = useRef(null)
  const [tilt, setTilt] = useState({ rx: 0, ry: 0, gx: 50, gy: 50, active: false })

  const onMove = (e) => {
    if (!cardRef.current) return
    const r = cardRef.current.getBoundingClientRect()
    const x = (e.clientX - r.left) / r.width
    const y = (e.clientY - r.top) / r.height
    setTilt({
      rx: (0.5 - y) * 9,
      ry: (x - 0.5) * 11,
      gx: x * 100,
      gy: y * 100,
      active: true
    })
  }

  const onLeave = () => setTilt({ rx: 0, ry: 0, gx: 50, gy: 50, active: false })

  return (
    <article
      ref={cardRef}
      className={'lp-tier-card lp-glass-card ' + (spotlight ? 'is-spotlight' : '')}
      style={{
        transform: `perspective(1000px) rotateX(${tilt.rx}deg) rotateY(${tilt.ry}deg) translateY(${tilt.active ? -6 : spotlight ? -5 : 0}px)`
      }}
      onMouseMove={onMove}
      onMouseLeave={onLeave}
      onClick={onSelect}
    >
      <div
        className="lp-tier-glare"
        aria-hidden="true"
        style={{
          opacity: tilt.active ? 1 : 0,
          background: `radial-gradient(circle 220px at ${tilt.gx}% ${tilt.gy}%, rgba(255,255,255,0.28), transparent 70%)`
        }}
      />
      <div className="lp-tier-visual" style={{ background: tier.finish }}>
        <span className="lp-tier-visual-brand">SmartCredit</span>
        <span className="lp-tier-visual-score">Score {tier.score}</span>
      </div>

      <div className="lp-tier-body">
        <div className="lp-tier-title-row">
          <h3>{tier.name}</h3>
          <CreditCard size={17} />
        </div>
        <div className="lp-tier-limit">
          <strong>{tier.limit}</strong>
          <span>INR limit</span>
        </div>
        <p className="lp-tier-rule">{tier.rule}</p>

        <div className="lp-tier-bar" aria-hidden="true">
          <div style={{ width: `${tier.bar}%` }} />
        </div>

        <ul className="lp-tier-perks">
          {tier.perks.map(perk => (
            <li key={perk}>
              <Check size={14} strokeWidth={2.4} />
              <span>{perk}</span>
            </li>
          ))}
        </ul>
      </div>
    </article>
  )
}

export default function Home() {
  const [selectedDeck, setSelectedDeck] = useState('PEARL')
  const [sendingBackKey, setSendingBackKey] = useState(null)
  const [deckOrder, setDeckOrder] = useState(() => deckCards.map(c => c.key))
  const [activeStage, setActiveStage] = useState(0)
  const [highlightedSection, setHighlightedSection] = useState('')
  const [highlightedTier, setHighlightedTier] = useState('')
  const [salary, setSalary] = useState(220000)
  const [existingCards, setExistingCards] = useState(0)
  const [scrollProgress, setScrollProgress] = useState(0)
  const [sceneTilt, setSceneTilt] = useState({ x: 0, y: 0 })
  const [phraseIndex, setPhraseIndex] = useState(0)
  const [pausePhrase, setPausePhrase] = useState(false)

  const heroRef = useRef(null)
  const sendTimerRef = useRef(null)
  const highlightTimerRef = useRef(null)

  useEffect(() => {
    if (pausePhrase) return
    const timer = setInterval(() => {
      setPhraseIndex(prev => (prev + 1) % heroPhrases.length)
    }, 2800)
    return () => clearInterval(timer)
  }, [pausePhrase])

  useEffect(() => {
    const onScroll = () => {
      const doc = document.documentElement
      const total = doc.scrollHeight - doc.clientHeight
      const pct = total > 0 ? Math.min(100, Math.max(0, (window.scrollY / total) * 100)) : 0
      setScrollProgress(pct)
    }
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      window.removeEventListener('scroll', onScroll)
      clearTimeout(sendTimerRef.current)
      clearTimeout(highlightTimerRef.current)
    }
  }, [])

  // Cursor parallax for Spline-inspired 3D hero cover stage
  function handleHeroMove(e) {
    if (!heroRef.current) return
    const r = heroRef.current.getBoundingClientRect()
    const x = ((e.clientX - r.left) / r.width - 0.5) * 2
    const y = ((e.clientY - r.top) / r.height - 0.5) * 2
    setSceneTilt({ x, y })
  }

  function handleHeroLeave() {
    setSceneTilt({ x: 0, y: 0 })
  }

  // Physical card shuffle: old front card arcs outward and tucks cleanly behind the deck
  function selectDeckCard(nextKey) {
    if (nextKey === selectedDeck) return
    const previousFront = selectedDeck
    clearTimeout(sendTimerRef.current)
    setSendingBackKey(previousFront)
    setSelectedDeck(nextKey)
    setDeckOrder(prev => {
      const rest = prev.filter(k => k !== nextKey && k !== previousFront)
      return [nextKey, ...rest, previousFront]
    })
    sendTimerRef.current = setTimeout(() => {
      setSendingBackKey(null)
    }, 680)
  }

  // Smooth scroll directly to the matching landing page feature section
  function jumpToFeature(target, options = {}) {
    if (typeof options.stage === 'number') setActiveStage(options.stage)
    if (options.tier) {
      setHighlightedTier(options.tier)
      selectDeckCard(options.tier)
    }
    if (options.card) selectDeckCard(options.card)

    const el = document.getElementById('lp-' + target)
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: target === 'deck' ? 'nearest' : 'center' })
    }
    clearTimeout(highlightTimerRef.current)
    setHighlightedSection(target)
    highlightTimerRef.current = setTimeout(() => {
      setHighlightedSection('')
      setHighlightedTier('')
    }, 1800)
  }

  const activeCard = deckCards.find(c => c.key === selectedDeck) || deckCards[0]
  const simScore = calculateScore(salary, existingCards)
  const simDecision = cardDecision(simScore)
  const simTier = simDecision?.cardType || 'DOCS_REQUIRED'
  const simLimit = simDecision?.creditLimit || 0
  const simPercent = Math.round((simScore / 500) * 100)
  const stage = workflowStages[activeStage]

  return (
    <div className="lp-root">
      {/* Subtle scroll-progress hairline */}
      <div className="lp-scroll-rail" aria-hidden="true">
        <span style={{ width: `${scrollProgress}%` }} />
      </div>

      {/* ── Quick Features Jump Bar (frosted glass, smooth-scrolls to sections) */}
      <nav className="lp-feature-bar lp-glass anim-enter" aria-label="Landing page features">
        <span className="lp-feature-bar-label">Explore features</span>
        <div className="lp-feature-bar-links">
          {featureNav.map(({ id, label, Icon }) => (
            <button
              key={id}
              type="button"
              className={'lp-feature-link ' + (highlightedSection === id ? 'active' : '')}
              onClick={() => jumpToFeature(id)}
            >
              <Icon size={14} />
              <span>{label}</span>
            </button>
          ))}
        </div>
      </nav>

      {/* ── 1. Spline-Style Interactive 3D Hero Stage ─────────── */}
      <section
        ref={heroRef}
        className="lp-hero anim-enter"
        onMouseMove={handleHeroMove}
        onMouseLeave={handleHeroLeave}
        style={{
          '--mx': sceneTilt.x.toFixed(3),
          '--my': sceneTilt.y.toFixed(3)
        }}
      >
        <div className="lp-hero-grid-bg" aria-hidden="true" />

        <div className="lp-hero-copy">
          <button
            type="button"
            className="lp-status-chip lp-glass"
            onClick={() => jumpToFeature('pipeline', { stage: 1 })}
          >
            <span className="lp-chip-dot" />
            <span>SmartCredit Platform · Event-driven card issuance</span>
            <ChevronRight size={13} className="lp-chip-arrow" />
          </button>

          <h1
            className="lp-headline"
            onMouseEnter={() => setPausePhrase(true)}
            onMouseLeave={() => setPausePhrase(false)}
          >
            <span className="lp-line"><span>Your credit card,</span></span>
            <span className="lp-rotator-window" aria-live="polite">
              <button
                type="button"
                key={heroPhrases[phraseIndex].text}
                className="lp-rotator-phrase"
                onClick={() =>
                  jumpToFeature(heroPhrases[phraseIndex].target, {
                    stage: heroPhrases[phraseIndex].stage
                  })
                }
              >
                {heroPhrases[phraseIndex].text}
              </button>
            </span>
          </h1>
          <div className="lp-rotator-dots" aria-hidden="true">
            {heroPhrases.map((p, i) => (
              <button
                key={p.text}
                type="button"
                className={'lp-rotator-dot ' + (i === phraseIndex ? 'active' : '')}
                onClick={() => setPhraseIndex(i)}
                tabIndex={-1}
              />
            ))}
          </div>

          <p className="lp-subcopy">
            Apply in under a minute, follow automated eligibility scoring in real time, and activate your card with one-time encrypted PIN setup.
          </p>

          <div className="lp-cta-row">
            <Link className="button button-primary lp-btn-lg lp-btn-sheen" to="/apply">
              Start application <ArrowRight size={17} />
            </Link>
            <Link className="button button-secondary lp-btn-lg" to="/status">
              Track status
            </Link>
          </div>

          <div className="lp-hero-metrics">
            <button type="button" className="lp-metric" onClick={() => jumpToFeature('pipeline', { stage: 1 })}>
              <strong>&lt; 3s</strong>
              <span>Eligibility decision</span>
            </button>
            <div className="lp-metric-sep" aria-hidden="true" />
            <button type="button" className="lp-metric" onClick={() => jumpToFeature('tiers', { tier: 'PLATINUM' })}>
              <strong>₹40,000</strong>
              <span>Top tier credit limit</span>
            </button>
            <div className="lp-metric-sep" aria-hidden="true" />
            <button type="button" className="lp-metric" onClick={() => jumpToFeature('pipeline', { stage: 2 })}>
              <strong>SHA-256</strong>
              <span>Hashed PIN vault</span>
            </button>
          </div>
        </div>

        <div
          id="lp-deck"
          className={'lp-hero-visual ' + (highlightedSection === 'deck' ? 'lp-section-flash' : '')}
        >
          {/* Spline-inspired 3D sculpted frosted objects reacting to cursor parallax */}
          <div className="lp-3d-scene-bg" aria-hidden="true">
            <div className="lp-3d-plinth" />
            <div className="lp-3d-ring" />
            <div className="lp-3d-sphere lp-3d-sphere-main" />
            <div className="lp-3d-sphere lp-3d-sphere-accent" />
            <div className="lp-3d-tile" />
          </div>

          <div className="lp-deck">
            {deckCards.map(card => {
              const slot = deckOrder.indexOf(card.key)
              const isFront = slot === 0
              const isSendingBack = card.key === sendingBackKey

              const slotClass = isSendingBack
                ? 'is-sending-back'
                : isFront
                  ? 'is-slot-0'
                  : slot === 1
                    ? 'is-slot-1'
                    : slot === 2
                      ? 'is-slot-2'
                      : 'is-slot-3'

              return (
                <div
                  key={card.key}
                  className={'lp-deck-card ' + slotClass}
                  onClick={isFront ? undefined : () => selectDeckCard(card.key)}
                  role={isFront ? undefined : 'button'}
                  tabIndex={isFront ? undefined : 0}
                  aria-label={isFront ? undefined : `Bring ${card.label} card to front`}
                  onKeyDown={
                    isFront
                      ? undefined
                      : e => {
                          if (e.key === 'Enter' || e.key === ' ') {
                            e.preventDefault()
                            selectDeckCard(card.key)
                          }
                        }
                  }
                >
                  <CreditCardVisual
                    type={card.key}
                    maskedNumber={`•••• •••• •••• ${card.last4}`}
                    holder={card.holder}
                    interactive={isFront}
                    showHint={isFront}
                  />
                </div>
              )
            })}
          </div>

          <div className="lp-deck-controls">
            <div className="tier-switcher lp-glass" role="tablist" aria-label="Select card finish">
              {deckCards.map(card => (
                <button
                  key={card.key}
                  type="button"
                  role="tab"
                  aria-selected={selectedDeck === card.key}
                  className={'tier-pill ' + (selectedDeck === card.key ? 'active' : '')}
                  onClick={() => selectDeckCard(card.key)}
                >
                  <span className="tier-swatch" style={{ background: card.swatch }} />
                  {card.label}
                </button>
              ))}
            </div>
            <p className="lp-deck-caption" key={activeCard.key}>
              <strong>{activeCard.tagline}</strong> · Limit up to {activeCard.limit}
            </p>
          </div>
        </div>
      </section>

      {/* ── 2. Clickable Feature Marquee (smooth-scrolls to section) */}
      <div className="lp-marquee" aria-label="Jump to platform features">
        <div className="lp-marquee-track">
          {[...marqueeItems, ...marqueeItems].map((item, idx) => (
            <button
              type="button"
              className="lp-marquee-item"
              key={item.label + idx}
              onClick={() =>
                jumpToFeature(item.target, {
                  stage: item.stage,
                  tier: item.tier
                })
              }
            >
              <span className="lp-marquee-dot" aria-hidden="true" />
              <span>{item.label}</span>
              <ArrowRight size={12} className="lp-marquee-arrow" aria-hidden="true" />
            </button>
          ))}
        </div>
      </div>

      {/* ── 3. Live Interactive Eligibility Simulator ───────────── */}
      <Reveal
        id="lp-simulator"
        className={'lp-section ' + (highlightedSection === 'simulator' ? 'lp-section-flash' : '')}
      >
        <div className="lp-section-head">
          <div>
            <span className="eyebrow">Live preview</span>
            <h2>See your tier before you apply</h2>
            <p>Adjust income in rupees and existing cards to test the exact platform scoring rules in real time.</p>
          </div>
        </div>

        <div className="lp-simulator lp-glass-panel">
          <div className="lp-sim-controls">
            <div className="lp-sim-header">
              <span className="step-icon" style={{ width: 38, height: 38, borderRadius: 10 }}>
                <SlidersHorizontal size={17} />
              </span>
              <div>
                <strong>Eligibility parameters</strong>
                <span>Updates instantaneously</span>
              </div>
            </div>

            <div className="lp-slider-group">
              <div className="lp-slider-top">
                <label htmlFor="sim-salary">Annual salary (INR)</label>
                <span className="lp-slider-val">{money(salary)}</span>
              </div>
              <input
                id="sim-salary"
                type="range"
                min="20000"
                max="300000"
                step="5000"
                value={salary}
                onChange={e => setSalary(Number(e.target.value))}
                className="lp-range"
                style={{
                  '--range-pct': `${((salary - 20000) / (300000 - 20000)) * 100}%`
                }}
              />
              <div className="lp-slider-ticks">
                <span>₹20k</span>
                <span>₹50k</span>
                <span>₹2L</span>
                <span>₹3L</span>
              </div>
            </div>

            <div className="lp-segment-group">
              <span className="lp-segment-label">Existing credit cards</span>
              <div className="lp-segment-row" role="group" aria-label="Existing credit card count">
                {[
                  [0, 'None (0)'],
                  [1, 'One (1)'],
                  [2, 'Two or more (2+)']
                ].map(([val, label]) => (
                  <button
                    key={val}
                    type="button"
                    className={'lp-segment-btn ' + (existingCards === val ? 'active' : '')}
                    onClick={() => setExistingCards(val)}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div className="lp-sim-meter">
              <div className="lp-sim-meter-head">
                <span>Projected credit score</span>
                <strong>
                  <AnimatedNumber target={simScore} /> / 500
                </strong>
              </div>
              <div className="lp-sim-bar">
                <div
                  className={'lp-sim-bar-fill ' + (simScore === 50 ? 'is-warn' : '')}
                  style={{ width: `${simPercent}%` }}
                />
              </div>
            </div>

            <Link to="/apply" className="button button-primary lp-btn-sheen" style={{ justifySelf: 'start' }}>
              Apply with this profile <ArrowRight size={16} />
            </Link>
          </div>

          <div className="lp-sim-result lp-glass">
            <div className="lp-sim-card-wrap" key={simTier}>
              <CreditCardVisual
                type={simDecision?.cardType || 'PEARL'}
                holder="PROSPECTIVE MEMBER"
                maskedNumber={simDecision?.cardType ? '•••• •••• •••• 7420' : '•••• •••• •••• ••••'}
                showHint={false}
              />
            </div>

            <div className="lp-sim-outcome">
              <div>
                <span className="lp-outcome-label">Decision</span>
                <strong>
                  {simDecision?.cardType ? `${simDecision.cardType[0] + simDecision.cardType.slice(1).toLowerCase()} Card` : 'Documents Required'}
                </strong>
              </div>
              <div className="lp-outcome-limit">
                <span className="lp-outcome-label">Credit limit</span>
                <strong>
                  {simLimit > 0 ? <AnimatedNumber target={simLimit} prefix="₹" /> : 'Review'}
                </strong>
              </div>
            </div>
          </div>
        </div>
      </Reveal>

      {/* ── 4. Interactive 3-Stage Pipeline Walkthrough ─────────── */}
      <Reveal
        id="lp-pipeline"
        className={'lp-section ' + (highlightedSection === 'pipeline' ? 'lp-section-flash' : '')}
      >
        <div className="lp-section-head">
          <div>
            <span className="eyebrow">How it works</span>
            <h2>From form to active card in three stages</h2>
            <p>Select a stage to inspect the live workflow snapshot.</p>
          </div>
        </div>

        <div className="lp-pipeline">
          <div className="lp-pipeline-rail" aria-hidden="true">
            <span
              className="lp-pipeline-rail-fill"
              style={{ width: `${((activeStage + 1) / workflowStages.length) * 100}%` }}
            />
          </div>

          <div className="lp-stage-tabs" role="tablist" aria-label="Workflow stages">
            {workflowStages.map((item, idx) => {
              const Icon = item.Icon
              const isActive = idx === activeStage
              return (
                <button
                  key={item.id}
                  type="button"
                  role="tab"
                  aria-selected={isActive}
                  className={'lp-stage-tab ' + (isActive ? 'active' : '')}
                  onClick={() => setActiveStage(idx)}
                >
                  <div className="lp-stage-tab-top">
                    <span className="lp-stage-num">{item.num}</span>
                    <Icon size={17} />
                  </div>
                  <strong>{item.title}</strong>
                  <span>{item.subtitle}</span>
                </button>
              )
            })}
          </div>

          <div className="lp-stage-panel lp-glass-panel" key={stage.id}>
            <div className="lp-stage-copy">
              <span className="lp-stage-meta">{stage.meta}</span>
              <h3>{stage.title}</h3>
              <p>{stage.description}</p>
              <Link
                className="lp-text-link"
                to={stage.id === 'apply' ? '/apply' : stage.id === 'score' ? '/status' : '/pin'}
              >
                Open {stage.title.toLowerCase()} <ChevronRight size={15} />
              </Link>
            </div>

            <div className="lp-stage-console lp-glass">
              <div className="lp-console-bar">
                <span className="lp-console-title">
                  <Activity size={13} />
                  Pipeline snapshot
                </span>
                <span className="lp-console-pill">Live</span>
              </div>
              <div className="lp-console-rows">
                {stage.previewRows.map(row => (
                  <div className="lp-console-row" key={row.label}>
                    <span className="lp-console-key">{row.label}</span>
                    <span className={'lp-console-val ' + row.tone}>
                      {row.tone === 'ok' ? <CheckCircle2 size={13} /> : <Clock size={13} />}
                      {row.value}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </Reveal>

      {/* ── 5. Interactive 3D Card Collection ───────────────────── */}
      <Reveal
        id="lp-tiers"
        className={'lp-section ' + (highlightedSection === 'tiers' ? 'lp-section-flash' : '')}
      >
        <div className="lp-section-head">
          <div>
            <span className="eyebrow">Card tiers</span>
            <h2>Three clear limits, zero hidden rules</h2>
            <p>Hover any 3D cover to inspect it, or click to bring it forward in the card studio.</p>
          </div>
          <Link className="button button-ghost button-sm" to="/apply">
            Check eligibility <ArrowRight size={14} />
          </Link>
        </div>

        <div className="lp-tier-row">
          {tierShowcase.map(tier => (
            <TierCard3D
              key={tier.name}
              tier={tier}
              spotlight={highlightedTier === tier.key}
              onSelect={() => jumpToFeature('deck', { card: tier.key })}
            />
          ))}
        </div>
      </Reveal>

      {/* ── 6. Minimal Enterprise Closing Banner ────────────────── */}
      <Reveal
        id="lp-closing"
        className={'lp-closing ' + (highlightedSection === 'closing' ? 'lp-section-flash' : '')}
      >
        <div className="lp-closing-copy">
          <span className="lp-closing-eyebrow">
            <ShieldCheck size={14} />
            Ready to test the full flow?
          </span>
          <h2>Experience SmartCredit end to end.</h2>
          <p>Use fictional sample details to submit an application, watch the live scoring pipeline, and secure your first-time PIN.</p>
        </div>
        <div className="lp-closing-actions">
          <Link className="button lp-closing-btn-primary lp-btn-sheen" to="/apply">
            Apply now <ArrowRight size={16} />
          </Link>
          <Link className="button lp-closing-btn-secondary" to="/pin">
            <Lock size={15} />
            PIN management
          </Link>
        </div>
      </Reveal>
    </div>
  )
}
