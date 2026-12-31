export const money=value=>value===null||value===undefined?'—':new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:0}).format(value)
export const cardLabel=value=>value?value[0]+value.slice(1).toLowerCase():'—'
export const idText=id=>id?String(id):'—'
