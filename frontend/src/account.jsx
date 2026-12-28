import React, { useEffect, useState } from 'react';
import { addCatalogEntry, authenticate, bookingHistory, getSession, trackBooking } from './api';
import { money } from './catalog';

export function AccountAccess({ session, admin, signup, changeMode, signedIn, logout }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const [passwordVisible, setPasswordVisible] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const payload = Object.fromEntries(new FormData(form));
    setPending(true);
    setError('');
    try {
      await authenticate(signup, payload);
      signedIn(await getSession());
    } catch (failure) {
      setError(failure.message);
    } finally {
      setPending(false);
    }
  }

  if (session?.signedIn) return <div className="account-panel">
    <p>{admin ? 'This account does not have administrator access.' : `Signed in as ${session.email}.`}</p>
    <button className="button button-outline" type="button" onClick={logout}>Sign out</button>
  </div>;

  return <div className="account-panel">
    {admin && <p>Use an E-Tour account with administrator access.</p>}
    <form className="booking-form" onSubmit={submit}>
      {signup && <label>Full name<input name="name" required maxLength={100} autoComplete="name" disabled={pending} /></label>}
      <label>Email address<input name="email" type="email" required maxLength={254} autoComplete="username" disabled={pending} /></label>
      <div className="password-field">
        <label htmlFor="account-password">Password</label>
        <div className="password-control">
          <input id="account-password" name="password" type={passwordVisible ? 'text' : 'password'}
            required minLength={signup ? 12 : undefined} maxLength={72}
            autoComplete={signup ? 'new-password' : 'current-password'} disabled={pending} />
          <button className="password-toggle" type="button"
            aria-label={passwordVisible ? 'Hide password' : 'Show password'} aria-controls="account-password"
            onClick={() => setPasswordVisible(visible => !visible)}>
            <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">
              <path d="M2 12s3.6-6 10-6 10 6 10 6-3.6 6-10 6-10-6-10-6Z" />
              <circle cx="12" cy="12" r="2.5" />
              {passwordVisible && <path d="m3 3 18 18" />}
            </svg>
          </button>
        </div>
      </div>
      {signup && <p className="muted booking-note">Use at least 12 characters.</p>}
      {error && <p className="form-error" role="alert">{error}</p>}
      <button className="button button-primary" disabled={pending}>{pending ? 'Please wait…' : signup ? 'Create account' : 'Sign in'}</button>
    </form>
    {!admin && <button type="button" className="text-button" disabled={pending} onClick={changeMode}>{signup ? 'Already have an account? Sign in' : 'New to E-Tour? Create an account'}</button>}
  </div>;
}

export function BookingHistory() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [tracking, setTracking] = useState(null);
  const [trackingError, setTrackingError] = useState('');
  const [searching, setSearching] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    setResult(null);
    setError('');
    bookingHistory(page, controller.signal)
      .then(data => { if (!controller.signal.aborted) setResult(data); })
      .catch(failure => { if (!controller.signal.aborted) setError(failure.message); });
    return () => controller.abort();
  }, [page]);

  if (error) return <p className="form-error" role="alert">{error}</p>;
  if (!result) return <p role="status">Loading your bookings…</p>;

  async function lookup(event) {
    event.preventDefault();
    const reference = new FormData(event.currentTarget).get('reference').trim();
    setSearching(true);
    setTrackingError('');
    setTracking(null);
    try {
      setTracking(await trackBooking(reference));
    } catch (failure) {
      setTrackingError(failure.status === 400 ? 'Enter a valid booking reference.' : failure.message);
    } finally {
      setSearching(false);
    }
  }

  return <>
    <form className="booking-form" onSubmit={lookup}>
      <label>Booking reference<input name="reference" required minLength={36} maxLength={36} /></label>
      <button className="button button-outline" disabled={searching}>{searching ? 'Looking up…' : 'Track booking'}</button>
      {trackingError && <p className="form-error" role="alert">{trackingError}</p>}
      {tracking && <p role="status">{tracking.tourName} · Confirmed · {money(tracking.total)}</p>}
    </form>
    {result.length === 0 ? <p className="muted">{page ? 'There are no more bookings.' : 'Your reservations will appear here.'}</p>
      : <ul className="tracking-list">{result.map(booking => <li key={booking.reference}>
        <h3>{booking.tourName}</h3>
        <p>{booking.guests} travelers · {money(booking.total)} · {new Date(booking.createdAt).toLocaleDateString('en-IN')}</p>
        <p>Confirmed · {booking.paymentStatus === 'DEMO_PAID' ? 'Demo payment approved' : 'Payment not recorded'}</p>
        <code>{booking.reference}</code>
      </li>)}</ul>}
    {(page > 0 || result.length === 20) && <nav className="pagination" aria-label="Booking pages">
      <button className="button button-outline" disabled={page === 0} onClick={() => setPage(value => value - 1)}>Previous</button>
      <span>Page {page + 1}</span>
      <button className="button button-outline" disabled={result.length < 20} onClick={() => setPage(value => value + 1)}>Next</button>
    </nav>}
  </>;
}

export function AdminCatalog({ destinations, changed }) {
  const [type, setType] = useState('tours');
  const [editName, setEditName] = useState('');
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [pending, setPending] = useState(false);
  const editing = type === 'edit';
  const destination = editing ? destinations.find(item => item.name === editName && item.region) : null;

  async function submit(event) {
    event.preventDefault();
    if (pending) return;
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    if (type === 'tours') {
      data.price = Number(data.price);
      data.days = Number(data.days);
      data.seats = Number(data.seats);
    } else {
      if (editing) data.name = destination.name;
      const lines = data.gallery.split(/\r?\n/).map(line => line.trim()).filter(Boolean);
      const photos = lines.map(line => {
        const separator = line.indexOf('|');
        const src = separator < 0 ? line : line.slice(0, separator).trim();
        const alt = separator < 0 ? '' : line.slice(separator + 1).trim();
        const original = destination?.photos.find(photo => photo.src === src);
        return { src, alt, thumbnail: original?.thumbnail };
      });
      if (photos.length > 6 || photos.some(photo => !photo.src || !photo.alt)) {
        setNotice('');
        setError('Enter up to six photos, one URL and description separated by | on each line.');
        return;
      }
      delete data.gallery;
      data.photos = photos;
    }
    setError('');
    setNotice('');
    setPending(true);
    try {
      await addCatalogEntry(editing ? 'destinations' : type, data, editing ? 'PUT' : 'POST');
      if (!editing) form.reset();
      setNotice(type === 'tours' ? 'Tour published.' : 'Destination saved.');
      changed();
    } catch (failure) {
      setError(failure.message);
    } finally {
      setPending(false);
    }
  }

  return <div className="admin-panel">
    <div className="admin-tabs" aria-label="Catalog section">
      <button className="button button-outline" type="button" disabled={pending} aria-pressed={type === 'tours'}
        onClick={() => { setType('tours'); setError(''); setNotice(''); }}>Add tour</button>
      <button className="button button-outline" type="button" disabled={pending} aria-pressed={type === 'destinations'}
        onClick={() => { setType('destinations'); setError(''); setNotice(''); }}>Add destination</button>
      <button className="button button-outline" type="button" disabled={pending} aria-pressed={editing}
        onClick={() => { setType('edit'); setError(''); setNotice(''); }}>Edit destination</button>
    </div>
    {editing && <label>Destination to edit <select value={editName} disabled={pending} onChange={event => {
      setEditName(event.target.value); setError(''); setNotice('');
    }}>
      <option value="">Select a destination</option>
      {destinations.filter(item => item.region).map(item => <option key={item.name}>{item.name}</option>)}
    </select></label>}
    {(!editing || destination) && <form key={`${type}-${editName}`} className="booking-form" onSubmit={submit}>
      <fieldset disabled={pending}>
        {!editing && <label>{type === 'tours' ? 'Tour name' : 'Destination name'}<input name="name" required maxLength={type === 'tours' ? 120 : 100} /></label>}
        {type !== 'tours' ? <>
          <label>Region<input name="region" required maxLength={100} defaultValue={destination?.region} /></label>
          <label>Travel theme<input name="theme" maxLength={80} defaultValue={destination?.theme ?? ''} /></label>
          <label>Gallery photos<textarea name="gallery" rows={5} placeholder="https://example.com/photo.jpg | Riverside at sunset"
            defaultValue={destination?.photos.map(photo => `${photo.src} | ${photo.alt}`).join('\n')} />
            <small>Up to six photos. Enter URL | description on each line. The first photo is the cover.</small>
          </label>
        </> : <>
          <label>Destination<select name="destination" required defaultValue="">
            <option value="" disabled>Select a destination</option>
            {destinations.map(destination => <option key={destination.name}>{destination.name}</option>)}
          </select></label>
          <label>Description<textarea name="description" required maxLength={600} rows={3} /></label>
          <label>Price per person (₹)<input name="price" required type="number" min="1" max="99999999.99" step=".01" /></label>
          <label>Duration in days<input name="days" required type="number" min="1" max="365" /></label>
          <label>Available seats<input name="seats" required type="number" min="0" max="100000" /></label>
        </>}
        <button className="button button-primary" type="submit">{pending ? 'Saving…' : type === 'tours' ? 'Publish tour' : 'Save destination'}</button>
      </fieldset>
      {notice && <p role="status">{notice}</p>}
      {error && <p className="form-error" role="alert">{error}</p>}
    </form>}
  </div>;
}
