import { useState } from 'react'
import { CheckCircle2, Clock, FileWarning, LoaderCircle, RefreshCw, Search, ArrowRight } from 'lucide-react'
import { Link,useSearchParams } from 'react-router-dom'
import StatusPill from '../components/StatusPill'
import useApplication from '../hooks/useApplication'
import { lastApplication,rememberApplication } from '../services/demoApi'
import { cardLabel,money } from '../utils/format'
export default function ApplicationStatus(){
  const [params,setParams]=useSearchParams()
  const id=params.get('id')||lastApplication()
  const [input,setInput]=useState(id)
  const {data,error,loading,refresh}=useApplication(id)
  function track(event){event.preventDefault();const value=input.trim();if(!value)return;rememberApplication(value);setParams({id:value});if(value===id)refresh()}
  const processing=data&&['PROCESSING','PENDING','SUBMITTED'].includes(data.status)
  return <div className="page-stack"><div className="page-heading"><div><h1>Track application</h1><p>Check your current decision and available next steps.</p></div></div>
    <section className="panel search-panel"><form className="search-form" onSubmit={track}><label className="field flex-field"><span>Application reference</span><input value={input} onChange={e=>setInput(e.target.value)} placeholder="Enter application ID" required/></label><button className="button button-primary" type="submit" disabled={!input.trim()}><Search size={18}/>Track</button></form></section>
    {!id&&<div className="panel empty-state"><Search size={32}/><h2>No application selected</h2><p>Submit a new application or enter an existing application reference.</p><Link to="/apply" className="button button-primary">Apply for a card</Link></div>}
    {error&&<div role="alert" className="alert error">{error}<button className="text-button" onClick={refresh}>Retry</button></div>}
    {loading&&!data&&!error&&<div className="panel loading-state"><LoaderCircle className="spin" size={23}/>Retrieving application...</div>}
    {data&&<><section className="panel decision-panel"><div className="decision-head"><div><h2>Application decision</h2><p className="reference">Reference: {data.applicationId||id}</p></div><StatusPill status={data.status}/></div><div className="metric-grid"><div><span>Credit score</span><strong>{data.creditScore??'—'}</strong><small>Hackathon score</small></div><div><span>Card type</span><strong>{cardLabel(data.cardType)}</strong><small>Eligibility decision</small></div><div><span>Credit limit</span><strong>{money(data.creditLimit)}</strong><small>USD</small></div></div>
    <div className="timeline"><div className="timeline-item done"><CheckCircle2 size={23}/><div><strong>Application submitted</strong><p>Your application has been received.</p></div></div><div className={'timeline-item '+(!processing?'done':'')} >{processing?<Clock size={23}/>:<CheckCircle2 size={23}/>}<div><strong>Credit assessment</strong><p>{processing?'Waiting for service decision.':'Credit assessment completed.'}</p></div></div><div className="timeline-item">{data.status==='APPROVED'?<CheckCircle2 size={23}/>:data.status==='DOCUMENTS_REQUIRED'?<FileWarning size={23}/>:<Clock size={23}/>}<div><strong>{data.status==='APPROVED'?'Card approved':data.status==='DOCUMENTS_REQUIRED'?'Additional documents required':data.status==='REJECTED'?'Application rejected':'Card decision pending'}</strong><p>{data.status==='APPROVED'?'View your card and claim demo credentials.':data.status==='DOCUMENTS_REQUIRED'?'Further document processing is outside this demo.':'Check your application status for updates.'}</p></div></div></div>
    <div className="button-row"><button className="button button-secondary" onClick={refresh} disabled={loading}><RefreshCw size={17} className={loading?'spin':''}/>Refresh</button>{data.status==='APPROVED'&&<Link className="button button-primary" to={'/dashboard?id='+encodeURIComponent(id)}>View my card <ArrowRight size={17}/></Link>}</div></section></>}
  </div>
}
