import { useCallback, useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { createComment, deleteComment, getComments, updateComment } from '../api/commentApi.js';
import { errorMessage } from '../api/errorMessages.js';
import { useAction } from '../hooks/useAction.js';
import { useResource } from '../hooks/useResource.js';
import { useTextField } from '../hooks/useTextField.js';
import { colors, shared } from '../theme.js';
import { confirmAndRun } from '../utils/dialogs.js';
import { formatDate } from '../utils/documentInfo.js';
import AppButton from './AppButton.js';
import Banner from './Banner.js';
import { FormActions } from './FormModal.js';
import TextField from './TextField.js';

function CommentItem({ comment, isLast, onUpdate, onDelete }) {
  const [editing, setEditing] = useState(false);
  const content = useTextField('Kommentar', comment.content);
  const action = useAction();

  async function handleSave() {
    if (content.error) {
      content.touch();
      return;
    }
    const ok = await action.run(() => onUpdate(comment.id, content.value.trim()));
    if (ok) setEditing(false);
  }

  function handleCancel() {
    content.reset();
    action.clearError();
    setEditing(false);
  }

  return (
    <View style={[styles.comment, !isLast && styles.divider]}>
      <View style={styles.head}>
        <Text style={styles.author}>{comment.author}</Text>
        <Text style={shared.hint}>({formatDate(comment.createdAt)})</Text>
      </View>
      {editing ? (
        <>
          <Banner message={action.error} />
          <TextField label="Kommentar bearbeiten" field={content} multiline />
          <View style={styles.actions}>
            <AppButton small title="Abbrechen" onPress={handleCancel} disabled={action.busy} />
            <AppButton small variant="primary" title="Speichern" onPress={handleSave} disabled={action.busy} />
          </View>
        </>
      ) : (
        <>
          <Text style={styles.body}>{comment.content}</Text>
          <View style={styles.actions}>
            <AppButton small title="Bearbeiten" onPress={() => setEditing(true)} />
            <AppButton small variant="danger" title="Löschen" onPress={() => onDelete(comment)} />
          </View>
        </>
      )}
    </View>
  );
}

function CommentForm({ onSubmit }) {
  const author = useTextField('Autor');
  const content = useTextField('Kommentar');
  const action = useAction();

  async function handleSubmit() {
    if (author.error || content.error) {
      author.touch();
      content.touch();
      return;
    }
    const ok = await action.run(() => onSubmit({ author: author.value.trim(), content: content.value.trim() }));
    // Bei einem Fehler bleibt die Eingabe erhalten.
    if (ok) {
      author.reset();
      content.reset();
    }
  }

  return (
    <View>
      <Banner message={action.error} />
      <TextField label="Autor" field={author} />
      <TextField label="Kommentar" field={content} multiline />
      <FormActions>
        <AppButton title="Kommentar senden" variant="primary" onPress={handleSubmit} disabled={action.busy} />
      </FormActions>
    </View>
  );
}

// Kommentare eines Dokuments anzeigen, anlegen, bearbeiten und löschen (Use Case 4).
// Ändert sich `refreshKey` (z. B. durch Pull-to-Refresh), werden die Kommentare neu geladen.
export default function CommentSection({ documentId, refreshKey = 0 }) {
  const loadComments = useCallback(() => getComments(documentId), [documentId]);
  const { data: comments, error, loading, reload } = useResource(loadComments);

  // refreshKey 0 ist der Anfangszustand, dann lädt useResource ohnehin.
  useEffect(() => {
    if (refreshKey) reload({ mode: 'silent' });
  }, [refreshKey, reload]);

  const handleCreate = async (input) => {
    await createComment(documentId, input);
    reload({ mode: 'silent' });
  };

  const handleUpdate = async (id, content) => {
    await updateComment(documentId, id, content);
    reload({ mode: 'silent' });
  };

  const handleDelete = (comment) =>
    confirmAndRun({
      title: 'Kommentar löschen',
      message: 'Diesen Kommentar wirklich löschen?',
      action: () => deleteComment(documentId, comment.id),
      onDone: () => reload({ mode: 'silent' }),
    });

  return (
    <View>
      <Text style={shared.sectionTitle}>Kommentare</Text>
      <Banner message={error ? errorMessage(error) : null} />
      <View style={[shared.card, shared.cardPadded]}>
        {loading && !comments && <Text style={shared.muted}>Kommentare werden geladen…</Text>}
        {comments?.length === 0 && <Text style={shared.muted}>Keine Kommentare</Text>}
        {comments?.map((comment, index) => (
          <CommentItem
            key={comment.id}
            comment={comment}
            isLast={index === comments.length - 1}
            onUpdate={handleUpdate}
            onDelete={handleDelete}
          />
        ))}
      </View>

      <Text style={shared.subsectionTitle}>Neuer Kommentar</Text>
      <View style={[shared.card, shared.cardPadded]}>
        <CommentForm onSubmit={handleCreate} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  comment: { paddingVertical: 12 },
  divider: { borderBottomWidth: 1, borderColor: colors.border },
  head: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 8, marginBottom: 4 },
  author: { fontSize: 15, fontWeight: '700', color: colors.text },
  body: { fontSize: 15, lineHeight: 22, color: colors.text, marginBottom: 10 },
  actions: { flexDirection: 'row', gap: 8, justifyContent: 'flex-end' },
});
