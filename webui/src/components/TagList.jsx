import { Link } from 'react-router-dom'

// Zeigt Tags an. Ein Klick öffnet die Übersicht mit allen Dokumenten dieses Tags.
export default function TagList({ tags = [] }) {
  if (tags.length === 0) return null
  return (
    <ul className="tags" aria-label="Tags">
      {tags.map((tag) => (
        <li key={tag}>
          <Link to={`/?tag=${encodeURIComponent(tag)}`} className="badge badge-info">
            {tag}
          </Link>
        </li>
      ))}
    </ul>
  )
}
