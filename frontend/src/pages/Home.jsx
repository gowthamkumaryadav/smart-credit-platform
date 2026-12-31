import { ArrowRight, ChartNoAxesCombined, FileText, ShieldCheck } from 'lucide-react'
import { Link } from 'react-router-dom'
import CreditCardVisual from '../components/CreditCardVisual'
const steps = [
  ['Submit your application','Enter your customer, employment and identity document details.',FileText],
  ['Get an eligibility decision','Follow the automatic credit assessment and card decision.',ChartNoAxesCombined],
  ['Set up your card PIN','Claim demonstration credentials and configure a new PIN.',ShieldCheck]
]
export default function Home() {
  return <div className="page-stack">
    <div className="page-heading"><div><h1>Overview</h1><p>Apply, track and manage your credit card in one place.</p></div></div>
    <section className="hero-panel"><div className="hero-copy"><h2>Make your next move with SmartCredit.</h2><p>A simpler way to apply for a card, understand your eligibility and complete your first-time PIN setup.</p><div className="button-row"><Link className="button button-primary" to="/apply">Apply now <ArrowRight size={18}/></Link><Link className="button button-hero-secondary" to="/status">Track application</Link></div></div><div className="hero-card"><CreditCardVisual/><span className="hero-card-caption">Illustrative card preview</span></div></section>
    <section><div className="section-heading"><h2>How it works</h2></div><div className="step-grid">{steps.map(([title,description,Icon])=><article className="panel step-panel" key={title}><span className="step-icon"><Icon size={23}/></span><h3>{title}</h3><p>{description}</p></article>)}</div></section>
  </div>
}
