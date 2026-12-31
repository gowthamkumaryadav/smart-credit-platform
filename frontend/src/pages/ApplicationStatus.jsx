import { useState } from 'react'
import {
  ArrowRight,
  Check,
  CheckCircle2,
  Clock,
  Copy,
  FileWarning,
  LoaderCircle,
  RefreshCw,
  Search,
  XCircle
} from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import StatusPill from '../components/StatusPill'
import useApplication from '../hooks/useApplication'
import { lastApplication, rememberApplication } from '../services/demoApi'
import { cardLabel, money } from '../utils/format'

const RADIUS = 68
const CIRCUMFERENCE = 2 * Math.PI * RADIUS

function ScoreGauge({ score, status }) {
  const maxScore = 500
  const numeric = typeof score === 'number' ? Math.max(0, Math.min(maxScore, score)) : 0
  const ratio = score !== null && score !== undefined ? numeric / maxScore : 0
  const offset = CIRCUMFERENCE * (1 - ratio)
  const strokeColor =
    status === 'APPROVED'
      ? 'var(--success)'
      : status === 'DOCUMENTS_REQUIRED'
        ? 'var(--warning)'
        : status === 'REJECTED'
          ? 'var(--danger)'
          : 'var(--accent)'

  return (
    <div className="score-gauge" aria-label={`Credit score ${score ?? 'pending'} out of ${maxScore}`}>
      <svg viewBox="0 0 160 160">
        <circle className="score-gauge-track" cx="80" cy="80" r={RADIUS} />
        <circle
          className="score-gauge-fill"
          cx="80"
          cy="80"
          r={RADIUS}
          stroke={strokeColor}
          strokeDasharray={CIRCUMFERENCE}
          strokeDashoffset={offset}
        />
      </svg>
      <div className="score-gauge-center">
        <strong>{score ?? '—'}</strong>
        <span>of {maxScore} score</span>
      </div>
    </div>
  )
}

export default function ApplicationStatus() {
  const [params, setParams] = useSearchParams()
  const id = params.get('id') || lastApplication()
  const [input, setInput] = useState(id)
  const [copied, setCopied] = useState(false)
  const { data, error, loading, refresh } = useApplication(id)

  function track(event) {
    event.preventDefault()
    const value = input.trim()
    if (!value) return
    rememberApplication(value)
    setParams({ id: value })
    if (value === id) refresh()
  }

  async function copyRef(text) {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      setTimeout(() => setCopied(false), 1800)
    } catch {
      // Ignore clipboard failures
    }
  }

  const processing = data && ['PROCESSING', 'PENDING', 'SUBMITTED'].includes(data.status)
  const limitPercent = data?.creditLimit ? Math.min(100, Math.round((data.creditLimit / 40000) * 100)) : 0
  const refValue = data?.applicationId || id

  return (
    <div className="page-stack">
      <div className="page-heading anim-enter">
        <div>
          <span className="eyebrow">Decision console</span>
          <h1>Track application</h1>
          <p>Monitor your credit assessment status, assigned tier, and next steps.</p>
        </div>
      </div>

      <section className="panel search-panel anim-enter anim-delay-1">
        <form className="search-form" onSubmit={track}>
          <label className="field flex-field">
            <span>Application reference ID</span>
            <input
              value={input}
              onChange={e => setInput(e.target.value)}
              placeholder="Enter application ID"
              required
            />
          </label>
          <button className="button button-primary" type="submit" disabled={!input.trim()}>
            <Search size={17} />
            Track status
          </button>
        </form>
      </section>

      {!id && (
        <div className="panel empty-state anim-enter anim-delay-2">
          <span className="empty-icon">
            <Search size={28} />
          </span>
          <h2>No application selected</h2>
          <p>Submit a new credit card application or enter an existing reference ID above.</p>
          <Link to="/apply" className="button button-primary">
            Apply for a card <ArrowRight size={16} />
          </Link>
        </div>
      )}

      {error && (
        <div role="alert" className="alert error">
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
            Retrieving application decision...
          </div>
          <div className="skeleton-row">
            <div className="skeleton-box" />
            <div className="skeleton-box" />
            <div className="skeleton-box" />
          </div>
        </div>
      )}

      {data && (
        <section className="panel decision-panel anim-enter anim-delay-2">
          <div className="decision-head">
            <div>
              <h2>Application decision</h2>
              <div className="reference-row">
                <p className="reference">Ref: {refValue}</p>
                <button
                  type="button"
                  className={'copy-chip ' + (copied ? 'copied' : '')}
                  onClick={() => copyRef(refValue)}
                >
                  {copied ? <Check size={12} /> : <Copy size={12} />}
                  {copied ? 'Copied' : 'Copy ID'}
                </button>
              </div>
            </div>
            <StatusPill status={data.status} />
          </div>

          <div className="decision-overview">
            <ScoreGauge score={data.creditScore} status={data.status} />

            <div className="metric-grid">
              <div className="metric-card">
                <span>Credit score</span>
                <strong>{data.creditScore ?? '—'}</strong>
                <small>Hackathon rating scale</small>
              </div>
              <div className="metric-card">
                <span>Card type</span>
                <strong>{cardLabel(data.cardType)}</strong>
                <small>Eligibility decision</small>
              </div>
              <div className="metric-card">
                <span>Credit limit</span>
                <strong>{money(data.creditLimit)}</strong>
                <div className="limit-bar" aria-hidden="true">
                  <div className="limit-bar-fill" style={{ width: limitPercent + '%' }} />
                </div>
                <small>{data.creditLimit ? `${limitPercent}% of max tier` : 'Pending / not assigned'}</small>
              </div>
            </div>
          </div>

          <div className="timeline">
            <div className="timeline-item done">
              <span className="timeline-node">
                <CheckCircle2 size={18} />
              </span>
              <div className="timeline-body">
                <strong>Application submitted</strong>
                <p>Your application has been validated and queued for scoring.</p>
              </div>
            </div>

            <div className={'timeline-item ' + (processing ? 'active' : 'done')}>
              <span className="timeline-node">
                {processing ? <LoaderCircle size={18} className="spin" /> : <CheckCircle2 size={18} />}
              </span>
              <div className="timeline-body">
                <strong>Credit assessment</strong>
                <p>{processing ? 'Running automated eligibility rules...' : 'Credit assessment completed.'}</p>
              </div>
            </div>

            <div
              className={
                'timeline-item ' +
                (data.status === 'APPROVED'
                  ? 'done'
                  : data.status === 'DOCUMENTS_REQUIRED'
                    ? 'warn'
                    : data.status === 'REJECTED'
                      ? 'fail'
                      : '')
              }
            >
              <span className="timeline-node">
                {data.status === 'APPROVED' ? (
                  <CheckCircle2 size={18} />
                ) : data.status === 'DOCUMENTS_REQUIRED' ? (
                  <FileWarning size={18} />
                ) : data.status === 'REJECTED' ? (
                  <XCircle size={18} />
                ) : (
                  <Clock size={18} />
                )}
              </span>
              <div className="timeline-body">
                <strong>
                  {data.status === 'APPROVED'
                    ? 'Card approved'
                    : data.status === 'DOCUMENTS_REQUIRED'
                      ? 'Additional documents required'
                      : data.status === 'REJECTED'
                        ? 'Application rejected'
                        : 'Card decision pending'}
                </strong>
                <p>
                  {data.status === 'APPROVED'
                    ? 'View your approved card and claim your one-time demo credentials.'
                    : data.status === 'DOCUMENTS_REQUIRED'
                      ? 'Further document verification is outside the scope of this demo.'
                      : 'Keep this screen open — status refreshes automatically.'}
                </p>
              </div>
            </div>
          </div>

          <div className="button-row" style={{ marginTop: 26 }}>
            <button className="button button-secondary" onClick={refresh} disabled={loading}>
              <RefreshCw size={16} className={loading ? 'spin' : ''} />
              Refresh status
            </button>
            {data.status === 'APPROVED' && (
              <Link className="button button-primary" to={'/dashboard?id=' + encodeURIComponent(id)}>
                View my card <ArrowRight size={16} />
              </Link>
            )}
          </div>
        </section>
      )}
    </div>
  )
}
