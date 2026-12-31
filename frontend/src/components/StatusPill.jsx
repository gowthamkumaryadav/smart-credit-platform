import { CheckCircle2, Clock, FileWarning, XCircle } from 'lucide-react'
export default function StatusPill({status}){
  const approved=status==='APPROVED',needsDocs=status==='DOCUMENTS_REQUIRED',rejected=status==='REJECTED'
  const Icon=approved?CheckCircle2:needsDocs?FileWarning:rejected?XCircle:Clock
  return <span className={'status-pill '+(approved?'approved':needsDocs?'documents':rejected?'rejected':'processing')}><Icon size={15}/>{approved?'Approved':needsDocs?'Documents required':rejected?'Rejected':'Processing'}</span>
}
