import axios from 'axios'
import { demoApi, rememberApplication } from './demoApi'
export const apiMode=import.meta.env.VITE_API_MODE==='gateway'?'gateway':'demo'
export const endpoints={
  applications:'/api/applications',
  credentials:'/api/cards/credentials',
  pinChange:'/api/cards/pin/change'
}
const client=axios.create({baseURL:import.meta.env.VITE_API_BASE_URL||'',timeout:12000,headers:{'Content-Type':'application/json'}})
function unwrap(response){
  const body=response.data
  if(body?.success===false)throw new Error(typeof body.message==='string'?body.message:'Request was not accepted.')
  return body?.data??body
}
function errorMessage(error){
  if(error?.response?.status===404)return 'Application or card not found.'
  if(error?.response?.status===401||error?.response?.status===403)return 'The request was not authorized.'
  if(error?.response?.status>=500)return 'The gateway or backend service is unavailable. Try again.'
  if(!error?.response&&axios.isAxiosError(error))return 'Unable to reach the API gateway. Verify that port 8080 and the backend services are running.'
  const message=error?.response?.data?.message
  return typeof message==='string'?message.slice(0,250):error?.message||'Request failed.'
}
async function request(method,url,data){
  try{return unwrap(await client.request({method,url,data}))}catch(error){throw new Error(errorMessage(error))}
}
function normalizeStatus(data,id){
  if(!data||typeof data!=='object'||!data.status)throw new Error('The application response is missing its status. Confirm the backend API contract.')
  const status=String(data.status).toUpperCase()
  return {...data,applicationId:String(data.applicationId??data.id??id),status:status==='PENDING_APPROVAL'?'PROCESSING':status,cardType:data.cardType?String(data.cardType).toUpperCase():null,creditScore:data.creditScore??data.score??null,creditLimit:data.creditLimit??data.limit??null}
}
const gatewayApi={
  async submitApplication(payload){
    const data=await request('post',endpoints.applications,payload)
    const applicationId=data?.applicationId??data?.id
    if(applicationId===undefined||applicationId===null)throw new Error('The backend did not return an application ID. Confirm the application API.')
    rememberApplication(String(applicationId))
    return {...data,applicationId:String(applicationId)}
  },
  async getApplication(id){return normalizeStatus(await request('get',endpoints.applications+'/'+encodeURIComponent(id)),id)},
  async claimCredentials(payload){
    const data=await request('post',endpoints.credentials,payload)
    const initialPin=data?.initialPin??data?.defaultPin
    if(!data?.cardNumber||initialPin===undefined||initialPin===null)throw new Error('Credential response must include cardNumber and initialPin.')
    return {cardNumber:String(data.cardNumber),initialPin:String(initialPin)}
  },
  async changePin(payload){return request('post',endpoints.pinChange,payload)}
}
export const api=apiMode==='gateway'?gatewayApi:demoApi
