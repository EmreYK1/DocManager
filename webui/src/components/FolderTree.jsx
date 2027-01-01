import { Link } from 'react-router-dom'
import Icon from './Icon.jsx'
import { buildFolderTree } from '../utils/folderTree.js'
import { overviewUrl } from '../utils/overviewUrl.js'

function FolderNode({ node, selectedId, filters, depth }) {
  return (
    <li>
      <Link
        to={overviewUrl({ folder: node.id, ...filters })}
        className={`nav-item${selectedId === node.id ? ' active' : ''}`}
        style={{ paddingLeft: `${0.75 + depth}rem` }}
      >
        <Icon name="folder" />
        <span className="nav-label">{node.name}</span>
      </Link>
      {node.children.length > 0 && (
        <ul>
          {node.children.map((child) => (
            <FolderNode key={child.id} node={child} selectedId={selectedId} filters={filters} depth={depth + 1} />
          ))}
        </ul>
      )}
    </li>
  )
}

// `filters` (Suche, Tag) bleiben beim Ordnerwechsel erhalten.
export default function FolderTree({ folders, selectedId, filters }) {
  const tree = buildFolderTree(folders)
  return (
    <nav className="sidebar" aria-label="Ordner">
      <ul>
        <li>
          <Link to={overviewUrl(filters)} className={`nav-item${!selectedId ? ' active' : ''}`}>
            <Icon name="document" />
            <span className="nav-label">Alle Dokumente</span>
          </Link>
        </li>
        <li>
          <Link
            to={overviewUrl({ folder: 'none', ...filters })}
            className={`nav-item${selectedId === 'none' ? ' active' : ''}`}
          >
            <Icon name="document" />
            <span className="nav-label">Ohne Ordner</span>
          </Link>
        </li>
      </ul>
      <h3 className="sidebar-title">Ordner</h3>
      {tree.length === 0 ? (
        <p className="sidebar-empty muted small">Noch keine Ordner.</p>
      ) : (
        <ul>
          {tree.map((node) => (
            <FolderNode key={node.id} node={node} selectedId={selectedId} filters={filters} depth={0} />
          ))}
        </ul>
      )}
    </nav>
  )
}
