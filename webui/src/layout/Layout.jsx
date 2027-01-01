import { Link, Outlet } from 'react-router-dom'

export default function Layout() {
  return (
    <div className="app">
      <header className="topbar">
        <Link to="/" className="brand">
          DocManager
        </Link>
      </header>
      <Outlet />
    </div>
  )
}
