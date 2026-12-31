import { useState } from 'react'
import { ArrowLeft, ArrowRight, Check, CircleAlert, LoaderCircle, ShieldCheck, Sparkles } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import CreditCardVisual from '../components/CreditCardVisual'
import FormField from '../components/FormField'
import { api, apiMode } from '../services/api'
import { calculateScore, cardDecision } from '../services/demoApi'
import { money } from '../utils/format'
import { applicationPayload, demoApplication, initialApplication, steps, validateStep } from '../utils/validation'

const employment = [
  ['EMPLOYED', 'Employed'],
  ['SELF_EMPLOYED', 'Self-employed'],
  ['STUDENT', 'Student'],
  ['UNEMPLOYED', 'Unemployed'],
  ['RETIRED', 'Retired']
]
const documents = [
  ['PASSPORT', 'Passport'],
  ['NATIONAL_ID', 'National ID'],
  ['DRIVING_LICENSE', 'Driving license']
]

export default function ApplyCard() {
  const navigate = useNavigate()
  const [form, setForm] = useState(initialApplication)
  const [step, setStep] = useState(0)
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState('')

  const change = e => {
    const { name, value } = e.target
    setForm(p => ({ ...p, [name]: value }))
    setErrors(p => ({ ...p, [name]: undefined }))
    setFailure('')
  }

  const field = (name, props) => (
    <FormField
      key={name}
      name={name}
      value={form[name]}
      onChange={change}
      error={errors[name]}
      disabled={busy}
      {...props}
    />
  )

  async function next(e) {
    e.preventDefault()
    const current = validateStep(step, form)
    setErrors(current)
    if (Object.keys(current).length) return
    if (step < 2) {
      setStep(step + 1)
      return
    }
    for (let i = 0; i < 3; i++) {
      const invalid = validateStep(i, form)
      if (Object.keys(invalid).length) {
        setStep(i)
        setErrors(invalid)
        return
      }
    }
    setBusy(true)
    setFailure('')
    try {
      const response = await api.submitApplication(applicationPayload(form))
      navigate('/status?id=' + encodeURIComponent(response.applicationId))
    } catch (error) {
      setFailure(error.message || 'Unable to submit your application. Try again.')
    } finally {
      setBusy(false)
    }
  }

  const liveHolder = [form.firstName, form.lastName].filter(Boolean).join(' ').trim().toUpperCase() || 'YOUR NAME HERE'
  const hasFinancials = form.annualSalary !== '' && Number.isFinite(Number(form.annualSalary)) && Number(form.annualSalary) >= 0
  const estScore = hasFinancials ? calculateScore(Number(form.annualSalary), Number(form.existingCardCount || 0)) : null
  const estDecision = estScore !== null ? cardDecision(estScore) : null
  const previewType = estDecision?.cardType || 'PEARL'
  const progressWidth = step === 0 ? '0%' : step === 1 ? '50%' : '100%'

  return (
    <div className="page-stack">
      <div className="page-heading anim-enter">
        <div>
          <span className="eyebrow">Onboarding</span>
          <h1>Apply for a card</h1>
          <p>Complete your details to start the automated credit eligibility assessment.</p>
        </div>
        {apiMode === 'demo' && (
          <button
            className="button button-secondary"
            type="button"
            onClick={() => {
              setForm({ ...demoApplication })
              setErrors({})
              setFailure('')
            }}
            disabled={busy}
          >
            <Sparkles size={16} />
            Use sample details
          </button>
        )}
      </div>

      <div className="form-layout anim-enter anim-delay-1">
        <section className="panel form-panel">
          <div className="form-progress" aria-label="Application progress">
            <div className="progress-track" aria-hidden="true">
              <div className="progress-track-fill" style={{ width: progressWidth }} />
            </div>
            {steps.map((name, i) => (
              <div key={name} className={'progress-item ' + (i === step ? 'current' : i < step ? 'complete' : '')}>
                <span className="progress-circle">
                  {i < step ? <Check size={15} strokeWidth={2.6} /> : i + 1}
                </span>
                <span>{name}</span>
              </div>
            ))}
          </div>

          <form onSubmit={next} noValidate>
            <div key={step} className="form-step-animate">
              <h2 className="form-title">{steps[step]}</h2>
              <p className="form-description">
                {step === 0 && 'Tell us who is applying. This name will appear on your preview card.'}
                {step === 1 && 'Employment and income help determine your credit rating tier and limit.'}
                {step === 2 && 'Verify with a fictional identity document number for this sandbox.'}
              </p>

              <div className="field-grid">
                {step === 0 && (
                  <>
                    {field('firstName', { label: 'First name', autoComplete: 'off', placeholder: 'Demo' })}
                    {field('lastName', { label: 'Last name', autoComplete: 'off', placeholder: 'Customer' })}
                    {field('email', {
                      label: 'Email address',
                      type: 'email',
                      placeholder: 'demo@example.com',
                      className: 'field-span-2'
                    })}
                  </>
                )}
                {step === 1 && (
                  <>
                    {field('employmentStatus', {
                      label: 'Employment status',
                      options: employment,
                      className: 'field-span-2'
                    })}
                    {field('annualSalary', {
                      label: 'Annual salary (INR)',
                      type: 'number',
                      min: '0',
                      step: '0.01',
                      placeholder: '250000'
                    })}
                    {field('existingCardCount', {
                      label: 'Existing credit cards',
                      type: 'number',
                      min: '0',
                      step: '1',
                      placeholder: '0'
                    })}
                  </>
                )}
                {step === 2 && (
                  <>
                    {field('identityDocumentType', {
                      label: 'Identity document type',
                      options: documents
                    })}
                    {field('identityDocumentNumber', {
                      label: 'Identity document number',
                      autoComplete: 'off',
                      placeholder: 'DEMO12345',
                      help: 'Use a fictional document number for this demonstration.'
                    })}
                  </>
                )}
              </div>
            </div>

            {failure && (
              <div className="alert error" role="alert">
                <CircleAlert size={18} />
                <span>{failure}</span>
              </div>
            )}

            <div className="form-actions">
              <button
                type="button"
                className="button button-secondary"
                onClick={() => {
                  setStep(step - 1)
                  setErrors({})
                }}
                disabled={step === 0 || busy}
              >
                <ArrowLeft size={16} />
                Back
              </button>
              <button className="button button-primary" type="submit" disabled={busy}>
                {busy ? (
                  <>
                    <LoaderCircle className="spin" size={17} />
                    Submitting...
                  </>
                ) : step === 2 ? (
                  <>
                    Submit application <Check size={17} />
                  </>
                ) : (
                  <>
                    Continue <ArrowRight size={17} />
                  </>
                )}
              </button>
            </div>
          </form>
        </section>

        <aside className="panel form-aside">
          <div className="section-heading" style={{ marginBottom: 0 }}>
            <div>
              <h3>Live card preview</h3>
              <p style={{ fontSize: 12.5 }}>Updates as you enter your details</p>
            </div>
          </div>

          <CreditCardVisual
            type={previewType}
            holder={liveHolder}
            maskedNumber="•••• •••• •••• ••••"
            showHint={false}
          />

          {estDecision && apiMode === 'demo' && (
            <div className="estimate-box">
              <div className="estimate-row">
                <span>Estimated rating</span>
                <strong>{estScore} pts</strong>
              </div>
              <div className="estimate-row">
                <span>Projected tier</span>
                <strong>{estDecision.cardType || 'Docs required'}</strong>
              </div>
              <div className="estimate-row">
                <span>Projected limit</span>
                <strong>{estDecision.creditLimit ? money(estDecision.creditLimit) : 'Review'}</strong>
              </div>
            </div>
          )}

          <div className="divider" />

          <div className="checklist">
            <div className="checklist-item done">
              <ShieldCheck size={16} />
              <span>Use fictional details only</span>
            </div>
            <div className="checklist-item done">
              <Check size={16} />
              <span>Instant automated scoring</span>
            </div>
            <div className="checklist-item done">
              <Check size={16} />
              <span>One-time PIN setup on approval</span>
            </div>
          </div>
        </aside>
      </div>
    </div>
  )
}
