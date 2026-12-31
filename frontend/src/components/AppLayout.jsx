import {
  Activity,
  CreditCard,
  FileText,
  Landmark,
  LayoutDashboard,
  Lock,
  Menu,
  Moon,
  Search,
  ShieldCheck,
  Sun,
  X
} from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { apiMode } from '../services/api'

const links = [
  ['/', 'Overview', LayoutDashboard],
  ['/apply', 'Apply for a card', FileText],
  ['/status', 'Track application', Search],
  ['/dashboard', 'My card', CreditCard],
  ['/pin', 'PIN management', ShieldCheck]
]

const routeTitles = {
  '/': 'Overview',
  '/apply': 'Card application',
  '/status': 'Application status',
  '/dashboard': 'My card',
  '/pin': 'PIN management'
}

function getInitialTheme() {
  try {
    const saved = localStorage.getItem('smartcredit.theme')
    if (saved === 'dark' || saved === 'light') return saved
    if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) return 'dark'
  } catch {
    // Ignore storage access errors
  }
  return 'light'
}

export default function AppLayout() {
  const [open, setOpen] = useState(false)
  const [theme, setTheme] = useState(getInitialTheme)
  const location = useLocation()
  const currentTitle = routeTitles[location.pathname] || 'Card services'

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme)
    try {
      localStorage.setItem('smartcredit.theme', theme)
    } catch {
      // Ignore storage access errors
    }
    const meta = document.querySelector('meta[name="theme-color"]')
    if (meta) meta.setAttribute('content', theme === 'dark' ? '#0c0c0c' : '#f8f9f7')
  }, [theme])

  const toggleTheme = () => setTheme(prev => (prev === 'dark' ? 'light' : 'dark'))

  return (
    <div className="app-shell">
      <aside className={'sidebar ' + (open ? 'sidebar-open' : '')}>
        <Link to="/" className="brand" onClick={() => setOpen(false)}>
          <span className="brand-mark">
            <Landmark size={21} strokeWidth={2.2} />
          </span>
          <span className="brand-text">
            <span className="brand-name">
              Smart<span className="brand-accent">Credit</span>
            </span>
            <small>Enterprise card services</small>
          </span>
        </Link>

        <button
          className="mobile-menu icon-button"
          type="button"
          aria-label={open ? 'Close navigation' : 'Open navigation'}
          aria-expanded={open}
          onClick={() => setOpen(!open)}
        >
          {open ? <X size={20} /> : <Menu size={20} />}
        </button>

        <div className="nav-section-label">Workspace</div>
        <nav aria-label="Main navigation" className="sidebar-nav">
          {links.map(([to, label, Icon]) => (
            <NavLink
              end={to === '/'}
              key={to}
              to={to}
              className={({ isActive }) => 'nav-link ' + (isActive ? 'nav-active' : '')}
              onClick={() => setOpen(false)}
            >
              <span className="nav-link-icon">
                <Icon size={17} strokeWidth={2} />
              </span>
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-card-promo">
          <div className="sidebar-promo-head">
            <span className="sidebar-promo-icon">
              <Lock size={13} strokeWidth={2.4} />
            </span>
            <span>Protected sandbox</span>
          </div>
          <p>
            Event-driven credit workflow preview. Always use fictional applicant details only.
          </p>
        </div>

        <div className="sidebar-foot">
          <span className="sidebar-foot-meta">
            <Activity size={14} />
            {apiMode === 'demo' ? 'Local demo store' : 'Gateway connected'}
          </span>
          <span>v2.0</span>
        </div>
      </aside>

      <div className="main-shell">
        <header className="topbar">
          <div className="topbar-left">
            <span className="topbar-crumb">SmartCredit</span>
            <span className="topbar-sep">/</span>
            <span className="topbar-title">{currentTitle}</span>
          </div>

          <div className="topbar-right">
            <span className="demo-tag">
              <span className="status-dot" />
              {apiMode === 'demo' ? 'Demo mode' : 'Gateway mode'}
            </span>

            <button
              type="button"
              className="theme-toggle"
              onClick={toggleTheme}
              aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
              title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
            >
              <span className="theme-toggle-icons" aria-hidden="true">
                <Sun size={13} />
                <Moon size={13} />
              </span>
              <span className="theme-toggle-thumb" aria-hidden="true">
                {theme === 'dark' ? <Moon size={13} strokeWidth={2.4} /> : <Sun size={13} strokeWidth={2.4} />}
              </span>
            </button>
          </div>
        </header>

        <main className="content">
          <Outlet />
        </main>

        <footer className="footer">
          <span>SmartCredit · Enterprise credit card platform demonstration</span>
          <div className="footer-badges">
            <span className="footer-badge">
              <ShieldCheck size={13} />
              256-bit SHA hashing
            </span>
            <span className="footer-badge">
              <Activity size={13} />
              Event-driven workflow
            </span>
          </div>
        </footer>
      </div>
    </div>
  )
}
