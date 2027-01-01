import { Link } from 'react-router-dom'
import { overviewUrl } from '../utils/overviewUrl.js'

// Tags als Links: Ein Klick zeigt alle Dokumente mit diesem Tag.
// `filters` sind weitere Filter, die dabei erhalten bleiben (Ordner, Suche).
export default function TagList({ tags, filters = {} }) {
  if (!tags?.length) return null
  return (
    <ul className="tags" aria-label="Tags">
      {tags.map((tag) => (
        <li key={tag}>
          <Link to={overviewUrl({ ...filters, tag })} className="badge badge-tag">
            #{tag}
          </Link>
        </li>
      ))}
    </ul>
  )
}
