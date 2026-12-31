import { useState } from 'react'
import { CheckCircle2, CircleAlert, Eye, EyeOff, KeyRound, LoaderCircle, ShieldCheck } from 'lucide-react'
import { Link,useSearchParams } from 'react-router-dom'
import FormField from '../components/FormField'
import { api,apiMode } from '../services/api'
import { lastApplication } from '../services/demoApi'
import { validatePin } from '../utils/validation'
const docs=[['PASSPORT','Passport'],['NATIONAL_ID','National ID'],['DRIVING_LICENSE','Driving license']]
const empty={cardNumber:'',identityDocumentType:'',identityDocumentNumber:'',initialPin:'',newPin:'',confirmPin:''}
export default function SetupPin(){
  const [params]=useSearchParams()
  const [id,setId]=useState(params.get('id')||lastApplication())
  const [form,setForm]=useState(empty)
  const [errors,setErrors]=useState({})
  const [credentials,setCredentials]=useState(null)
  const [show,setShow]=useState(false)
  const [busy,setBusy]=useState('')
  const [failure,setFailure]=useState('')
  const [success,setSuccess]=useState(false)
  const change=e=>{const {name,value}=e.target;setForm(p=>({...p,[name]:value}));setErrors(p=>({...p,[name]:undefined}));setFailure('');setSuccess(false)}
  const field=(name,props)=><FormField name={name} value={form[name]} onChange={change} error={errors[name]} disabled={Boolean(busy)} {...props}/>
  async function claim(){
    setFailure('');setSuccess(false)
    if(!id.trim()||!form.identityDocumentType||!form.identityDocumentNumber.trim()){setFailure('Enter the application reference and identity document details first.');return}
    setBusy('claim')
    try{const c=await api.claimCredentials({applicationId:id.trim(),identityDocumentType:form.identityDocumentType,identityDocumentNumber:form.identityDocumentNumber.trim()});setCredentials(c);setForm(p=>({...p,cardNumber:c.cardNumber,initialPin:c.initialPin}));setShow(true)}
    catch(error){setFailure(error.message||'Unable to claim credentials.')}
    finally{setBusy('')}
  }
  async function submit(e){
    e.preventDefault();const invalid=validatePin(form);setErrors(invalid);setFailure('');setSuccess(false)
    if(Object.keys(invalid).length)return
    setBusy('change')
    try{await api.changePin({...form,cardNumber:form.cardNumber.trim(),identityDocumentNumber:form.identityDocumentNumber.trim()});setSuccess(true);setCredentials(null);setForm({...empty});setShow(false)}
    catch(error){setFailure(error.message||'Unable to change PIN.')}
    finally{setBusy('')}
  }
  return <div className="page-stack">
    <div className="page-heading"><div><h1>PIN management</h1><p>Claim demonstration credentials and replace your first-time PIN.</p></div></div>
    <div className="form-layout"><section className="panel form-panel"><div className="form-title-row"><span className="step-icon"><KeyRound size={23}/></span><h2 className="form-title">First-time PIN setup</h2></div><p className="form-description">Use the identity details from your application. Never enter a real card PIN here.</p>
      <div className="field-grid claim-fields"><div className="field"><label htmlFor="applicationRef">Application reference</label><input id="applicationRef" value={id} onChange={e=>setId(e.target.value)} placeholder="Enter application ID" disabled={Boolean(busy)}/></div>{field('identityDocumentType',{label:'Identity document type',options:docs})}{field('identityDocumentNumber',{label:'Identity document number',autoComplete:'off',placeholder:'DEMO12345'})}</div>
      <div className="button-row"><button type="button" className="button button-secondary" onClick={claim} disabled={Boolean(busy)||Boolean(credentials)}>{busy==='claim'?<LoaderCircle size={17} className="spin"/>:<KeyRound size={17}/>}Claim initial credentials</button>{apiMode==='demo'&&<button type="button" className="button button-secondary" onClick={()=>setForm(p=>({...p,identityDocumentType:'PASSPORT',identityDocumentNumber:'DEMO12345'}))}>Use sample identity</button>}</div>
      {credentials&&<div className="credential-box" role="status"><div className="credential-head"><strong>One-time demonstration credentials</strong><button type="button" className="icon-button" aria-label={show?'Hide credentials':'Show credentials'} onClick={()=>setShow(!show)}>{show?<EyeOff size={19}/>:<Eye size={19}/>}</button></div><div className="credential-grid"><div><span>Card number</span><strong>{show?credentials.cardNumber:'•••• •••• •••• ••••'}</strong></div><div><span>Initial PIN</span><strong>{show?credentials.initialPin:'••••'}</strong></div></div><p>Available on this screen only. Set your new PIN before leaving.</p></div>}
      <form onSubmit={submit} noValidate><div className="divider pin-divider"/><h3 className="section-title">Change your PIN</h3><div className="field-grid">
        {field('cardNumber',{label:'Card number',autoComplete:'off',placeholder:'Enter demonstration card number'})}
        {field('initialPin',{label:'Initial PIN',type:'password',inputMode:'numeric',maxLength:4,autoComplete:'off',placeholder:'••••'})}
        {field('newPin',{label:'New PIN',type:'password',inputMode:'numeric',maxLength:4,autoComplete:'new-password',placeholder:'••••'})}
        {field('confirmPin',{label:'Confirm new PIN',type:'password',inputMode:'numeric',maxLength:4,autoComplete:'new-password',placeholder:'••••'})}
      </div>
      {failure&&<div className="alert error" role="alert"><CircleAlert size={18}/>{failure}</div>}
      {success&&<div className="alert success" role="status"><CheckCircle2 size={18}/>PIN changed successfully. The demo audit entry has been recorded.</div>}
      <div className="form-actions"><Link className="button button-secondary" to={'/dashboard'+(id?'?id='+encodeURIComponent(id):'')}>Back to my card</Link><button className="button button-primary" disabled={Boolean(busy)} type="submit">{busy==='change'?<LoaderCircle className="spin" size={17}/>:<ShieldCheck size={17}/>}Change PIN</button></div></form>
    </section><aside className="panel form-aside"><span className="step-icon"><ShieldCheck size={24}/></span><h3>Keep your PIN private</h3><p>Choose four digits, confirm your new PIN, and avoid sharing it. This is a simulated card workflow, not a real banking service.</p><div className="divider"/><p>Initial credentials are meant for a single first-time setup. Never use actual customer information in the demo.</p></aside></div>
  </div>
}
