import { CheckCircle2, FileWarning, LoaderCircle, XCircle } from 'lucide-react'

export default function StatusPill({ status }) {
  const approved = status === 'APPROVED'
  const needsDocs = status === 'DOCUMENTS_REQUIRED'
  const rejected = status === 'REJECTED'
  const Icon = approved ? CheckCircle2 : needsDocs ? FileWarning : rejected ? XCircle : LoaderCircle
  const variant = approved ? 'approved' : needsDocs ? 'documents' : rejected ? 'rejected' : 'processing'
  const text = approved ? 'Approved' : needsDocs ? 'Documents required' : rejected ? 'Rejected' : 'Processing'

  return (
    <span className={'status-pill ' + variant}>
      <Icon size={14} className={variant === 'processing' ? 'spin' : undefined} />
      {text}
    </span>
  )
}
