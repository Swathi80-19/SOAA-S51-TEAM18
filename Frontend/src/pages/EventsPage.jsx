import { useMemo, useState } from 'react';
import { Search, SlidersHorizontal, X } from 'lucide-react';
import EventCard from '../components/EventCard';
import { useEvents } from '../context/EventsContext';

export default function EventsPage() {
  const { events: catalog, status, error, refresh } = useEvents();
  const categories = ['All', ...new Set(catalog.map((event) => event.category))];
  const [category, setCategory] = useState('All');
  const [query, setQuery] = useState('');

  const events = useMemo(() => catalog.filter((event) => {
    const matchesCategory = category === 'All' || event.category === category;
    const haystack = `${event.eventName} ${event.location} ${event.city} ${event.category}`.toLowerCase();
    return matchesCategory && haystack.includes(query.trim().toLowerCase());
  }), [catalog, category, query]);

  return (
    <div className="page-wrap events-page">
      <div className="container-shell">
        <header className="page-heading animate-fade-up">
          <span className="eyebrow">Explore the calendar</span>
          <div><h1>Find your<br /><em>next story.</em></h1><p>Discover upcoming experiences and find your place in the crowd.</p></div>
        </header>

        <div className="catalog-toolbar animate-fade-up animate-delay-1">
          <label className="search-field">
            <Search size={19} />
            <input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search events or venues" aria-label="Search events" />
            {query && <button onClick={() => setQuery('')} aria-label="Clear search"><X size={17} /></button>}
          </label>
          <div className="filter-label"><SlidersHorizontal size={17} /> Filter</div>
          <div className="category-tabs" role="group" aria-label="Event category">
            {categories.map((item) => (
              <button key={item} onClick={() => setCategory(item)} className={category === item ? 'is-active' : ''}>{item}</button>
            ))}
          </div>
        </div>

        <div className="catalog-summary"><span>{events.length} experiences</span><button className="button button--text" onClick={() => refresh()} disabled={status === 'loading'}>Refresh events</button></div>

        {status === 'loading' ? <div className="inline-loader"><span className="spinner" /> Loading events…</div> : status === 'error' ? (
          <div className="empty-state" role="alert"><h2>Events are unavailable</h2><p>{error}</p><button className="button button--outline" onClick={() => refresh()}>Try again</button></div>
        ) : events.length > 0 ? (
          <div className="events-grid events-grid--catalog">
            {events.map((event, index) => <EventCard key={event.eventId} event={event} index={index} />)}
          </div>
        ) : (
          <div className="empty-state">
            <span className="empty-state-icon"><Search size={24} /></span>
            <h2>No events found</h2>
            <p>{catalog.length ? 'Try another search or clear the current category.' : 'New experiences will appear here when they are announced.'}</p>
            <button className="button button--outline" onClick={() => { setQuery(''); setCategory('All'); }}>Clear filters</button>
          </div>
        )}
      </div>
    </div>
  );
}
