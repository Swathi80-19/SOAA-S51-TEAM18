import { useEffect, useState } from 'react';
import { eventApi, getApiError } from '../api';

export default function useEvent(eventId) {
  const [resource, setResource] = useState({ id: null, event: null, loading: true, error: '' });
  useEffect(() => {
    if (!eventId) return undefined;
    const controller = new AbortController();
    eventApi.getEvent(eventId, { signal: controller.signal }).then(({ data }) => {
      setResource({ id: eventId, event: data, loading: false, error: '' });
    }).catch((error) => {
      if (!controller.signal.aborted) setResource({ id: eventId, event: null, loading: false, error: getApiError(error) });
    });
    return () => controller.abort();
  }, [eventId]);
  return resource.id === eventId ? resource : { event: null, loading: Boolean(eventId), error: '' };
}
