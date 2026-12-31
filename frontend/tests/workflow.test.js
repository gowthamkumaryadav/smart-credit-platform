import test from 'node:test'
import assert from 'node:assert/strict'
import {initialApplication,demoApplication,applicationPayload,validateStep,validatePin} from '../src/utils/validation.js'
import {calculateScore,cardDecision,demoApi,demoStore} from '../src/services/demoApi.js'

const storage=new Map()
Object.defineProperty(globalThis,'sessionStorage',{configurable:true,value:{getItem:k=>storage.get(k)??null,setItem:(k,v)=>storage.set(k,v),removeItem:k=>storage.delete(k)}})

test('mandatory fields and salary/card count boundaries',()=>{
  assert.ok(validateStep(0,initialApplication).firstName)
  assert.ok(validateStep(1,{...demoApplication,annualSalary:'-1'}).annualSalary)
  assert.ok(validateStep(1,{...demoApplication,existingCardCount:'1.5'}).existingCardCount)
  assert.ok(validateStep(2,{...demoApplication,identityDocumentNumber:'!'}).identityDocumentNumber)
  for(let step=0;step<3;step++)assert.deepEqual(validateStep(step,demoApplication),{})
  assert.equal(applicationPayload(demoApplication).annualSalary,250000)
})

test('credit rating mapping and exact boundary values',()=>{
  assert.equal(calculateScore(200001,0),500)
  assert.equal(calculateScore(200000,0),150)
  assert.equal(calculateScore(50000,0),150)
  assert.equal(calculateScore(49999,0),50)
  assert.equal(calculateScore(250000,2),300)
  assert.deepEqual(cardDecision(500),{cardType:'PLATINUM',creditLimit:40000})
  assert.deepEqual(cardDecision(300),{cardType:'GOLD',creditLimit:20000})
  assert.deepEqual(cardDecision(150),{cardType:'VISA',creditLimit:10000})
  assert.equal(cardDecision(50).creditLimit,null)
})

test('PIN confirmation, length, and reuse validation',()=>{
  const form={cardNumber:'DEMO-1234',identityDocumentType:'PASSPORT',identityDocumentNumber:'DEMO12345',initialPin:'1234',newPin:'5678',confirmPin:'5678'}
  assert.deepEqual(validatePin(form),{})
  assert.ok(validatePin({...form,confirmPin:'1111'}).confirmPin)
  assert.ok(validatePin({...form,newPin:'12'}).newPin)
  assert.ok(validatePin({...form,newPin:'1234',confirmPin:'1234'}).newPin)
})

test('demo application, status, one-time credential claim and PIN change',async()=>{
  storage.clear()
  const result=await demoApi.submitApplication(applicationPayload(demoApplication))
  const id=result.applicationId
  assert.equal((await demoApi.getApplication(id)).status,'PROCESSING')
  const records=demoStore.load();records[0].createdAt-=3000;demoStore.save(records)
  const approved=await demoApi.getApplication(id)
  assert.equal(approved.status,'APPROVED');assert.equal(approved.creditLimit,40000)
  const request={applicationId:id,identityDocumentType:'PASSPORT',identityDocumentNumber:'DEMO12345'}
  await assert.rejects(()=>demoApi.claimCredentials({...request,identityDocumentNumber:'WRONG123'}))
  const credentials=await demoApi.claimCredentials(request)
  assert.match(credentials.cardNumber,/^DEMO-/);assert.match(credentials.initialPin,/^\d{4}$/)
  await assert.rejects(()=>demoApi.claimCredentials(request))
  const newPin=credentials.initialPin==='1234'?'5678':'1234'
  await assert.rejects(()=>demoApi.changePin({...request,...credentials,initialPin:'xxxx',newPin,confirmPin:newPin}))
  await demoApi.changePin({...request,...credentials,newPin,confirmPin:newPin})
  assert.equal((await demoApi.getApplication(id)).pinChanged,true)
  const record=demoStore.load()[0];assert.equal(record.audit[0].action,'PIN_CHANGED');assert.notEqual(record.pinHash,newPin);assert.equal(record.initialPin,undefined)
})

test('documents required and existing score is reused',async()=>{
  const payload=applicationPayload({...demoApplication,identityDocumentNumber:'DEMO-LOW',annualSalary:'10000'})
  const first=await demoApi.submitApplication(payload)
  let records=demoStore.load();records.find(r=>r.applicationId===first.applicationId).createdAt-=3000;demoStore.save(records)
  assert.equal((await demoApi.getApplication(first.applicationId)).status,'DOCUMENTS_REQUIRED')
  await assert.rejects(()=>demoApi.claimCredentials({applicationId:first.applicationId,identityDocumentType:payload.identityDocumentType,identityDocumentNumber:payload.identityDocumentNumber}))
  const second=await demoApi.submitApplication({...payload,annualSalary:250000})
  records=demoStore.load();records.find(r=>r.applicationId===second.applicationId).createdAt-=3000;demoStore.save(records)
  assert.equal((await demoApi.getApplication(second.applicationId)).creditScore,50)
})
