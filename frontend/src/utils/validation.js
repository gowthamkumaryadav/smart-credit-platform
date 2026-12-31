export const initialApplication={firstName:'',lastName:'',email:'',employmentStatus:'',annualSalary:'',existingCardCount:'',identityDocumentType:'',identityDocumentNumber:''}
export const demoApplication={firstName:'Demo',lastName:'Customer',email:'demo@example.com',employmentStatus:'EMPLOYED',annualSalary:'250000',existingCardCount:'0',identityDocumentType:'PASSPORT',identityDocumentNumber:'DEMO12345'}
export const steps=['Personal details','Employment','Identity document']
export function validateStep(step,form) {
  const errors={}
  if(step===0){
    for(const name of ['firstName','lastName']) if(!form[name].trim()||form[name].trim().length>60) errors[name]='Enter a name of 1–60 characters.'
    if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) errors.email='Enter a valid email address.'
  } else if(step===1){
    if(!form.employmentStatus) errors.employmentStatus='Select employment status.'
    if(String(form.annualSalary).trim()===''||!Number.isFinite(Number(form.annualSalary))||Number(form.annualSalary)<0) errors.annualSalary='Enter a nonnegative annual salary.'
    if(String(form.existingCardCount).trim()===''||!Number.isSafeInteger(Number(form.existingCardCount))||Number(form.existingCardCount)<0) errors.existingCardCount='Enter a nonnegative whole number.'
  } else {
    if(!form.identityDocumentType) errors.identityDocumentType='Select a document type.'
    if(!/^[A-Za-z0-9-]{4,30}$/.test(form.identityDocumentNumber.trim())) errors.identityDocumentNumber='Use 4–30 letters, digits or hyphens.'
  }
  return errors
}
export function applicationPayload(form) {
  return {...form,firstName:form.firstName.trim(),lastName:form.lastName.trim(),email:form.email.trim(),annualSalary:Number(form.annualSalary),existingCardCount:Number(form.existingCardCount),identityDocumentNumber:form.identityDocumentNumber.trim()}
}

export function validatePin(form){
  const errors={}
  if(!form.cardNumber.trim())errors.cardNumber='Enter your demonstration card number.'
  if(!form.identityDocumentType)errors.identityDocumentType='Select an identity document type.'
  if(!/^[A-Za-z0-9-]{4,30}$/.test(form.identityDocumentNumber.trim()))errors.identityDocumentNumber='Enter your application document number.'
  if(!/^\d{4}$/.test(form.initialPin))errors.initialPin='Enter a four-digit initial PIN.'
  if(!/^\d{4}$/.test(form.newPin))errors.newPin='Choose a four-digit PIN.'
  else if(form.newPin===form.initialPin)errors.newPin='Choose a different PIN.'
  if(form.confirmPin!==form.newPin||!/^\d{4}$/.test(form.confirmPin))errors.confirmPin='The two new PINs must match.'
  return errors
}
