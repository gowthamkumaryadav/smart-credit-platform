import { ArrowLeft, Wrench } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function Placeholder({ title }) {
  return (
    <div className="page-stack">
      <div className="page-heading anim-enter">
        <div>
          <span className="eyebrow">Coming soon</span>
          <h1>{title}</h1>
        </div>
      </div>
      <section className="panel empty-state anim-enter anim-delay-1">
        <span className="empty-icon">
          <Wrench size={26} />
        </span>
        <h2>Feature in development</h2>
        <p>This module is planned for a future release of the SmartCredit platform.</p>
        <Link className="button button-secondary" to="/">
          <ArrowLeft size={16} />
          Back to overview
        </Link>
      </section>
    </div>
  )
}
