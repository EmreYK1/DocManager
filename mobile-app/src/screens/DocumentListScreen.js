import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { deleteDocument, getDocuments } from '../api/documentApi.js';
import { errorMessage } from '../api/errorMessages.js';
import { deleteFolder, getFolders } from '../api/folderApi.js';
import AppButton from '../components/AppButton.js';
import Banner from '../components/Banner.js';
import DocumentListEmpty from '../components/DocumentListEmpty.js';
import DocumentRow from '../components/DocumentRow.js';
import FolderActions from '../components/FolderActions.js';
import FolderFormModal from '../components/FolderFormModal.js';
import FolderNav from '../components/FolderNav.js';
import SearchBar from '../components/SearchBar.js';
import UploadModal from '../components/UploadModal.js';
import { useAutoRefresh } from '../hooks/useAutoRefresh.js';
import { useDocumentSearch } from '../hooks/useDocumentSearch.js';
import { useResource } from '../hooks/useResource.js';
import { colors, shared } from '../theme.js';
import { confirmAndRun } from '../utils/dialogs.js';
import { IN_PROGRESS_STATUSES } from '../utils/documentInfo.js';
import { NO_FOLDER, filterDocuments, folderPath, folderPathLabel } from '../utils/folderTree.js';
import { filterByTag } from '../utils/tags.js';

function pageTitle(selectedFolder, folderFilter) {
  if (selectedFolder) return selectedFolder.name;
  return folderFilter === NO_FOLDER ? 'Ohne Ordner' : 'Alle Dokumente';
}

function pendingMessage(count, gaveUp) {
  if (count === 0) return null;
  const what = count === 1 ? 'Bei 1 Dokument' : `Bei ${count} Dokumenten`;
  const next = gaveUp
    ? 'Das dauert ungewöhnlich lange. Ziehe die Liste nach unten, um den Stand zu prüfen.'
    : 'Die Liste aktualisiert sich automatisch.';
  return `${what} wird gerade der Text erkannt. ${next}`;
}

function countLabel(search, count) {
  if (search.active) return search.ready ? `${count} Treffer für „${search.query}“` : '';
  return `${count} ${count === 1 ? 'Dokument' : 'Dokumente'}`;
}

// Übersicht wie das Dashboard im Web-UI: Ordner, Suche, Upload, Liste, Löschen.
export default function DocumentListScreen({ visible, onOpen }) {
  const documents = useResource(getDocuments);
  const folders = useResource(getFolders);
  const search = useDocumentSearch();
  const [folderFilter, setFolderFilter] = useState(null);
  const [tagFilter, setTagFilter] = useState(null);
  const [dialog, setDialog] = useState(null);
  const [uploadNotice, setUploadNotice] = useState(null);

  const allFolders = useMemo(() => folders.data ?? [], [folders.data]);
  const selectedFolder = allFolders.find((folder) => folder.id === folderFilter) ?? null;

  const { reload: reloadDocuments } = documents;
  const { reload: reloadFolders } = folders;
  const { active: searchActive, reload: reloadSearch } = search;
  const reloadAll = useCallback(
    (mode = 'silent') => {
      reloadDocuments({ mode });
      reloadFolders({ mode: 'silent' });
      if (searchActive) reloadSearch({ mode: 'silent' });
    },
    [reloadDocuments, reloadFolders, reloadSearch, searchActive],
  );

  // Beim Zurückkommen von der Detailansicht neu laden (dort kann sich etwas geändert haben).
  const wasVisible = useRef(visible);
  useEffect(() => {
    if (visible && !wasVisible.current) reloadAll();
    wasVisible.current = visible;
  }, [visible, reloadAll]);

  // Solange Dokumente noch verarbeitet werden, regelmäßig nachladen.
  const waiting = [...(documents.data ?? []), ...search.hits].filter((doc) => IN_PROGRESS_STATUSES.has(doc.status));
  const silentReload = useCallback(() => reloadAll('silent'), [reloadAll]);
  const { gaveUp } = useAutoRefresh({
    active: visible && waiting.length > 0,
    reload: silentReload,
    resetKey: [...new Set(waiting.map((doc) => doc.id))].sort().join(','),
  });
  const pendingOcrCount = (documents.data ?? []).filter((doc) => doc.status === 'OCR_PENDING').length;

  // Ordner- und Tag-Filter gelten auch für Suchtreffer.
  const sourceDocuments = search.active ? search.hits : documents.data;
  const visibleDocuments = useMemo(
    () => filterByTag(filterDocuments(sourceDocuments ?? [], allFolders, folderFilter), tagFilter),
    [sourceDocuments, allFolders, folderFilter, tagFilter],
  );

  // Löschen ist nur sicher, wenn beide Listen geladen sind und der Ordner leer ist.
  const canDeleteFolder =
    Boolean(selectedFolder && documents.data) &&
    !allFolders.some((folder) => folder.parentId === selectedFolder.id) &&
    !documents.data.some((doc) => doc.folderId === selectedFolder.id);

  const askDeleteDocument = (document) =>
    confirmAndRun({
      title: 'Dokument löschen',
      message: `Dokument „${document.filename}“ und alle Kommentare wirklich löschen?`,
      action: () => deleteDocument(document.id),
      onDone: reloadAll,
    });

  const askDeleteFolder = () =>
    confirmAndRun({
      title: 'Ordner löschen',
      message: `Ordner „${selectedFolder.name}“ wirklich löschen?`,
      action: () => deleteFolder(selectedFolder.id),
      onDone: () => {
        setFolderFilter(null);
        reloadAll();
      },
    });

  const closeDialog = () => setDialog(null);
  const afterFolderSaved = () => {
    closeDialog();
    reloadFolders({ mode: 'silent' });
  };

  // Brotkrümel nur für Unterordner, wie im Web-UI.
  const parents = selectedFolder ? folderPath(allFolders, selectedFolder.id).slice(0, -1) : [];

  return (
    <View style={shared.flex}>
      <ScrollView
        keyboardShouldPersistTaps="handled"
        contentContainerStyle={styles.scroll}
        refreshControl={
          <RefreshControl refreshing={documents.refreshing} onRefresh={() => reloadAll('refresh')} tintColor={colors.primary} />
        }
      >
        <FolderNav folders={allFolders} value={folderFilter} onChange={setFolderFilter} />

        <View style={styles.content}>
          <Banner message={documents.error && errorMessage(documents.error)} />
          <Banner message={folders.error && errorMessage(folders.error)} />
          <Banner message={search.error && errorMessage(search.error)} />
          <Banner
            tone="ok"
            message={
              uploadNotice &&
              `„${uploadNotice}“ wurde hochgeladen. Der Text wird jetzt erkannt, danach ist das Dokument über die Suche auffindbar.`
            }
            onClose={() => setUploadNotice(null)}
          />
          <Banner tone="info" message={pendingMessage(pendingOcrCount, gaveUp)} />

          <View style={styles.pageHeader}>
            {parents.length > 0 && (
              <Text style={styles.breadcrumb}>
                Alle Dokumente / {parents.map((folder) => folder.name).join(' / ')}
              </Text>
            )}
            <Text style={shared.h1}>{pageTitle(selectedFolder, folderFilter)}</Text>
            <View style={[shared.toolbar, styles.headerToolbar]}>
              <AppButton title="PDF hochladen" variant="primary" onPress={() => setDialog('upload')} />
              <AppButton title="+ Neuer Ordner" onPress={() => setDialog('createFolder')} />
            </View>
          </View>

          {selectedFolder && (
            <FolderActions canDelete={canDeleteFolder} onEdit={() => setDialog('editFolder')} onDelete={askDeleteFolder} />
          )}

          {tagFilter && (
            <View style={styles.tagFilter}>
              <Text style={shared.text}>Gefiltert nach Tag #{tagFilter}</Text>
              <AppButton small title="Filter entfernen" onPress={() => setTagFilter(null)} />
            </View>
          )}

          <View style={shared.panel}>
            <SearchBar search={search} countLabel={countLabel(search, visibleDocuments.length)} />
            {visibleDocuments.length === 0 ? (
              <DocumentListEmpty
                search={search}
                loading={documents.loading && !documents.data}
                hasAnyDocument={documents.data ? documents.data.length > 0 : null}
                tag={tagFilter}
              />
            ) : (
              visibleDocuments.map((doc, index) => (
                <DocumentRow
                  key={doc.id}
                  document={doc}
                  folderName={doc.folderId ? folderPathLabel(allFolders, doc.folderId) : ''}
                  isLast={index === visibleDocuments.length - 1}
                  onOpen={onOpen}
                  onDelete={askDeleteDocument}
                  onTagPress={setTagFilter}
                />
              ))
            )}
          </View>
        </View>
      </ScrollView>

      {dialog === 'upload' && (
        <UploadModal
          folders={allFolders}
          initialFolderId={selectedFolder?.id ?? ''}
          onClose={closeDialog}
          onUploaded={(name) => {
            closeDialog();
            setUploadNotice(name);
            reloadAll();
          }}
          onFolderCreated={() => reloadFolders({ mode: 'silent' })}
        />
      )}
      {dialog === 'createFolder' && (
        <FolderFormModal
          folders={allFolders}
          initialParentId={selectedFolder?.id ?? ''}
          onClose={closeDialog}
          onSaved={afterFolderSaved}
        />
      )}
      {dialog === 'editFolder' && selectedFolder && (
        <FolderFormModal folder={selectedFolder} folders={allFolders} onClose={closeDialog} onSaved={afterFolderSaved} />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  scroll: { paddingBottom: 40 },
  content: { paddingHorizontal: 16, paddingTop: 20 },
  pageHeader: { marginBottom: 18 },
  breadcrumb: { fontSize: 13, color: colors.muted, marginBottom: 4 },
  headerToolbar: { marginTop: 14 },
  tagFilter: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 10, marginBottom: 14 },
});
