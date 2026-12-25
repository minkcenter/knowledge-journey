const BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '');

async function request(path, options = {}) {
  const response = await fetch(`${BASE_URL}${path}`, {
    headers: {
      Accept: 'application/json',
      ...(options.body && !(options.body instanceof FormData)
        ? { 'Content-Type': 'application/json' }
        : {}),
      ...options.headers,
    },
    ...options,
  });

  if (response.status === 204) {
    return null;
  }

  let payload = null;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    payload = await response.json();
  }

  if (!response.ok) {
    const detail = payload?.errors?.length
      ? ` (${payload.errors.map((e) => `${e.field}: ${e.detail}`).join('; ')})`
      : '';
    throw new Error((payload?.message || `Request failed with HTTP ${response.status}`) + detail);
  }

  return payload;
}

export function fetchDomains({ activeOnly = true, size = 100 } = {}) {
  const params = new URLSearchParams({ activeOnly: String(activeOnly), size: String(size) });
  return request(`/domains?${params.toString()}`);
}

export function fetchTopics(domainId) {
  const query = domainId ? `?domainId=${encodeURIComponent(domainId)}` : '';
  return request(`/topics${query}`);
}

export function fetchGenres() {
  return request('/genres');
}

export function searchResources(filters = {}) {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params.set(key, String(value));
    }
  });
  return request(`/resources?${params.toString()}`);
}

export function fetchResourceDetail(id) {
  return request(`/resources/${id}`);
}

export function createResource(data) {
  return request('/resources', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

export function deleteResource(id) {
  return request(`/resources/${id}`, { method: 'DELETE' });
}

export function uploadResourceFile(resourceId, kind, file) {
  const formData = new FormData();
  formData.append('kind', kind);
  formData.append('file', file);
  return request(`/resources/${resourceId}/files`, {
    method: 'POST',
    body: formData,
  });
}

export function deleteResourceFile(resourceId, fileId) {
  return request(`/resources/${resourceId}/files/${fileId}`, {
    method: 'DELETE',
  });
}

export function fileDownloadUrl(resourceId, fileId) {
  return `${BASE_URL}/resources/${resourceId}/files/${fileId}/download`;
}
