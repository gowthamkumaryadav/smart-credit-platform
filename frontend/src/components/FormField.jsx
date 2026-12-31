export default function FormField({label,name,value,onChange,error,options,help,...props}){
  const attributes={id:name,name,value,onChange,'aria-invalid':Boolean(error),'aria-describedby':error?name+'-error':help?name+'-help':undefined,...props}
  return <div className="field"><label htmlFor={name}>{label}</label>{options?<select {...attributes}><option value="">Select an option</option>{options.map(([v,l])=><option key={v} value={v}>{l}</option>)}</select>:<input {...attributes}/>}
    {error?<span className="field-error" id={name+'-error'}>{error}</span>:help?<small id={name+'-help'}>{help}</small>:null}
  </div>
}
