const KEY='smartcredit.demo.v1'
const LAST='smartcredit.lastApplication'
const sleep=(ms)=>new Promise(resolve=>setTimeout(resolve,ms))
function load(){try{return JSON.parse(sessionStorage.getItem(KEY)||'[]')}catch{return []}}
function save(records){sessionStorage.setItem(KEY,JSON.stringify(records))}
export async function fingerprint(value){
  const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode(value))
  return Array.from(new Uint8Array(digest),b=>b.toString(16).padStart(2,'0')).join('')
}
export function calculateScore(salary,cards){return cards>=2?300:salary>200000?500:salary>=50000?150:50}
export function cardDecision(score){
  return ({500:{cardType:'PLATINUM',creditLimit:40000},300:{cardType:'GOLD',creditLimit:20000},150:{cardType:'VISA',creditLimit:10000},50:{cardType:null,creditLimit:null}})[score]
}
export function rememberApplication(id){sessionStorage.setItem(LAST,id)}
export function lastApplication(){return sessionStorage.getItem(LAST)||''}
export function decisionView(record){
  const status=Date.now()-record.createdAt<2200?'PROCESSING':record.creditScore===50?'DOCUMENTS_REQUIRED':'APPROVED'
  return {applicationId:record.applicationId,status,creditScore:status==='PROCESSING'?null:record.creditScore,cardType:status==='PROCESSING'?null:record.cardType,creditLimit:status==='PROCESSING'?null:record.creditLimit,maskedCardNumber:status==='APPROVED'?record.maskedCardNumber:null,pinChanged:record.pinChanged||false,credentialsClaimed:record.credentialsClaimed||false}
}
export const demoApi={
  async submitApplication(payload){
    await sleep(350)
    const records=load()
    const identityHash=await fingerprint(payload.identityDocumentType+':'+payload.identityDocumentNumber.toUpperCase())
    const saved=records.find(r=>r.identityHash===identityHash)
    const creditScore=saved?.creditScore??calculateScore(payload.annualSalary,payload.existingCardCount)
    const applicationId=crypto.randomUUID()
    const lastFour=String(crypto.getRandomValues(new Uint32Array(1))[0]%10000).padStart(4,'0')
    records.push({applicationId,identityHash,creditScore,...cardDecision(creditScore),maskedCardNumber:'•••• •••• •••• '+lastFour,createdAt:Date.now(),pinChanged:false,credentialsClaimed:false})
    save(records);rememberApplication(applicationId)
    return {applicationId,status:'PROCESSING'}
  },
  async getApplication(id){
    await sleep(230)
    const record=load().find(r=>r.applicationId===id)
    if(!record) throw new Error('Application not found in this demo session.')
    return decisionView(record)
  }
}
export const demoStore={load,save}

Object.assign(demoApi,{
  async claimCredentials(payload){
    await sleep(300)
    const records=load()
    const r=records.find(record=>record.applicationId===payload.applicationId)
    if(!r||decisionView(r).status!=='APPROVED')throw new Error('Approved application not found.')
    const hash=await fingerprint(payload.identityDocumentType+':'+payload.identityDocumentNumber.toUpperCase())
    if(hash!==r.identityHash)throw new Error('Identity document details do not match.')
    if(r.credentialsClaimed)throw new Error('Initial credentials have already been claimed.')
    const initialPin=String(crypto.getRandomValues(new Uint32Array(1))[0]%10000).padStart(4,'0')
    r.cardNumber='DEMO-'+r.applicationId.slice(0,8).toUpperCase()+'-'+r.maskedCardNumber.slice(-4)
    r.pinHash=await fingerprint(r.cardNumber+':'+initialPin)
    r.credentialsClaimed=true;save(records)
    return {cardNumber:r.cardNumber,initialPin}
  },
  async changePin(payload){
    await sleep(300)
    const records=load(),r=records.find(record=>record.cardNumber===payload.cardNumber)
    if(!r||!r.credentialsClaimed||r.pinChanged)throw new Error('Initial credentials are invalid or already used.')
    const idHash=await fingerprint(payload.identityDocumentType+':'+payload.identityDocumentNumber.toUpperCase())
    const pinHash=await fingerprint(r.cardNumber+':'+payload.initialPin)
    if(idHash!==r.identityHash||pinHash!==r.pinHash)throw new Error('Card, PIN or identity details are incorrect.')
    if(!/^\d{4}$/.test(payload.newPin)||payload.newPin!==payload.confirmPin||payload.newPin===payload.initialPin)throw new Error('New PIN is invalid.')
    r.pinHash=await fingerprint(r.cardNumber+':'+payload.newPin)
    r.pinChanged=true;r.audit=[{action:'PIN_CHANGED',timestamp:new Date().toISOString()}];save(records)
    return {message:'PIN changed successfully'}
  }
})
