import { CreditCard, FileText, LayoutDashboard, Landmark, Menu, Search, ShieldCheck, X } from 'lucide-react'
import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import { apiMode } from '../services/api'
const links = [
  ['/', 'Overview', LayoutDashboard], ['/apply','Apply for a card',FileText],
  ['/status','Track application',Search], ['/dashboard','My card',CreditCard],
  ['/pin','PIN management',ShieldCheck]
]
export default function AppLayout() {
  const [open,setOpen] = useState(false)
  return <div className="app-shell">
    <aside className={'sidebar '+(open?'sidebar-open':'')}>
      <Link to="/" className="brand" onClick={()=>setOpen(false)}><span className="brand-mark"><Landmark size={24}/></span><span>Smart<span className="brand-accent">Credit</span><small>Card services</small></span></Link>
      <button className="mobile-menu icon-button" type="button" aria-label={open?'Close navigation':'Open navigation'} aria-expanded={open} onClick={()=>setOpen(!open)}>{open?<X/>:<Menu/>}</button>
      <nav aria-label="Main navigation" className="sidebar-nav">{links.map(([to,label,Icon])=><NavLink end={to==='/'} key={to} to={to} className={({isActive})=>'nav-link '+(isActive?'nav-active':'')} onClick={()=>setOpen(false)}><Icon size={19}/><span>{label}</span></NavLink>)}</nav>
      <div className="sidebar-foot"><ShieldCheck size={20}/><span>Demo environment<br/><small>Use fictional customer details only.</small></span></div>
    </aside>
    <div className="main-shell"><header className="topbar"><span>Credit card services</span><span className="demo-tag"><span className="status-dot"/> {apiMode === 'demo' ? 'Demo mode' : 'Gateway mode'}</span></header><main className="content"><Outlet/></main><footer className="footer">SmartCredit · Hackathon demonstration</footer></div>
  </div>
}
