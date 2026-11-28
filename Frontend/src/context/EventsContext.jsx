import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { eventApi, getApiError } from '../api';

const EventsContext = createContext(null);

export function EventsProvider({ children }) {
  const [events, setEvents] = useState([]);
  const [status, setStatus] = useState('loading');
  const [error, setError] = useState('');
  const requestVersion = useRef(0);
  const refresh = useCallback(async (signal) => {
    const version = ++requestVersion.current;
    setStatus('loading');
    setError('');
    try {
      const response = await eventApi.getAllEvents({ signal });
      if (signal?.aborted || version !== requestVersion.current) return;
      setEvents(response.data);
      setStatus('ready');
    } catch (requestError) {
      if (signal?.aborted || version !== requestVersion.current) return;
      setError(getApiError(requestError));
      setStatus('error');
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    // oxlint-disable-next-line react/set-state-in-effect -- Fetch state tracks the external event catalog.
    refresh(controller.signal);
    return () => controller.abort();
  }, [refresh]);

  return <EventsContext.Provider value={{ events, status, error, refresh }}>{children}</EventsContext.Provider>;
}

// oxlint-disable-next-line react/only-export-components -- Context hook shares its provider module.
export const useEvents = () => useContext(EventsContext);
