import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <main className="content content-narrow">
      <h1>Seite nicht gefunden</h1>
      <p>Diese Adresse gibt es in DocManager nicht.</p>
      <p>
        <Link to="/">← Zurück zur Übersicht</Link>
      </p>
    </main>
  )
}
