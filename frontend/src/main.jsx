import React, { useState, useEffect } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

const money = value => new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', maximumFractionDigits: 0
}).format(value);

async function request(path, options) {
  const response = await fetch(path, options);
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message || 'Request failed. Please try again.');
  return data;
}

function App() {
  const [filters, setFilters] = useState({ destination: '', maxPrice: '', available: false, sort: 'priceAsc' });
  const [query, setQuery] = useState(filters);
  const [page, setPage] = useState(0);
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selected, setSelected] = useState(null);
  const [confirmation, setConfirmation] = useState(null);
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    const abort = new AbortController();
    const params = new URLSearchParams({ ...query, page, size: 9 });
    if (!query.maxPrice) params.delete('maxPrice');
    setLoading(true);
    setError('');
    request('/api/tours?' + params, { signal: abort.signal })
      .then(setResults)
      .catch(e => { if (e.name !== 'AbortError') setError(e.message); })
      .finally(() => { if (!abort.signal.aborted) setLoading(false); });
    return () => abort.abort();
  }, [query, page, revision]);

  const update = (key, value) => setFilters(previous => ({ ...previous, [key]: value }));
  const search = event => { event.preventDefault(); setPage(0); setQuery({ ...filters }); };

  return <div className="app">
    <header className="nav"><a href="#" className="brand"><span className="logo">e.</span>E-Tour</a>
      <a href="#tours">Explore tours</a><span className="nav-note">Travel your way</span>
    </header>
    <section className="hero">
      <div className="hero-inner"><div className="eyebrow">Explore India</div>
        <h1>Somewhere new<br/>is calling.</h1>
        <p>Find your next getaway, compare tours and book your place.</p>
      </div>
      <form className="search" onSubmit={search}>
        <label>Destination<input value={filters.destination} onChange={e => update('destination', e.target.value)} placeholder="e.g. Goa, Jaipur" /></label>
        <label>Budget per person<input type="number" min="0" placeholder="Any budget" value={filters.maxPrice} onChange={e => update('maxPrice', e.target.value)} /></label>
        <label>Sort by<select value={filters.sort} onChange={e => update('sort', e.target.value)}>
          <option value="priceAsc">Price: low to high</option><option value="priceDesc">Price: high to low</option><option value="duration">Shortest trip</option>
        </select></label>
        <button type="submit">Find tours</button>
        <label className="check"><input type="checkbox" checked={filters.available} onChange={e => update('available', e.target.checked)} /> Only available tours</label>
      </form>
    </section>
    <main id="tours">
      <div className="section-title"><h2>Explore our tours</h2><span>{results && !loading && !error ? results.totalElements + ' tours found' : ''}</span></div>
      {loading ? <div className="message" role="status">Finding your next adventure…</div> : error ?
        <div className="message error" role="alert">{error} <button onClick={() => setRevision(v => v + 1)}>Retry</button></div> :
        results?.content?.length ? <div className="cards">{results.content.map((tour, index) =>
          <article className="tour" key={tour.id}>
            <div className={'destination tone-' + ((tour.id || index) % 6)}><span>{tour.destination}</span><div className="horizon" /></div>
            <div className="tour-body"><div className="trip-meta">{tour.days} days <span>·</span> {tour.availableSeats ? tour.availableSeats + ' seats available' : 'Sold out'}</div>
              <h3>{tour.name}</h3><p>{tour.description}</p>
              <div className="tour-footer"><div><strong>{money(tour.price)}</strong><small> per person</small></div>
                <button disabled={!tour.availableSeats} onClick={() => setSelected(tour)}>Book tour</button></div>
            </div>
          </article>
        )}</div> : <div className="message">No matching tours. Try a different destination or budget.</div>}
      {!loading && !error && results?.totalPages > 1 && <div className="pagination">
        <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>Previous</button>
        <span>Page {page + 1} of {results.totalPages}</span>
        <button disabled={page + 1 >= results.totalPages} onClick={() => setPage(p => p + 1)}>Next</button>
      </div>}
    </main>
    <footer>E-Tour · Demo booking application</footer>
    {selected && <BookingDialog tour={selected} close={() => setSelected(null)} complete={data => {
      setSelected(null); setConfirmation(data); setRevision(v => v + 1);
    }}/>}
    {confirmation && <div className="overlay"><section className="dialog" role="dialog" aria-modal="true" aria-labelledby="confirmed">
      <h2 id="confirmed">Booking confirmed!</h2><p>{confirmation.tourName} · {confirmation.guests} guest(s)</p>
      <p>Total: <strong>{money(confirmation.total)}</strong></p><label>Booking reference</label><code className="reference">{confirmation.reference}</code>
      <p className="muted">Save your reference for your records. No payment was collected.</p><button onClick={() => setConfirmation(null)}>Done</button>
    </section></div>}
  </div>;
}

function BookingDialog({ tour, close, complete }) {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [guests, setGuests] = useState(1);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  async function submit(e) {
    e.preventDefault();
    if (pending) return;
    setPending(true); setError('');
    try {
      complete(await request('/api/bookings', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ tourId: tour.id, customerName: name, email, guests: Number(guests) })
      }));
    } catch (err) { setError(err.message); setPending(false); }
  }
  return <div className="overlay"><section className="dialog" role="dialog" aria-modal="true" aria-labelledby="book-title">
    <div className="section-title"><h2 id="book-title">Book {tour.name}</h2><button className="close" disabled={pending} onClick={close} aria-label="Close">×</button></div>
    <p>{tour.destination} · {tour.days} days</p>
    <form onSubmit={submit}>
      <label>Full name<input autoFocus required maxLength={100} value={name} onChange={e => setName(e.target.value)} /></label>
      <label>Email address<input required type="email" maxLength={254} value={email} onChange={e => setEmail(e.target.value)} /></label>
      <label>Guests<input required type="number" min="1" max={Math.min(tour.availableSeats, 20)} value={guests} onChange={e => setGuests(e.target.value)} /></label>
      <div className="total">Total <strong>{money(tour.price * Number(guests || 0))}</strong></div>
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={pending} type="submit">{pending ? 'Booking…' : 'Confirm booking'}</button>
    </form>
  </section></div>;
}

createRoot(document.getElementById('root')).render(<App />);
