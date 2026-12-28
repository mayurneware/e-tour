import React, { useEffect, useRef, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { createBooking, findTours, getTour, getSession, listDestinations, signOut } from './api';
import { AccountAccess, AdminCatalog, BookingHistory } from './account';
import { money } from './catalog';
import './styles.css';

const initialFilters = { destination: '', maxPrice: '', available: false, sort: 'priceAsc' };
const favoritesKey = 'etour-saved-tours';
const heroImage = `${import.meta.env.BASE_URL}destinations/hero.jpg`;

function readFavorites() {
  try {
    const saved = JSON.parse(localStorage.getItem(favoritesKey));
    return Array.isArray(saved) ? saved.filter(tour => tour && Number.isInteger(tour.id)) : [];
  } catch {
    return [];
  }
}

function Brand() {
  return <a className="brand" href="#top" aria-label="E-Tour home">
    <span className="brand-mark" aria-hidden="true">✦</span> E<span className="brand-dash">-</span>Tour
  </a>;
}

function TourPhoto({ tour, destination, className = '' }) {
  const photo = destination?.photos?.[0];
  return <div className={`tour-photo ${className}`}>
    {photo
      ? <img src={photo.src} alt={photo.alt} loading="lazy" decoding="async" width="800" height="600" />
      : <span>{tour.destination}</span>}
  </div>;
}

function TourCard({ tour, destination, saved, toggleSaved, open }) {
  return <article className="tour-card">
    <div className="card-media">
      <TourPhoto tour={tour} destination={destination} />
      {destination?.theme && <span className="theme">{destination.theme}</span>}
      <button type="button" className="heart" aria-label={`Save ${tour.name}`} aria-pressed={saved}
        onClick={() => toggleSaved(tour)}>{saved ? '♥' : '♡'}</button>
    </div>
    <div className="card-body">
      <div className="card-meta"><span>{tour.destination}</span><span>{tour.days} days</span></div>
      <h3>{tour.name}</h3>
      <p>{tour.description}</p>
      <div className="card-footer">
        <div><strong>{money(tour.price)}</strong><small> per person</small></div>
        <button type="button" className="button button-outline" onClick={() => open(tour)}>View trip <span aria-hidden="true">↗</span></button>
      </div>
    </div>
  </article>;
}

function App() {
  const [draft, setDraft] = useState(initialFilters);
  const [filters, setFilters] = useState(initialFilters);
  const [page, setPage] = useState(0);
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  const [saved, setSaved] = useState(readFavorites);
  const [modal, setModal] = useState(null);
  const [session, setSession] = useState(null);
  const [allDestinations, setAllDestinations] = useState([]);
  const [destinationError, setDestinationError] = useState('');
  const [catalogRevision, setCatalogRevision] = useState(0);
  const [sessionError, setSessionError] = useState('');
  const resultsHeading = useRef(null);
  const modalReturn = useRef(null);

  useEffect(() => {
    const controller = new AbortController();
    getSession(controller.signal).then(setSession).catch(failure => {
      if (!controller.signal.aborted) setSessionError(failure.message);
    });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setDestinationError('');
    listDestinations(controller.signal).then(items => {
      if (!controller.signal.aborted) setAllDestinations(items);
    }).catch(failure => {
      if (!controller.signal.aborted) setDestinationError(failure.message);
    });
    return () => controller.abort();
  }, [catalogRevision]);

  const destinationsByName = new Map(allDestinations.map(item => [item.name.toLowerCase(), item]));
  const destinationFor = name => destinationsByName.get(name.trim().toLowerCase());

  async function logout() {
    try {
      await signOut();
      setSession(await getSession());
      setSessionError('');
      closeModal();
    } catch (failure) {
      setSessionError(failure.message);
    }
  }

  function authenticated(account) {
    setSession(account);
    setSessionError('');
    if (modal?.type === 'admin') return;
    if (modal?.returnTo) setModal(modal.returnTo);
    else closeModal();
  }

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError('');
    findTours(filters, page, controller.signal).then(data => {
      if (controller.signal.aborted) return;
      const lastPage = Math.max(data.totalPages - 1, 0);
      if (page > lastPage) setPage(lastPage);
      else {
        setResults(data);
        setLoading(false);
      }
    }).catch(failure => {
      if (controller.signal.aborted) return;
      setError(failure.message);
      setLoading(false);
    });
    return () => controller.abort();
  }, [filters, page, revision]);

  useEffect(() => {
    try {
      localStorage.setItem(favoritesKey, JSON.stringify(saved));
    } catch {
      // The current session can still save trips when storage is unavailable.
    }
  }, [saved]);

  function applyFilters(next, scroll = true) {
    setDraft(next);
    setFilters({ ...next, destination: next.destination.trim() });
    setPage(0);
    if (scroll) {
      resultsHeading.current?.focus({ preventScroll: true });
      resultsHeading.current?.scrollIntoView({ block: 'start' });
    }
  }

  function pickDestination(name) {
    applyFilters({ ...initialFilters, destination: name });
  }

  function updateCatalogOptions(options) {
    setDraft(previous => ({ ...previous, ...options }));
    setFilters(previous => ({ ...previous, ...options }));
    setPage(0);
  }

  function paginate(next) {
    setPage(next);
    resultsHeading.current?.focus({ preventScroll: true });
    resultsHeading.current?.scrollIntoView({ block: 'start' });
  }

  function toggleSaved(tour) {
    setSaved(previous => previous.some(item => item.id === tour.id)
      ? previous.filter(item => item.id !== tour.id)
      : [...previous, tour]);
  }

  function openModal(next) {
    if (!modal) modalReturn.current = document.activeElement;
    setModal(next);
  }

  function closeModal() {
    setModal(null);
    requestAnimationFrame(() => {
      const previous = modalReturn.current;
      if (previous?.isConnected) previous.focus({ preventScroll: true });
      else resultsHeading.current?.focus({ preventScroll: true });
    });
  }

  const hasFilters = Boolean(filters.destination || filters.maxPrice || filters.available || filters.sort !== initialFilters.sort);
  const total = results?.totalElements;
  const modalType = modal?.type;

  return <>
    <a className="skip-link" href="#main">Skip to content</a>
    <header id="top" className="site-header">
      <div className="shell header-inner">
        <Brand />
        <nav aria-label="Main navigation">
          <a href="#destinations">Destinations</a>
          <a href="#tours">Tour packages</a>
        </nav>
        <div className="header-actions"><button type="button" className="button saved-button" onClick={() => openModal({ type: 'saved' })}>
          <span aria-hidden="true">♡</span> Saved trips {saved.length > 0 && <span className="saved-count">{saved.length}</span>}
        </button>
        <button type="button" className="button button-outline" onClick={() => openModal({ type: session?.signedIn ? 'history' : 'signin' })}>
          {session?.signedIn ? 'My bookings' : 'Sign in'}
        </button></div>
      </div>
    </header>

    <main id="main">
      <section className="hero" aria-labelledby="hero-title">
        <img className="hero-image" src={heroImage}
          srcSet={`${import.meta.env.BASE_URL}destinations/hero-small.jpg 960w, ${heroImage} 1920w`}
          sizes="100vw" alt="" width="1920" height="800" fetchPriority="high" />
        <div className="shell hero-inner">
          <p className="eyebrow"><span aria-hidden="true">✦</span> Discover India</p>
          <h1 id="hero-title">Find your next<br /><em>great escape.</em></h1>
          <p className="hero-description">Browse getaway packages across India, from Himalayan valleys to the Kerala backwaters.</p>
        </div>
        <span className="hero-location"><i className="pin-icon" aria-hidden="true" /> Alappuzha, Kerala</span>
      </section>

      <div className="shell">
        <form className="search-panel" onSubmit={event => { event.preventDefault(); applyFilters(draft); }}>
          <label className="search-destination">
            <span><i className="pin-icon" aria-hidden="true" /> Destination</span>
            <input name="destination" list="destination-options" placeholder="Where do you want to go?"
              maxLength={100} value={draft.destination}
              onChange={event => setDraft({ ...draft, destination: event.target.value })} />
          </label>
          <datalist id="destination-options">{allDestinations.map(item => <option key={item.name} value={item.name} />)}</datalist>
          <label>
            <span>Budget per person</span>
            <select name="budget" value={draft.maxPrice} onChange={event => setDraft({ ...draft, maxPrice: event.target.value })}>
              <option value="">Any budget</option>
              <option value="10000">Up to ₹10,000</option>
              <option value="15000">Up to ₹15,000</option>
              <option value="20000">Up to ₹20,000</option>
              <option value="30000">Up to ₹30,000</option>
            </select>
          </label>
          <button className="button button-primary search-button" type="submit">
            <i className="search-icon" aria-hidden="true" /> Search tours
          </button>
        </form>

        <section id="destinations" className="section destinations-section" aria-labelledby="destinations-title">
          <div className="section-heading">
            <div>
              <h2 id="destinations-title">Popular destinations</h2>
              <p>Pick a place to see its tour packages.</p>
            </div>
            <button className="text-button" type="button" onClick={() => applyFilters(initialFilters)}>Browse all tours <span aria-hidden="true">→</span></button>
          </div>
          {destinationError && <p role="alert">{destinationError} <button type="button" className="text-button"
            onClick={() => setCatalogRevision(value => value + 1)}>Try again</button></p>}
          <div className="destination-grid">
            {allDestinations.map(destination => <button type="button" key={destination.name} className="destination-tile"
              aria-label={`Browse tours in ${destination.name}`} onClick={() => pickDestination(destination.name)}>
              {destination.photos?.[0] && <img src={destination.photos[0].thumbnail || destination.photos[0].src}
                alt="" width="400" height="300" decoding="async" />}
              <span className="tile-text"><strong>{destination.name}</strong><small>{destination.region}</small></span>
              <span className="tile-arrow" aria-hidden="true">↗</span>
            </button>)}
          </div>
        </section>

        <section id="tours" className="section tours-section" aria-labelledby="tours-title">
          <div className="section-heading">
            <div>
              <h2 id="tours-title" ref={resultsHeading} tabIndex={-1}>{filters.destination ? `Trips to ${filters.destination}` : 'Explore tour packages'}</h2>
              <p aria-live="polite">{loading ? 'Finding trips…' : error ? 'Tours are temporarily unavailable.' : `${total} ${total === 1 ? 'trip' : 'trips'} found`}</p>
            </div>
            <div className="catalog-controls">
              <label className="availability"><input type="checkbox" checked={filters.available}
                onChange={event => updateCatalogOptions({ available: event.target.checked })} /> Available only</label>
              <label className="sort"><span className="sr-only">Sort tours</span>
                <select value={filters.sort} onChange={event => updateCatalogOptions({ sort: event.target.value })}>
                  <option value="priceAsc">Price: low to high</option>
                  <option value="priceDesc">Price: high to low</option>
                  <option value="duration">Shortest trip</option>
                </select>
              </label>
              {hasFilters && <button className="text-button" type="button" onClick={() => applyFilters(initialFilters, false)}>Clear filters</button>}
            </div>
          </div>
          <div aria-busy={loading}>
            {loading ? <div className="cards" aria-hidden="true"><div className="skeleton" /><div className="skeleton" /><div className="skeleton" /></div>
              : error ? <div className="message" role="alert"><p>{error}</p><button className="button button-outline" onClick={() => setRevision(value => value + 1)}>Try again</button></div>
              : results?.content.length ? <div className="cards">
                {results.content.map(tour => <TourCard key={tour.id} tour={tour} destination={destinationFor(tour.destination)} saved={saved.some(item => item.id === tour.id)}
                  toggleSaved={toggleSaved} open={trip => openModal({ type: 'trip', tour: trip })} />)}
              </div> : <div className="message"><h3>No trips match your search</h3><p>Try another destination or a higher budget.</p>
                <button className="button button-outline" onClick={() => applyFilters(initialFilters, false)}>Show all tours</button></div>}
          </div>
          {!loading && !error && results?.totalPages > 1 && <nav className="pagination" aria-label="Tour pages">
            <button className="button button-outline" disabled={page === 0} onClick={() => paginate(page - 1)}>Previous</button>
            <span>Page {page + 1} of {results.totalPages}</span>
            <button className="button button-outline" disabled={page + 1 >= results.totalPages} onClick={() => paginate(page + 1)}>Next</button>
          </nav>}
        </section>
      </div>
    </main>

    <footer className="site-footer">
      <div className="shell footer-inner">
        <Brand />
        <nav aria-label="Footer navigation"><a href="#destinations">Destinations</a><a href="#tours">Tour packages</a></nav>
        <button className="text-button footer-admin" onClick={() => openModal({ type: 'admin' })}>{session?.admin ? 'Manage catalog' : 'Admin sign-in'}</button>
      </div>
    </footer>

    {modalType === 'saved' && <Modal title="Saved trips" close={closeModal}>
      {saved.length ? <ul className="saved-list">
        {saved.map(tour => <li key={tour.id}><TourPhoto tour={tour} destination={destinationFor(tour.destination)} /><div><strong>{tour.name}</strong><p>{tour.destination}</p></div>
          <button className="text-button" type="button" onClick={() => openModal({ type: 'trip', tour })}>View trip</button>
          <button className="close-button" type="button" aria-label={`Remove ${tour.name}`} onClick={() => toggleSaved(tour)}>×</button>
        </li>)}
      </ul> : <p className="muted">Select the heart on any tour to save it here.</p>}
    </Modal>}
    {modalType === 'trip' && <TripDialog key={modal.tour.id} preview={modal.tour} close={closeModal} session={session}
      destination={destinationFor(modal.tour.destination)}
      requireSignIn={() => openModal({ type: 'signin', returnTo: modal })}
      complete={booking => { setModal({ type: 'confirmation', booking }); setRevision(value => value + 1); }}
      refreshTours={() => setRevision(value => value + 1)} />}
    {modalType === 'confirmation' && <Confirmation key="confirmation" booking={modal.booking} close={closeModal} />}
    {(modalType === 'signin' || modalType === 'signup') && <Modal title={modalType === 'signup' ? 'Create an account' : 'Sign in to E-Tour'} close={closeModal}>
      {sessionError && <p className="form-error" role="alert">{sessionError}</p>}
      <AccountAccess key={modalType} session={session} signup={modalType === 'signup'} signedIn={authenticated} logout={logout}
        changeMode={() => openModal({ ...modal, type: modalType === 'signup' ? 'signin' : 'signup' })} />
    </Modal>}
    {modalType === 'history' && <Modal title="My bookings" close={closeModal}>
      {session?.email && <p className="muted">{session.email}</p>}
      {session?.accountId && <details><summary>Account ID</summary><code>{session.accountId}</code></details>}
      <BookingHistory />
      <button className="text-button" type="button" onClick={logout}>Sign out</button>
      {sessionError && <p className="form-error" role="alert">{sessionError}</p>}
    </Modal>}
    {modalType === 'admin' && <Modal title={session?.admin ? 'Manage catalog' : 'Admin sign-in'} close={closeModal}>
      {session?.admin ? <AdminCatalog destinations={allDestinations} changed={() => {
        setCatalogRevision(value => value + 1);
        setRevision(value => value + 1);
      }} /> : <AccountAccess session={session} admin signedIn={authenticated} logout={logout} />}
    </Modal>}
  </>;
}

function Modal({ title, close, locked = false, children }) {
  const dialog = useRef(null);
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => { if (element.open) element.close(); };
  }, []);

  return <dialog ref={dialog} className="modal" aria-labelledby="dialog-title" onCancel={event => {
    event.preventDefault();
    if (!locked) close();
  }}>
    <div className="modal-header">
      <h2 id="dialog-title">{title}</h2>
      <button className="close-button" type="button" aria-label="Close dialog" disabled={locked} onClick={close}>×</button>
    </div>
    {children}
  </dialog>;
}

function TripGallery({ tour, destination }) {
  const [index, setIndex] = useState(0);
  const photos = destination?.photos ?? [];
  if (!photos.length) return <TourPhoto tour={tour} className="modal-photo" />;
  const photo = photos[index] ?? photos[0];
  return <section className="trip-gallery" aria-label={`${tour.destination} photo gallery`}>
    <div className="gallery-image">
      <img src={photo.src} alt={photo.alt} />
      <button className="gallery-prev" type="button" aria-label="Previous photo"
        onClick={() => setIndex((index + photos.length - 1) % photos.length)}>‹</button>
      <button className="gallery-next" type="button" aria-label="Next photo"
        onClick={() => setIndex((index + 1) % photos.length)}>›</button>
    </div>
    <p aria-live="polite">{photo.alt} · {index + 1} of {photos.length}</p>
    <div className="gallery-thumbs">
      {photos.map((item, position) => <button type="button" key={`${position}-${item.src}`} aria-label={`Show ${item.alt}`}
        aria-pressed={index === position} onClick={() => setIndex(position)}><img src={item.thumbnail || item.src} alt="" loading="lazy" /></button>)}
    </div>
  </section>;
}

function TripDialog({ preview, destination, close, complete, refreshTours, session, requireSignIn }) {
  const [tour, setTour] = useState(preview);
  const [refresh, setRefresh] = useState(0);
  const [checking, setChecking] = useState(true);
  const [detailsError, setDetailsError] = useState('');
  const [booking, setBooking] = useState(false);
  const [name, setName] = useState(session?.name ?? '');
  const [email, setEmail] = useState(session?.email ?? '');
  const [payment, setPayment] = useState('APPROVED');
  const [guests, setGuests] = useState(1);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const attempt = useRef(null);
  const nameField = useRef(null);

  useEffect(() => {
    const controller = new AbortController();
    setChecking(true);
    setDetailsError('');
    getTour(preview.id, controller.signal).then(data => {
      if (!controller.signal.aborted) {
        setTour(data);
        setGuests(previous => Math.min(previous, Math.max(1, data.availableSeats)));
        setChecking(false);
      }
    }).catch(failure => {
      if (!controller.signal.aborted) {
        setDetailsError(failure.message);
        setChecking(false);
      }
    });
    return () => controller.abort();
  }, [preview.id, refresh]);

  useEffect(() => { if (booking) nameField.current?.focus(); }, [booking]);

  const capacity = Math.min(tour.availableSeats, 20);

  async function submit(event) {
    event.preventDefault();
    if (pending || checking || detailsError || guests > capacity) return;
    if (!name.trim()) {
      setError('Enter your full name.');
      nameField.current?.focus();
      return;
    }
    const payload = { tourId: tour.id, customerName: name.trim(), email: email.trim(), guests };
    const signature = JSON.stringify(payload);
    setPending(true);
    setError('');
    try {
      if (attempt.current?.signature !== signature) attempt.current = { signature, key: crypto.randomUUID() };
      complete(await createBooking(payload, attempt.current.key, payment));
    } catch (failure) {
      setError(failure.message);
      if (failure.status === 409) {
        setRefresh(value => value + 1);
        refreshTours();
      }
    } finally {
      setPending(false);
    }
  }

  return <Modal title={booking ? 'Reserve your places' : tour.name} close={close} locked={pending}>
    {booking ? <TourPhoto tour={tour} destination={destination} className="modal-photo" />
      : <TripGallery key={tour.destination} tour={tour} destination={destination} />}
    <div className="trip-detail">
      <div className="card-meta"><span>{tour.destination}</span><span>{tour.days} days</span></div>
      {booking && <h3>{tour.name}</h3>}
      {!booking && <p>{tour.description}</p>}
      {checking ? <p className="muted" role="status">Checking availability…</p>
        : detailsError ? <div role="alert"><p className="form-error">{detailsError}</p>
          <button className="text-button" onClick={() => setRefresh(value => value + 1)}>Refresh availability</button></div>
        : <p className="availability-status">{capacity > 0 ? `${tour.availableSeats} places available` : 'Sold out'}</p>}
    </div>
    {booking ? <form className="booking-form" onSubmit={submit} aria-busy={pending}>
      <label>Full name<input ref={nameField} required autoComplete="name" maxLength={100} value={name}
        disabled={pending} onChange={event => setName(event.target.value)} /></label>
      <label>Email address<input type="email" required autoComplete="email" maxLength={254} value={email}
        disabled={pending} onChange={event => setEmail(event.target.value)} /></label>
      <fieldset className="guest-field" disabled={pending || checking || Boolean(detailsError) || capacity < 1}>
        <legend>Travelers</legend>
        <button type="button" aria-label="Remove one traveler" disabled={guests <= 1} onClick={() => setGuests(value => value - 1)}>−</button>
        <output aria-live="polite">{guests}</output>
        <button type="button" aria-label="Add one traveler" disabled={guests >= capacity} onClick={() => setGuests(value => value + 1)}>+</button>
      </fieldset>
      <div className="booking-total"><span>Booking total</span><strong>{money(tour.price * guests)}</strong></div>
      {error && <p className="form-error" role="alert">{error}</p>}
      <label>Demo payment scenario<select value={payment} disabled={pending} onChange={event => setPayment(event.target.value)}>
        <option value="APPROVED">Approve simulated payment</option>
        <option value="DECLINED">Decline simulated payment</option>
      </select></label>
      <p className="muted booking-note">No card details or real money are collected.</p>
      <button className="button button-primary" disabled={pending || checking || Boolean(detailsError) || capacity < 1}>
        {pending ? 'Confirming…' : 'Pay and reserve (demo)'}
      </button>
    </form> : <div className="modal-actions">
      <div><strong>{money(tour.price)}</strong><small> per person</small></div>
      <button className="button button-primary" disabled={checking || Boolean(detailsError) || capacity < 1}
        onClick={() => session?.signedIn ? setBooking(true) : requireSignIn()}>{session?.signedIn ? 'Reserve a place' : 'Sign in to reserve'}</button>
    </div>}
  </Modal>;
}

function Confirmation({ booking, close }) {
  return <Modal title="Reservation confirmed" close={close}>
    <div className="confirmation">
      <p>{booking.tourName} · {booking.guests} {booking.guests === 1 ? 'traveler' : 'travelers'}</p>
      <strong className="confirmation-total">{money(booking.total)}</strong>
      <p>Demo payment approved</p>
      <p className="muted">Save your booking reference for your records.</p>
      <code>{booking.reference}</code>
      <button className="button button-primary" onClick={close}>Done</button>
    </div>
  </Modal>;
}

createRoot(document.getElementById('root')).render(<App />);
