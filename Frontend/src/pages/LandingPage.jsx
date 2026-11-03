import { Link } from 'react-router-dom';
import { ArrowRight, Check, Clock3, RefreshCw, ShieldCheck, Sparkles } from 'lucide-react';
import EventCard from '../components/EventCard';
import EventPoster from '../components/EventPoster';
import { formatCurrency, formatEventDate } from '../data/events';
import { useEvents } from '../context/EventsContext';

export default function LandingPage() {
  const { events, status, error, refresh } = useEvents();
  const featuredEvents = events.slice(0, 4);
  const heroEvent = featuredEvents[0];

  return (
    <div>
      <section className="home-hero">
        <div className="container-shell hero-grid">
          <div className="hero-copy animate-fade-up">
            <span className="eyebrow"><Sparkles size={14} /> Discover what’s on</span>
            <h1>Your next<br /><em>big night</em><br />starts here.</h1>
            <p>Discover concerts, games, comedy and culture. Hold real seats in real time—without the booking chaos.</p>
            <div className="hero-actions">
              <Link to="/events" className="button button--dark">Explore events <ArrowRight size={18} /></Link>
              <Link to="/my-bookings" className="button button--text">Find my booking <ArrowRight size={17} /></Link>
            </div>
            <div className="hero-proof">
              <span><ShieldCheck size={18} /> Secure checkout</span>
              <span><RefreshCw size={18} /> Live availability</span>
            </div>
          </div>

          <div className="hero-feature animate-fade-up animate-delay-2">
            {heroEvent ? <>
            <div className="feature-poster-wrap">
              <EventPoster event={heroEvent} />
              <div className="floating-note floating-note--top">On the<br /><strong>calendar</strong></div>
              <div className="floating-note floating-note--bottom"><span className="pulse-dot" /> {heroEvent.availableSeats.toLocaleString('en-IN')} seats available</div>
            </div>
            <Link to={`/events/${heroEvent.eventId}`} className="hero-ticket">
              <div>
                <span>Featured drop</span>
                <strong>{heroEvent.eventName}</strong>
                <small>{formatEventDate(heroEvent.eventDate)} · {heroEvent.location}</small>
              </div>
              <div className="hero-ticket-price"><small>from</small><strong>{formatCurrency(heroEvent.priceFrom)}</strong><ArrowRight size={18} /></div>
            </Link>
            </> : <div className="empty-state"><TicketPlaceholder status={status} error={error} refresh={refresh} /></div>}
          </div>
        </div>
        <div className="marquee" aria-hidden="true">
          <div>LIVE MUSIC <i /> CRICKET <i /> COMEDY <i /> CULTURE <i /> EXPERIENCES <i /> LIVE MUSIC <i /> CRICKET <i /> COMEDY</div>
        </div>
      </section>

      <section className="section-block">
        <div className="container-shell">
          <div className="section-heading">
            <div><span className="eyebrow">Curated for the city</span><h2>Worth leaving<br />the house for.</h2></div>
            <Link to="/events" className="button button--outline">See all events <ArrowRight size={17} /></Link>
          </div>
          <div className="events-grid">
            {featuredEvents.map((event, index) => <EventCard key={event.eventId} event={event} index={index} />)}
          </div>
        </div>
      </section>

      <section className="how-section">
        <div className="container-shell how-grid">
          <div className="how-intro">
            <span className="eyebrow eyebrow--light">A calmer way to book</span>
            <h2>From “maybe” to<br /><em>we’re going.</em></h2>
            <p>StageFront’s booking engine updates inventory atomically, so the seat count you see is the seat count you can hold.</p>
          </div>
          <div className="steps-list">
            {[
              { icon: RefreshCw, n: '01', title: 'Check live inventory', text: 'Availability comes directly from the BookingService.' },
              { icon: Clock3, n: '02', title: 'Hold for five minutes', text: 'Your selected seats leave the available pool immediately.' },
              { icon: Check, n: '03', title: 'Confirm and go', text: 'One action converts your hold into a confirmed booking.' },
            ].map(({ icon: Icon, n, title, text }) => (
              <div className="step-row" key={n}>
                <span className="step-icon"><Icon size={21} /></span>
                <div><small>{n}</small><h3>{title}</h3><p>{text}</p></div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="cta-section">
        <div className="container-shell cta-card">
          <span className="eyebrow">The city is on</span>
          <h2>Make a plan<br />worth keeping.</h2>
          <Link to="/events" className="button button--light">Find your event <ArrowRight size={18} /></Link>
        </div>
      </section>
    </div>
  );
}

function TicketPlaceholder({ status, error, refresh }) {
  if (status === 'loading') return <><span className="spinner" /><p>Loading the latest events…</p></>;
  if (status === 'error') return <><h2>Events are unavailable</h2><p role="alert">{error}</p><button className="button button--outline" onClick={() => refresh()}>Try again</button></>;
  return <><h2>Your next experience is on its way.</h2><p>Check back soon for new events.</p></>;
}
