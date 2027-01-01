import { useCallback, useState } from 'react';
import { ActivityIndicator, Alert, Linking, Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { deleteDocument, documentFileUrl, getDocument } from '../api/documentApi.js';
import { errorMessage } from '../api/errorMessages.js';
import { getFolders } from '../api/folderApi.js';
import AppButton from '../components/AppButton.js';
import Banner from '../components/Banner.js';
import CommentSection from '../components/CommentSection.js';
import DocumentEditModal from '../components/DocumentEditModal.js';
import StatusBadge from '../components/StatusBadge.js';
import TagList from '../components/TagList.js';
import { useAutoRefresh } from '../hooks/useAutoRefresh.js';
import { useResource } from '../hooks/useResource.js';
import { colors, shared } from '../theme.js';
import { confirmAndRun } from '../utils/dialogs.js';
import {
  IN_PROGRESS_STATUSES,
  fileTypeLabel,
  formatDate,
  formatSize,
  recognizedTextHint,
  statusInfo,
  summaryHint,
} from '../utils/documentInfo.js';
import { folderPathLabel } from '../utils/folderTree.js';

// Eine Angabe der Metadaten wie <dt>/<dd> im Web-UI (webui/src/styles/metadata.css).
function MetaItem({ label, children }) {
  return (
    <View style={styles.metaItem}>
      <Text style={[shared.overline, styles.metaLabel]}>{label}</Text>
      {typeof children === 'string' ? <Text style={styles.metaValue}>{children}</Text> : children}
    </View>
  );
}

// Text-Abschnitt mit Hinweis, solange es noch keinen Inhalt gibt (erkannter Text, Zusammenfassung).
function TextSection({ title, text, hint }) {
  const hasText = Boolean(text && text.trim());
  return (
    <>
      <Text style={shared.sectionTitle}>{title}</Text>
      <View style={[shared.card, shared.cardPadded]}>
        <Text selectable style={hasText ? styles.bodyText : shared.muted}>
          {hasText ? text : hint}
        </Text>
      </View>
    </>
  );
}

// Detailansicht wie im Web-UI: Metadaten, erkannter Text, Zusammenfassung, Bearbeiten, Löschen, Kommentare.
export default function DocumentDetailScreen({ id, onBack, onDeleted }) {
  const loadDocument = useCallback(() => getDocument(id), [id]);
  const doc = useResource(loadDocument);
  const folders = useResource(getFolders);
  const [editing, setEditing] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);

  const document = doc.data;
  const { reload: reloadDocument } = doc;
  const { reload: reloadFolders } = folders;

  // Während Texterkennung und Zusammenfassung laufen, neu laden, damit beides von selbst erscheint.
  const silentReload = useCallback(() => reloadDocument({ mode: 'silent' }), [reloadDocument]);
  useAutoRefresh({ active: IN_PROGRESS_STATUSES.has(document?.status), reload: silentReload, resetKey: id });

  function refresh() {
    reloadDocument({ mode: 'refresh' });
    reloadFolders({ mode: 'silent' });
    setRefreshKey((key) => key + 1);
  }

  // Öffnet den Browser des Handys. Er speichert das PDF in „Downloads“ bzw. „Dateien“.
  const downloadPdf = () =>
    Linking.openURL(documentFileUrl(id)).catch(() =>
      Alert.alert('Fehler', 'Der Browser konnte nicht geöffnet werden, um das PDF herunterzuladen.'),
    );

  const askDelete = () =>
    confirmAndRun({
      title: 'Dokument löschen',
      message: `Dokument „${document.filename}“ und alle Kommentare wirklich löschen?`,
      action: () => deleteDocument(id),
      onDone: onDeleted,
    });

  const folderName = document?.folderId ? folderPathLabel(folders.data ?? [], document.folderId) || '–' : '–';
  const description = statusInfo(document?.status).description;

  return (
    <View style={shared.flex}>
      <ScrollView
        keyboardShouldPersistTaps="handled"
        contentContainerStyle={styles.content}
        refreshControl={<RefreshControl refreshing={doc.refreshing} onRefresh={refresh} tintColor={colors.primary} />}
      >
        <Pressable accessibilityRole="link" onPress={onBack} hitSlop={8} style={styles.back}>
          <Text style={shared.link}>← Zurück zur Übersicht</Text>
        </Pressable>

        {doc.loading && !document && <ActivityIndicator size="large" color={colors.primary} style={shared.loader} />}
        <Banner message={doc.error && errorMessage(doc.error)} />
        {doc.error && !document && <AppButton title="Erneut versuchen" onPress={() => reloadDocument()} />}

        {document && (
          <>
            <View style={styles.pageHeader}>
              <Text style={shared.h1}>{document.filename}</Text>
              <View style={[shared.toolbar, styles.headerToolbar]}>
                <AppButton title="Bearbeiten" variant="primary" onPress={() => setEditing(true)} />
                <AppButton title="PDF herunterladen" onPress={downloadPdf} />
                <AppButton title="Dokument löschen" variant="danger" onPress={askDelete} />
              </View>
            </View>

            <View style={[shared.card, shared.cardPadded]}>
              <View style={styles.metaGrid}>
                <MetaItem label="Dateiname">{document.filename}</MetaItem>
                <MetaItem label="Status">
                  <StatusBadge status={document.status} />
                </MetaItem>
                <MetaItem label="Ordner">{folderName}</MetaItem>
                <MetaItem label="Tags">{document.tags?.length ? <TagList tags={document.tags} /> : '–'}</MetaItem>
                <MetaItem label="Dateityp">{fileTypeLabel(document.contentType)}</MetaItem>
                <MetaItem label="Größe">{formatSize(document.sizeBytes)}</MetaItem>
                <MetaItem label="Hochgeladen am">{formatDate(document.uploadedAt)}</MetaItem>
              </View>
              {description ? <Text style={styles.statusNote}>{description}</Text> : null}
            </View>

            <TextSection title="Erkannter Text" text={document.ocrText} hint={recognizedTextHint(document.status)} />
            <TextSection title="Zusammenfassung" text={document.summary} hint={summaryHint(document.status)} />

            <CommentSection documentId={id} refreshKey={refreshKey} />
          </>
        )}
      </ScrollView>

      {editing && document && (
        <DocumentEditModal
          document={document}
          folders={folders.data ?? []}
          onClose={() => setEditing(false)}
          onSaved={() => {
            setEditing(false);
            reloadDocument({ mode: 'silent' });
          }}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  content: { paddingHorizontal: 16, paddingTop: 16, paddingBottom: 40 },
  back: { alignSelf: 'flex-start', paddingVertical: 4, marginBottom: 12 },
  pageHeader: { marginBottom: 18 },
  headerToolbar: { marginTop: 14 },
  metaGrid: { flexDirection: 'row', flexWrap: 'wrap', rowGap: 16 },
  metaItem: { width: '50%', paddingRight: 12 },
  metaLabel: { marginBottom: 4 },
  metaValue: { fontSize: 15, fontWeight: '500', color: colors.text },
  statusNote: {
    marginTop: 16,
    paddingTop: 16,
    borderTopWidth: 1,
    borderColor: colors.border,
    fontSize: 14,
    lineHeight: 20,
    color: colors.muted,
  },
  bodyText: { fontSize: 15, lineHeight: 24, color: colors.text },
});
