import { useEffect, useState } from 'react';
import {
  createResource,
  deleteResource,
  fetchDomains,
  fetchGenres,
  fetchResourceDetail,
  fetchTopics,
  searchResources,
} from '../api/catalogApi.js';
import ResourceDetail from './ResourceDetail.jsx';

const RESOURCE_KINDS = ['BOOK', 'PDF', 'EPUB', 'ARTICLE', 'VIDEO', 'COURSE'];
const DIFFICULTIES = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'];

export default function CatalogBrowser() {
  const [domains, setDomains] = useState([]);
  const [topics, setTopics] = useState([]);
  const [genres, setGenres] = useState([]);
  const [filters, setFilters] = useState({
    keyword: '',
    domainId: '',
    topicId: '',
    genreId: '',
    resourceKind: '',
    difficulty: '',
    page: 0,
    size: 12,
  });
  const [pageData, setPageData] = useState(null);
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [draft, setDraft] = useState({
    domainId: '',
    resourceKind: 'ARTICLE',
    title: '',
    author: '',
    difficulty: 'BEGINNER',
    estimatedMinutes: '',
    summary: '',
  });

  useEffect(() => {
    Promise.all([fetchDomains(), fetchGenres()])
      .then(([domainRes, genreRes]) => {
        const domainItems = domainRes?.data?.items || [];
        setDomains(domainItems);
        setGenres(genreRes?.data || []);
        if (domainItems.length > 0) {
          setDraft((prev) => ({
            ...prev,
            domainId: prev.domainId || String(domainItems[0].id),
          }));
        }
      })
      .catch((err) => setError(err.message || 'Unable to load catalog filters'));
  }, []);

  useEffect(() => {
    fetchTopics(filters.domainId || undefined)
      .then((res) => setTopics(res?.data || []))
      .catch(() => setTopics([]));
  }, [filters.domainId]);

  useEffect(() => {
    loadResources();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filters.domainId, filters.topicId, filters.genreId, filters.resourceKind, filters.difficulty, filters.page]);

  async function loadResources(overrideFilters = filters) {
    setLoading(true);
    setError('');
    try {
      const res = await searchResources(overrideFilters);
      setPageData(res?.data || null);
    } catch (err) {
      setError(err.message || 'Unable to load catalog resources');
    } finally {
      setLoading(false);
    }
  }

  async function openDetail(id) {
    setError('');
    try {
      const res = await fetchResourceDetail(id);
      setSelected(res?.data || null);
    } catch (err) {
      setError(err.message || 'Unable to load resource details');
    }
  }

  async function handleCreateSubmit(event) {
    event.preventDefault();
    setError('');
    try {
      const payload = {
        domainId: Number(draft.domainId),
        resourceKind: draft.resourceKind,
        title: draft.title.trim(),
        author: draft.author.trim() || null,
        difficulty: draft.difficulty,
        estimatedMinutes: draft.estimatedMinutes ? Number(draft.estimatedMinutes) : null,
        summary: draft.summary.trim() || null,
      };
      const res = await createResource(payload);
      setDraft((prev) => ({
        ...prev,
        title: '',
        author: '',
        estimatedMinutes: '',
        summary: '',
      }));
      setShowCreate(false);
      setSelected(res?.data || null);
      await loadResources({ ...filters, page: 0 });
    } catch (err) {
      setError(err.message || 'Failed to create resource');
    }
  }

  async function handleDelete(id) {
    setError('');
    try {
      await deleteResource(id);
      setSelected(null);
      await loadResources();
    } catch (err) {
      setError(err.message || 'Failed to delete resource');
    }
  }

  function updateFilter(field, value) {
    setFilters((prev) => ({
      ...prev,
      [field]: value,
      ...(field === 'domainId' ? { topicId: '' } : {}),
      page: 0,
    }));
  }

  function handleSearchSubmit(event) {
    event.preventDefault();
    const next = { ...filters, page: 0 };
    setFilters(next);
    loadResources(next);
  }

  if (selected) {
    return (
      <ResourceDetail
        resource={selected}
        onBack={() => setSelected(null)}
        onDeleted={handleDelete}
        onRefresh={openDetail}
      />
    );
  }

  const items = pageData?.items || [];

  return (
    <>
      <section className="card">
        <div className="section-header">
          <h2>Knowledge Library</h2>
          <button
            type="button"
            className="primary-btn"
            onClick={() => setShowCreate((open) => !open)}
          >
            {showCreate ? 'Close Form' : '+ Add Resource'}
          </button>
        </div>

        {showCreate && (
          <form className="subpanel create-form" onSubmit={handleCreateSubmit}>
            <div className="form-grid">
              <label>
                Domain
                <select
                  required
                  value={draft.domainId}
                  onChange={(e) => setDraft({ ...draft, domainId: e.target.value })}
                >
                  <option value="">Select domain...</option>
                  {domains.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name}
                    </option>
                  ))}
                </select>
              </label>

              <label>
                Kind
                <select
                  value={draft.resourceKind}
                  onChange={(e) => setDraft({ ...draft, resourceKind: e.target.value })}
                >
                  {RESOURCE_KINDS.map((kind) => (
                    <option key={kind} value={kind}>
                      {kind}
                    </option>
                  ))}
                </select>
              </label>

              <label>
                Difficulty
                <select
                  value={draft.difficulty}
                  onChange={(e) => setDraft({ ...draft, difficulty: e.target.value })}
                >
                  {DIFFICULTIES.map((level) => (
                    <option key={level} value={level}>
                      {level}
                    </option>
                  ))}
                </select>
              </label>

              <label className="span-2">
                Title
                <input
                  required
                  type="text"
                  placeholder="Enter resource title"
                  value={draft.title}
                  onChange={(e) => setDraft({ ...draft, title: e.target.value })}
                />
              </label>

              <label>
                Author
                <input
                  type="text"
                  placeholder="Optional"
                  value={draft.author}
                  onChange={(e) => setDraft({ ...draft, author: e.target.value })}
                />
              </label>

              <label>
                Estimated Minutes
                <input
                  type="number"
                  min="1"
                  placeholder="Optional"
                  value={draft.estimatedMinutes}
                  onChange={(e) =>
                    setDraft({ ...draft, estimatedMinutes: e.target.value })
                  }
                />
              </label>

              <label className="span-2">
                Summary
                <textarea
                  rows="2"
                  placeholder="Brief overview"
                  value={draft.summary}
                  onChange={(e) => setDraft({ ...draft, summary: e.target.value })}
                />
              </label>
            </div>
            <div className="form-actions">
              <button type="submit" className="primary-btn">
                Create Resource
              </button>
            </div>
          </form>
        )}

        <form className="filter-bar" onSubmit={handleSearchSubmit}>
          <input
            type="search"
            placeholder="Search title, author, or summary..."
            value={filters.keyword}
            onChange={(e) => setFilters((prev) => ({ ...prev, keyword: e.target.value }))}
          />
          <select
            value={filters.domainId}
            onChange={(e) => updateFilter('domainId', e.target.value)}
            aria-label="Filter by domain"
          >
            <option value="">All domains</option>
            {domains.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}
              </option>
            ))}
          </select>
          <select
            value={filters.topicId}
            onChange={(e) => updateFilter('topicId', e.target.value)}
            aria-label="Filter by topic"
          >
            <option value="">All topics</option>
            {topics.map((t) => (
              <option key={t.id} value={t.id}>
                {t.name}
              </option>
            ))}
          </select>
          <select
            value={filters.genreId}
            onChange={(e) => updateFilter('genreId', e.target.value)}
            aria-label="Filter by genre"
          >
            <option value="">All genres</option>
            {genres.map((g) => (
              <option key={g.id} value={g.id}>
                {g.name}
              </option>
            ))}
          </select>
          <select
            value={filters.resourceKind}
            onChange={(e) => updateFilter('resourceKind', e.target.value)}
            aria-label="Filter by resource kind"
          >
            <option value="">All kinds</option>
            {RESOURCE_KINDS.map((kind) => (
              <option key={kind} value={kind}>
                {kind}
              </option>
            ))}
          </select>
          <select
            value={filters.difficulty}
            onChange={(e) => updateFilter('difficulty', e.target.value)}
            aria-label="Filter by difficulty"
          >
            <option value="">All levels</option>
            {DIFFICULTIES.map((level) => (
              <option key={level} value={level}>
                {level}
              </option>
            ))}
          </select>
          <button type="submit" className="secondary-btn">
            Search
          </button>
        </form>

        {error && <div className="status-box status-err">{error}</div>}
      </section>

      <section className="card">
        {loading ? (
          <p className="muted-text">Loading resources...</p>
        ) : items.length === 0 ? (
          <p className="muted-text">No learning resources match the current filters.</p>
        ) : (
          <div className="resource-grid">
            {items.map((item) => (
              <article
                key={item.id}
                className="resource-card"
                onClick={() => openDetail(item.id)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => e.key === 'Enter' && openDetail(item.id)}
              >
                <div className="badge-row">
                  <span className="badge badge-domain">{item.domainName}</span>
                  <span className="badge">{item.resourceKind}</span>
                </div>
                <h3>{item.title}</h3>
                <p className="muted-text">
                  {item.author || 'Knowledge Journey Editorial'}
                </p>
                <div className="resource-meta">
                  <span>{item.difficulty}</span>
                  {item.pageCount ? (
                    <span>{item.pageCount} pages</span>
                  ) : item.estimatedMinutes ? (
                    <span>{item.estimatedMinutes} min</span>
                  ) : null}
                </div>
              </article>
            ))}
          </div>
        )}

        {pageData && pageData.totalPages > 1 && (
          <div className="pagination-row">
            <button
              type="button"
              className="secondary-btn"
              disabled={!pageData.hasPrevious}
              onClick={() => setFilters((prev) => ({ ...prev, page: prev.page - 1 }))}
            >
              Previous
            </button>
            <span className="muted-text">
              Page {pageData.page + 1} of {pageData.totalPages} ({pageData.totalElements} total)
            </span>
            <button
              type="button"
              className="secondary-btn"
              disabled={!pageData.hasNext}
              onClick={() => setFilters((prev) => ({ ...prev, page: prev.page + 1 }))}
            >
              Next
            </button>
          </div>
        )}
      </section>
    </>
  );
}
