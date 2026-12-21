// Ordner-Hilfen wie im Web-UI (webui/src/utils/folderTree.js), dazu eine flache Liste für Auswahlfelder.

export const NO_FOLDER = 'none'

export function buildFolderTree(folders) {
  const nodes = new Map(folders.map((folder) => [folder.id, { ...folder, children: [] }]))
  const roots = []
  for (const node of nodes.values()) {
    const parent = node.parentId ? nodes.get(node.parentId) : null
    if (parent) {
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  }
  const byName = (a, b) => a.name.localeCompare(b.name, 'de')
  const sortRecursive = (list) => {
    list.sort(byName)
    list.forEach((node) => sortRecursive(node.children))
  }
  sortRecursive(roots)
  return roots
}

// Baum als flache Liste in Anzeigereihenfolge: [{ folder, depth }]
export function flattenFolderTree(folders, excludeIds = new Set()) {
  const result = []
  const walk = (nodes, depth) => {
    for (const node of nodes) {
      if (excludeIds.has(node.id)) continue
      result.push({ folder: node, depth })
      walk(node.children, depth + 1)
    }
  }
  walk(buildFolderTree(folders), 0)
  return result
}

// IDs des Ordners selbst und aller Unterordner
export function folderAndDescendantIds(folders, folderId) {
  const ids = new Set([folderId])
  let grew = true
  while (grew) {
    grew = false
    for (const folder of folders) {
      if (folder.parentId && ids.has(folder.parentId) && !ids.has(folder.id)) {
        ids.add(folder.id)
        grew = true
      }
    }
  }
  return ids
}

export function folderPath(folders, folderId) {
  const byId = new Map(folders.map((folder) => [folder.id, folder]))
  const path = []
  let current = byId.get(folderId)
  while (current && !path.includes(current)) {
    path.unshift(current)
    current = current.parentId ? byId.get(current.parentId) : null
  }
  return path
}

export function folderPathLabel(folders, folderId) {
  return folderPath(folders, folderId)
    .map((folder) => folder.name)
    .join(' / ')
}

// Filtert nach Ordner (inkl. Unterordner, 'none' = ohne Ordner, null = alle).
export function filterDocuments(documents, folders, folderFilter) {
  if (folderFilter === NO_FOLDER) {
    return documents.filter((doc) => !doc.folderId)
  }
  if (folders.some((folder) => folder.id === folderFilter)) {
    const ids = folderAndDescendantIds(folders, folderFilter)
    return documents.filter((doc) => ids.has(doc.folderId))
  }
  return documents
}
