import { useState } from 'react'
import { ArrowLeft, ArrowRight, Check, CircleAlert, LoaderCircle, ShieldCheck } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import FormField from '../components/FormField'
import { api, apiMode } from '../services/api'
import { applicationPayload,demoApplication,initialApplication,steps,validateStep } from '../utils/validation'
const employment=[['EMPLOYED','Employed'],['SELF_EMPLOYED','Self-employed'],['STUDENT','Student'],['UNEMPLOYED','Unemployed'],['RETIRED','Retired']]
const documents=[['PASSPORT','Passport'],['NATIONAL_ID','National ID'],['DRIVING_LICENSE','Driving license']]
export default function ApplyCard(){
  const navigate=useNavigate()
  const [form,setForm]=useState(initialApplication)
  const [step,setStep]=useState(0)
  const [errors,setErrors]=useState({})
  const [busy,setBusy]=useState(false)
  const [failure,setFailure]=useState('')
  const change=e=>{const {name,value}=e.target;setForm(p=>({...p,[name]:value}));setErrors(p=>({...p,[name]:undefined}));setFailure('')}
  const field=(name,props)=><FormField key={name} name={name} value={form[name]} onChange={change} error={errors[name]} disabled={busy} {...props}/>
  async function next(e){
    e.preventDefault()
    const current=validateStep(step,form);setErrors(current)
    if(Object.keys(current).length) return
    if(step<2){setStep(step+1);return}
    for(let i=0;i<3;i++){const invalid=validateStep(i,form);if(Object.keys(invalid).length){setStep(i);setErrors(invalid);return}}
    setBusy(true);setFailure('')
    try{const response=await api.submitApplication(applicationPayload(form));navigate('/status?id='+encodeURIComponent(response.applicationId))}
    catch(error){setFailure(error.message||'Unable to submit your application. Try again.')}
    finally{setBusy(false)}
  }
  return <div className="page-stack">
    <div className="page-heading"><div><h1>Apply for a card</h1><p>Complete your details to start the credit eligibility assessment.</p></div>{apiMode==='demo'&&<button className="button button-secondary" type="button" onClick={()=>{setForm({...demoApplication});setErrors({});setFailure('')}} disabled={busy}>Use sample details</button>}</div>
    <div className="form-layout"><section className="panel form-panel">
      <div className="form-progress" aria-label="Application progress">{steps.map((name,i)=><div key={name} className={'progress-item '+(i===step?'current':i<step?'complete':'')}><span className="progress-circle">{i<step?<Check size={16}/>:i+1}</span><span>{name}</span></div>)}</div>
      <form onSubmit={next} noValidate><h2 className="form-title">{steps[step]}</h2><p className="form-description">Fields are required unless marked optional.</p>
        <div className="field-grid">
          {step===0&&<>{field('firstName',{label:'First name',autoComplete:'off',placeholder:'Demo'})}{field('lastName',{label:'Last name',autoComplete:'off',placeholder:'Customer'})}{field('email',{label:'Email address',type:'email',placeholder:'demo@example.com'})}</>}
          {step===1&&<>{field('employmentStatus',{label:'Employment status',options:employment})}{field('annualSalary',{label:'Annual salary (USD)',type:'number',min:'0',step:'0.01',placeholder:'250000'})}{field('existingCardCount',{label:'Existing credit cards',type:'number',min:'0',step:'1',placeholder:'0'})}</>}
          {step===2&&<>{field('identityDocumentType',{label:'Identity document type',options:documents})}{field('identityDocumentNumber',{label:'Identity document number',autoComplete:'off',placeholder:'DEMO12345',help:'Use a fictional document number for this demonstration.'})}</>}
        </div>
        {failure&&<div className="alert error" role="alert"><CircleAlert size={18}/>{failure}</div>}
        <div className="form-actions"><button type="button" className="button button-secondary" onClick={()=>{setStep(step-1);setErrors({})}} disabled={step===0||busy}><ArrowLeft size={17}/>Back</button><button className="button button-primary" type="submit" disabled={busy}>{busy?<><LoaderCircle className="spin" size={18}/>Submitting...</>:step===2?<>Submit application <Check size={18}/></>:<>Continue <ArrowRight size={18}/></>}</button></div>
      </form>
    </section><aside className="panel form-aside"><span className="step-icon"><ShieldCheck size={24}/></span><h3>Before you submit</h3><p>Only use fictional personal and identity information. The assessment follows the hackathon rules, not actual financial eligibility criteria.</p><div className="divider"/><p><strong>Next:</strong> track the decision, view any approved card, and configure your first-time PIN.</p></aside></div>
  </div>
}
