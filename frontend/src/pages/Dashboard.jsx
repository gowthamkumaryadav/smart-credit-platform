import { CreditCard, LoaderCircle, ShieldCheck, ArrowRight } from 'lucide-react'
import { Link,useSearchParams } from 'react-router-dom'
import CreditCardVisual from '../components/CreditCardVisual'
import StatusPill from '../components/StatusPill'
import useApplication from '../hooks/useApplication'
import { lastApplication } from '../services/demoApi'
import { cardLabel,money } from '../utils/format'
export default function Dashboard(){
  const [params]=useSearchParams()
  const id=params.get('id')||lastApplication()
  const {data,error,loading,refresh}=useApplication(id)
  return <div className="page-stack"><div className="page-heading"><div><h1>My card</h1><p>Review your approved card and first-time PIN status.</p></div></div>
    {!id&&<section className="panel empty-state"><CreditCard size={34}/><h2>No application selected</h2><p>Track an application to view your card.</p><Link to="/status" className="button button-primary">Track application</Link></section>}
    {error&&<div className="alert error" role="alert">{error}<button className="text-button" onClick={refresh}>Retry</button></div>}
    {loading&&!data&&!error&&<div className="panel loading-state"><LoaderCircle className="spin" size={22}/>Loading card details...</div>}
    {data&&data.status!=='APPROVED'&&<section className="panel empty-state"><CreditCard size={31}/><StatusPill status={data.status}/><h2>No approved card yet</h2><p>Check the application decision before setting up a card PIN.</p><Link className="button button-secondary" to={'/status?id='+encodeURIComponent(id)}>View status</Link></section>}
    {data?.status==='APPROVED'&&<div className="dashboard-grid"><section className="panel dashboard-card"><div className="decision-head"><h2>Your card</h2><StatusPill status={data.status}/></div><CreditCardVisual type={data.cardType||'VISA'} maskedNumber={data.maskedCardNumber||'•••• •••• •••• ••••'}/><div className="dashboard-limit"><span>Approved credit limit</span><strong>{money(data.creditLimit)}</strong></div><div className="divider"/><div className="details-row"><span>Card type</span><strong>{cardLabel(data.cardType)}</strong></div><div className="details-row"><span>Credit score</span><strong>{data.creditScore??'—'}</strong></div></section><section className="panel pin-summary"><span className="step-icon"><ShieldCheck size={25}/></span><h2>First-time PIN setup</h2><p>{data.pinChanged?'Your demonstration PIN has been updated.':'Claim your demonstration card credentials and set a new PIN.'}</p><div className={'status-pill '+(data.pinChanged?'approved':'documents')}>{data.pinChanged?'PIN configured':'Setup required'}</div><Link className="button button-primary" to={'/pin?id='+encodeURIComponent(id)}>{data.pinChanged?'View PIN management':'Set up PIN'} <ArrowRight size={17}/></Link></section></div>}
  </div>
}
