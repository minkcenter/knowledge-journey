import { useState } from 'react';
import {
  deleteResourceFile,
  fileDownloadUrl,
  uploadResourceFile,
} from '../api/catalogApi.js';

const ATTACHMENT_KINDS = ['PDF', 'EPUB', 'COVER', 'ATTACHMENT'];

function formatBytes(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export default function ResourceDetail({
  resource,
  onBack,
  onDeleted,
  onRefresh,
}) {
  const [uploadKind, setUploadKind] = useState('PDF');
  const [selectedFile, setSelectedFile] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function handleUpload(event) {
    event.preventDefault();
    if (!selectedFile) {
      setError('Select a file before uploading.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      await uploadResourceFile(resource.id, uploadKind, selectedFile);
      setSelectedFile(null);
      event.target.reset();
      await onRefresh(resource.id);
    } catch (err) {
      setError(err.message || 'Upload failed');
    } finally {
      setBusy(false);
    }
  }

  async function handleDeleteFile(fileId) {
    setBusy(true);
    setError('');
    try {
      await deleteResourceFile(resource.id, fileId);
      await onRefresh(resource.id);
    } catch (err) {
      setError(err.message || 'Failed to delete attachment');
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="card">
      <div className="detail-header">
        <button type="button" className="secondary-btn" onClick={onBack}>
          ← Back to Catalog
        </button>
        <button
          type="button"
          className="danger-btn"
          onClick={() => onDeleted(resource.id)}
        >
          Delete Resource
        </button>
      </div>

      <div className="badge-row">
        <span className="badge badge-domain">{resource.domainName}</span>
        <span className="badge">{resource.resourceKind}</span>
        <span className="badge">{resource.difficulty}</span>
        <span className="badge">{resource.publishStatus}</span>
      </div>

      <h2 className="detail-title">{resource.title}</h2>
      <p className="subtitle">
        {resource.author ? `By ${resource.author}` : 'Author unspecified'}
        {resource.estimatedMinutes ? ` · ${resource.estimatedMinutes} min` : ''}
        {resource.languageCode ? ` · ${resource.languageCode.toUpperCase()}` : ''}
      </p>

      {resource.summary && <p className="detail-summary">{resource.summary}</p>}

      {resource.externalUrl && (
        <p className="meta-line">
          <strong>External URL:</strong>{' '}
          <a href={resource.externalUrl} target="_blank" rel="noreferrer">
            {resource.externalUrl}
          </a>
        </p>
      )}

      {(resource.topics?.length > 0 || resource.genres?.length > 0) && (
        <div className="meta-grid">
          {resource.topics?.length > 0 && (
            <div>
              <h3>Topics</h3>
              <div className="badge-row">
                {resource.topics.map((t) => (
                  <span key={t.id} className="badge badge-muted">
                    {t.name}
                  </span>
                ))}
              </div>
            </div>
          )}
          {resource.genres?.length > 0 && (
            <div>
              <h3>Genres</h3>
              <div className="badge-row">
                {resource.genres.map((g) => (
                  <span key={g.id} className="badge badge-muted">
                    {g.name}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {resource.book && (
        <div className="subpanel">
          <h3>Book Metadata</h3>
          <dl className="kv-grid">
            <div>
              <dt>ISBN</dt>
              <dd>{resource.book.isbn || '—'}</dd>
            </div>
            <div>
              <dt>Publisher</dt>
              <dd>{resource.book.publisher || '—'}</dd>
            </div>
            <div>
              <dt>Year</dt>
              <dd>{resource.book.publishYear || '—'}</dd>
            </div>
            <div>
              <dt>Pages</dt>
              <dd>{resource.book.pageCount || '—'}</dd>
            </div>
            <div>
              <dt>Edition</dt>
              <dd>{resource.book.edition || '—'}</dd>
            </div>
          </dl>
        </div>
      )}

      {resource.book && (
        <div className="subpanel">
          <h3>Chapters ({resource.chapters?.length || 0})</h3>
          {resource.chapters?.length ? (
            <ul className="item-list">
              {resource.chapters.map((chapter) => (
                <li key={chapter.id}>
                  <div>
                    <strong>
                      Chapter {chapter.chapterNumber}: {chapter.title}
                    </strong>
                    {chapter.overview && (
                      <p className="muted-text">{chapter.overview}</p>
                    )}
                  </div>
                  {(chapter.startPage || chapter.endPage) && (
                    <span className="muted-text">
                      p. {chapter.startPage || '?'}–{chapter.endPage || '?'}
                    </span>
                  )}
                </li>
              ))}
            </ul>
          ) : (
            <p className="muted-text">No chapters recorded yet.</p>
          )}
        </div>
      )}

      <div className="subpanel">
        <h3>Attachments ({resource.files?.length || 0})</h3>
        {resource.files?.length ? (
          <ul className="item-list">
            {resource.files.map((file) => (
              <li key={file.id}>
                <div>
                  <strong>{file.originalName}</strong>{' '}
                  <span className="badge badge-muted">{file.attachmentKind}</span>
                  <div className="muted-text">
                    {file.mimeType} · {formatBytes(file.sizeBytes)}
                  </div>
                </div>
                <div className="action-group">
                  <a
                    className="secondary-btn"
                    href={fileDownloadUrl(resource.id, file.id)}
                  >
                    Download
                  </a>
                  <button
                    type="button"
                    className="danger-btn"
                    disabled={busy}
                    onClick={() => handleDeleteFile(file.id)}
                  >
                    Remove
                  </button>
                </div>
              </li>
            ))}
          </ul>
        ) : (
          <p className="muted-text">No files attached yet.</p>
        )}

        <form className="upload-row" onSubmit={handleUpload}>
          <select
            value={uploadKind}
            onChange={(e) => setUploadKind(e.target.value)}
            aria-label="Attachment kind"
          >
            {ATTACHMENT_KINDS.map((kind) => (
              <option key={kind} value={kind}>
                {kind}
              </option>
            ))}
          </select>
          <input
            type="file"
            onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
            aria-label="Choose attachment file"
          />
          <button type="submit" className="primary-btn" disabled={busy}>
            {busy ? 'Uploading...' : 'Upload'}
          </button>
        </form>
        {error && <div className="status-box status-err">{error}</div>}
      </div>
    </section>
  );
}
