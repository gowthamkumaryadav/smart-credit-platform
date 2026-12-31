import { Link } from 'react-router-dom'
export default function Placeholder({title}) {
  return <div className="page-stack"><div className="page-heading"><h1>{title}</h1></div><section className="panel"><p>This feature is being developed.</p><Link className="button button-secondary" to="/">Back to overview</Link></section></div>
}
