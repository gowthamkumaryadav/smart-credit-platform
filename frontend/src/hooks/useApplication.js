import { useEffect,useState } from 'react'
import { api } from '../services/api'
export default function useApplication(id){
  const [state,setState]=useState({id:'',data:null,error:'',loading:false})
  const [version,setVersion]=useState(0)
  useEffect(()=>{
    if(!id)return
    let active=true,timer
    async function load(){
      if(!active)return
      setState(previous=>({id,data:previous.id===id?previous.data:null,error:'',loading:true}))
      try{
        const data=await api.getApplication(id)
        if(!active)return
        setState({id,data,error:'',loading:false})
        if(['PROCESSING','PENDING','SUBMITTED'].includes(data.status))timer=setTimeout(load,1800)
      }catch(error){if(active)setState({id,data:null,error:error.message||'Unable to retrieve application.',loading:false})}
    }
    load()
    return ()=>{active=false;clearTimeout(timer)}
  },[id,version])
  return {...(state.id===id?state:{id,data:null,error:'',loading:Boolean(id)}),refresh:()=>setVersion(v=>v+1)}
}
