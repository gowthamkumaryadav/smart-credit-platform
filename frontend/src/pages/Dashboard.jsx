import {
  ArrowRight,
  CheckCircle2,
  Clock,
  CreditCard,
  LoaderCircle,
  Lock,
  ShieldCheck,
  Wifi,
  XCircle
} from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import CreditCardVisual from '../components/CreditCardVisual'
import StatusPill from '../components/StatusPill'
import useApplication from '../hooks/useApplication'
import { lastApplication } from '../services/demoApi'
import { cardLabel, money } from '../utils/format'

export default function Dashboard() {
  const [params] = useSearchParams()
  const id = params.get('id') || lastApplication()
  const { data, error, loading, refresh } = useApplication(id)

  const limitPercent = data?.creditLimit ? Math.min(100, Math.round((data.creditLimit / 40000) * 100)) : 0

  return (
    <div className="page-stack">
      <div className="page-heading anim-enter">
        <div>
          <span className="eyebrow">Card vault</span>
          <h1>My card</h1>
          <p>Inspect your approved card, available limit, and security setup status.</p>
        </div>
      </div>

      {!id && (
        <section className="panel empty-state anim-enter anim-delay-1">
          <span className="empty-icon">
            <CreditCard size={28} />
          </span>
          <h2>No application selected</h2>
          <p>Track an approved application to unlock your interactive card dashboard.</p>
          <Link to="/status" className="button button-primary">
            Track application <ArrowRight size={16} />
          </Link>
        </section>
      )}

      {error && (
        <div className="alert error" role="alert">
          <XCircle size={18} />
          <span>{error}</span>
          <button className="text-button" onClick={refresh}>
            Retry
          </button>
        </div>
      )}

      {loading && !data && !error && (
        <div className="panel loading-state">
          <div className="loading-head">
            <LoaderCircle className="spin" size={20} />
            Loading card details...
          </div>
          <div className="skeleton-row">
            <div className="skeleton-box" />
            <div className="skeleton-box" />
            <div className="skeleton-box" />
          </div>
        </div>
      )}

      {data && data.status !== 'APPROVED' && (
        <section className="panel empty-state anim-enter anim-delay-1">
          <span className="empty-icon">
            <CreditCard size={28} />
          </span>
          <StatusPill status={data.status} />
          <h2>No approved card yet</h2>
          <p>Check your application decision before proceeding to card activation and PIN setup.</p>
          <Link className="button button-secondary" to={'/status?id=' + encodeURIComponent(id)}>
            View application status
          </Link>
        </section>
      )}

      {data?.status === 'APPROVED' && (
        <>
          <div className="dashboard-grid anim-enter anim-delay-1">
            <section className="panel dashboard-card">
              <div className="decision-head">
                <div>
                  <h2>Your active card</h2>
                  <p style={{ fontSize: 13, marginTop: 4 }}>Hover to tilt · Click to inspect back</p>
                </div>
                <StatusPill status={data.status} />
              </div>

              <div className="dashboard-card-stage">
                <CreditCardVisual
                  type={data.cardType || 'VISA'}
                  maskedNumber={data.maskedCardNumber || '•••• •••• •••• ••••'}
                />
              </div>

              <div className="dashboard-limit">
                <div className="dashboard-limit-top">
                  <span>Approved credit limit</span>
                  <strong>{money(data.creditLimit)}</strong>
                </div>
                <div className="limit-bar" aria-hidden="true">
                  <div className="limit-bar-fill" style={{ width: limitPercent + '%' }} />
                </div>
                <span style={{ fontSize: 11.5, fontWeight: 500 }}>
                  {cardLabel(data.cardType)} tier · {limitPercent}% of maximum ₹40,000 limit
                </span>
              </div>

              <div className="details-grid">
                <div className="details-row">
                  <span>Card type</span>
                  <strong>{cardLabel(data.cardType)}</strong>
                </div>
                <div className="details-row">
                  <span>Credit score</span>
                  <strong>{data.creditScore ?? '—'}</strong>
                </div>
                <div className="details-row">
                  <span>Credentials</span>
                  <strong>{data.credentialsClaimed ? 'Claimed' : 'Pending'}</strong>
                </div>
                <div className="details-row">
                  <span>PIN status</span>
                  <strong>{data.pinChanged ? 'Secured' : 'Default'}</strong>
                </div>
              </div>
            </section>

            <section className="panel pin-summary">
              <span className="step-icon">
                <ShieldCheck size={24} />
              </span>
              <h2>First-time PIN setup</h2>
              <p>
                {data.pinChanged
                  ? 'Your demonstration PIN has been securely updated and the audit event was recorded.'
                  : 'Claim your one-time card credentials and replace the initial PIN before using the card.'}
              </p>

              <div className={'status-pill ' + (data.pinChanged ? 'approved' : 'documents')}>
                {data.pinChanged ? 'PIN configured' : 'Setup required'}
              </div>

              <div className="checklist">
                <div className="checklist-item done">
                  <CheckCircle2 size={16} />
                  <span>Application approved ({cardLabel(data.cardType)})</span>
                </div>
                <div className={'checklist-item ' + (data.credentialsClaimed ? 'done' : 'pending')}>
                  {data.credentialsClaimed ? <CheckCircle2 size={16} /> : <Clock size={16} />}
                  <span>{data.credentialsClaimed ? 'Initial credentials claimed' : 'Claim one-time credentials'}</span>
                </div>
                <div className={'checklist-item ' + (data.pinChanged ? 'done' : 'pending')}>
                  {data.pinChanged ? <CheckCircle2 size={16} /> : <Clock size={16} />}
                  <span>{data.pinChanged ? 'Custom 4-digit PIN active' : 'Set new 4-digit PIN'}</span>
                </div>
              </div>

              <Link
                className="button button-primary"
                style={{ justifySelf: 'start' }}
                to={'/pin?id=' + encodeURIComponent(id)}
              >
                {data.pinChanged ? 'View PIN management' : 'Set up PIN'} <ArrowRight size={16} />
              </Link>
            </section>
          </div>

          <section className="capability-strip anim-enter anim-delay-2">
            <div className="capability-item">
              <span className="step-icon" style={{ width: 40, height: 40, borderRadius: 11 }}>
                <Wifi size={18} style={{ transform: 'rotate(90deg)' }} />
              </span>
              <div>
                <strong>Contactless ready</strong>
                <span>NFC tap-to-pay preview enabled</span>
              </div>
            </div>
            <div className="capability-item">
              <span className="step-icon" style={{ width: 40, height: 40, borderRadius: 11 }}>
                <Lock size={18} />
              </span>
              <div>
                <strong>Encrypted PIN hash</strong>
                <span>Raw PINs are never persisted</span>
              </div>
            </div>
            <div className="capability-item">
              <span className="step-icon" style={{ width: 40, height: 40, borderRadius: 11 }}>
                <ShieldCheck size={18} />
              </span>
              <div>
                <strong>Audit logged</strong>
                <span>PIN updates record timestamps</span>
              </div>
            </div>
          </section>
        </>
      )}
    </div>
  )
}
