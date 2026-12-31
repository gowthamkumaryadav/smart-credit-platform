import { useState } from 'react'
import {
  Check,
  CheckCircle2,
  CircleAlert,
  Copy,
  Eye,
  EyeOff,
  KeyRound,
  LoaderCircle,
  Lock,
  ShieldCheck,
  Sparkles
} from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import CreditCardVisual from '../components/CreditCardVisual'
import FormField from '../components/FormField'
import { api, apiMode } from '../services/api'
import { lastApplication } from '../services/demoApi'
import { validatePin } from '../utils/validation'

const docs = [
  ['PASSPORT', 'Passport'],
  ['NATIONAL_ID', 'National ID'],
  ['DRIVING_LICENSE', 'Driving license']
]
const empty = {
  cardNumber: '',
  identityDocumentType: '',
  identityDocumentNumber: '',
  initialPin: '',
  newPin: '',
  confirmPin: ''
}

export default function SetupPin() {
  const [params] = useSearchParams()
  const [id, setId] = useState(params.get('id') || lastApplication())
  const [form, setForm] = useState(empty)
  const [errors, setErrors] = useState({})
  const [credentials, setCredentials] = useState(null)
  const [show, setShow] = useState(false)
  const [busy, setBusy] = useState('')
  const [failure, setFailure] = useState('')
  const [success, setSuccess] = useState(false)
  const [copiedField, setCopiedField] = useState('')

  const change = e => {
    const { name, value } = e.target
    setForm(p => ({ ...p, [name]: value }))
    setErrors(p => ({ ...p, [name]: undefined }))
    setFailure('')
    setSuccess(false)
  }

  const field = (name, props) => (
    <FormField
      name={name}
      value={form[name]}
      onChange={change}
      error={errors[name]}
      disabled={Boolean(busy)}
      {...props}
    />
  )

  async function copyValue(key, value) {
    try {
      await navigator.clipboard.writeText(value)
      setCopiedField(key)
      setTimeout(() => setCopiedField(''), 1600)
    } catch {
      // Ignore clipboard failures
    }
  }

  async function claim() {
    setFailure('')
    setSuccess(false)
    if (!id.trim() || !form.identityDocumentType || !form.identityDocumentNumber.trim()) {
      setFailure('Enter the application reference and identity document details first.')
      return
    }
    setBusy('claim')
    try {
      const c = await api.claimCredentials({
        applicationId: id.trim(),
        identityDocumentType: form.identityDocumentType,
        identityDocumentNumber: form.identityDocumentNumber.trim()
      })
      setCredentials(c)
      setForm(p => ({ ...p, cardNumber: c.cardNumber, initialPin: c.initialPin }))
      setShow(true)
    } catch (error) {
      setFailure(error.message || 'Unable to claim credentials.')
    } finally {
      setBusy('')
    }
  }

  async function submit(e) {
    e.preventDefault()
    const invalid = validatePin(form)
    setErrors(invalid)
    setFailure('')
    setSuccess(false)
    if (Object.keys(invalid).length) return
    setBusy('change')
    try {
      await api.changePin({
        ...form,
        cardNumber: form.cardNumber.trim(),
        identityDocumentNumber: form.identityDocumentNumber.trim()
      })
      setSuccess(true)
      setCredentials(null)
      setForm({ ...empty })
      setShow(false)
    } catch (error) {
      setFailure(error.message || 'Unable to change PIN.')
    } finally {
      setBusy('')
    }
  }

  const pinLen = form.newPin.replace(/\D/g, '').length
  const pinsMatch = /^\d{4}$/.test(form.newPin) && form.newPin === form.confirmPin && form.newPin !== form.initialPin

  return (
    <div className="page-stack">
      <div className="page-heading anim-enter">
        <div>
          <span className="eyebrow">Security</span>
          <h1>PIN management</h1>
          <p>Claim one-time demonstration credentials and configure your private 4-digit PIN.</p>
        </div>
      </div>

      <div className="form-layout anim-enter anim-delay-1">
        <section className="panel form-panel">
          <div className="form-title-row">
            <span className="step-icon">
              <KeyRound size={21} />
            </span>
            <div>
              <h2 className="form-title">1. Claim initial credentials</h2>
              <p className="form-description" style={{ margin: '2px 0 0' }}>
                Verify using the identity details submitted on your application.
              </p>
            </div>
          </div>

          <div className="field-grid claim-fields">
            <div className="field field-span-2">
              <label htmlFor="applicationRef">Application reference</label>
              <input
                id="applicationRef"
                value={id}
                onChange={e => setId(e.target.value)}
                placeholder="Enter application ID"
                disabled={Boolean(busy)}
              />
            </div>
            {field('identityDocumentType', { label: 'Identity document type', options: docs })}
            {field('identityDocumentNumber', {
              label: 'Identity document number',
              autoComplete: 'off',
              placeholder: 'DEMO12345'
            })}
          </div>

          <div className="button-row">
            <button
              type="button"
              className="button button-secondary"
              onClick={claim}
              disabled={Boolean(busy) || Boolean(credentials)}
            >
              {busy === 'claim' ? <LoaderCircle size={16} className="spin" /> : <KeyRound size={16} />}
              Claim initial credentials
            </button>
            {apiMode === 'demo' && (
              <button
                type="button"
                className="button button-ghost"
                onClick={() =>
                  setForm(p => ({
                    ...p,
                    identityDocumentType: 'PASSPORT',
                    identityDocumentNumber: 'DEMO12345'
                  }))
                }
              >
                <Sparkles size={15} />
                Use sample identity
              </button>
            )}
          </div>

          {credentials && (
            <div className="credential-box" role="status">
              <div className="credential-head">
                <strong>One-time demonstration credentials</strong>
                <button
                  type="button"
                  className="icon-button"
                  aria-label={show ? 'Hide credentials' : 'Show credentials'}
                  onClick={() => setShow(!show)}
                >
                  {show ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
              <div className="credential-grid">
                <div className="credential-item">
                  <div className="credential-item-head">
                    <span>Card number</span>
                    <button
                      type="button"
                      className={'copy-chip ' + (copiedField === 'card' ? 'copied' : '')}
                      onClick={() => copyValue('card', credentials.cardNumber)}
                    >
                      {copiedField === 'card' ? <Check size={11} /> : <Copy size={11} />}
                      {copiedField === 'card' ? 'Copied' : 'Copy'}
                    </button>
                  </div>
                  <strong>{show ? credentials.cardNumber : '•••• •••• •••• ••••'}</strong>
                </div>
                <div className="credential-item">
                  <div className="credential-item-head">
                    <span>Initial PIN</span>
                    <button
                      type="button"
                      className={'copy-chip ' + (copiedField === 'pin' ? 'copied' : '')}
                      onClick={() => copyValue('pin', credentials.initialPin)}
                    >
                      {copiedField === 'pin' ? <Check size={11} /> : <Copy size={11} />}
                      {copiedField === 'pin' ? 'Copied' : 'Copy'}
                    </button>
                  </div>
                  <strong>{show ? credentials.initialPin : '••••'}</strong>
                </div>
              </div>
              <p>Visible on this screen only. Update your PIN before navigating away.</p>
            </div>
          )}

          <form onSubmit={submit} noValidate>
            <div className="divider pin-divider" />
            <h3 className="section-title">2. Change your PIN</h3>
            <div className="field-grid">
              {field('cardNumber', {
                label: 'Card number',
                autoComplete: 'off',
                placeholder: 'Enter demonstration card number'
              })}
              {field('initialPin', {
                label: 'Initial PIN',
                type: 'password',
                inputMode: 'numeric',
                maxLength: 4,
                autoComplete: 'off',
                placeholder: '••••'
              })}
              {field('newPin', {
                label: 'New PIN',
                type: 'password',
                inputMode: 'numeric',
                maxLength: 4,
                autoComplete: 'new-password',
                placeholder: '••••'
              })}
              {field('confirmPin', {
                label: 'Confirm new PIN',
                type: 'password',
                inputMode: 'numeric',
                maxLength: 4,
                autoComplete: 'new-password',
                placeholder: '••••'
              })}
            </div>

            <div className="pin-meter" aria-live="polite">
              <span>
                {pinsMatch
                  ? 'Ready — new 4-digit PIN confirmed'
                  : form.newPin && form.newPin === form.initialPin
                    ? 'Choose a different PIN from the initial one'
                    : 'Enter 4 digits and confirm your new PIN'}
              </span>
              <span className="pin-dots" aria-hidden="true">
                {[0, 1, 2, 3].map(idx => (
                  <span
                    key={idx}
                    className={'pin-dot ' + (pinsMatch ? 'match' : idx < pinLen ? 'filled' : '')}
                  />
                ))}
              </span>
            </div>

            {failure && (
              <div className="alert error" role="alert">
                <CircleAlert size={18} />
                <span>{failure}</span>
              </div>
            )}
            {success && (
              <div className="alert success" role="status">
                <CheckCircle2 size={18} />
                <span>PIN changed successfully. The security audit entry has been recorded.</span>
              </div>
            )}

            <div className="form-actions">
              <Link className="button button-secondary" to={'/dashboard' + (id ? '?id=' + encodeURIComponent(id) : '')}>
                Back to my card
              </Link>
              <button className="button button-primary" disabled={Boolean(busy)} type="submit">
                {busy === 'change' ? <LoaderCircle className="spin" size={16} /> : <ShieldCheck size={16} />}
                Change PIN
              </button>
            </div>
          </form>
        </section>

        <aside className="panel form-aside">
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
            <h3>Security status</h3>
            <span className={'status-pill ' + (success ? 'approved' : 'processing')}>
              {success ? 'PIN Secured' : 'Awaiting Setup'}
            </span>
          </div>

          <CreditCardVisual
            type={success ? 'PEARL' : 'PLATINUM'}
            holder={success ? 'PIN PROTECTED' : 'DEMO CUSTOMER'}
            maskedNumber={form.cardNumber ? form.cardNumber.slice(0, 18) : '•••• •••• •••• ••••'}
            showHint={false}
          />

          <div className="divider" />

          <div className="checklist">
            <div className="checklist-item done">
              <Lock size={15} />
              <span>One-time credential handoff</span>
            </div>
            <div className="checklist-item done">
              <ShieldCheck size={15} />
              <span>New PIN must differ from initial</span>
            </div>
            <div className="checklist-item done">
              <CheckCircle2 size={15} />
              <span>Audit trail recorded on save</span>
            </div>
          </div>

          <p style={{ fontSize: 12.5 }}>
            Never enter a real banking card number or PIN in this demonstration environment.
          </p>
        </aside>
      </div>
    </div>
  )
}
