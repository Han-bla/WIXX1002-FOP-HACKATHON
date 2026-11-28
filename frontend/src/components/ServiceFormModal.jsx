import { useEffect, useState } from 'react';
import { createService, updateService } from '../api/services.js';
import { useToast } from '../context/ToastContext.jsx';
import { CAMPUS_LOCATIONS, CATEGORIES } from '../utils/constants.js';
import { fieldErrorFor } from '../utils/format.js';
import ErrorBanner from './ErrorBanner.jsx';
import Modal from './Modal.jsx';

const EMPTY_FORM = {
  title: '',
  description: '',
  category: 'PRINTING',
  price: '',
  location: 'Library',
  openTime: '08:00',
  closeTime: '18:00',
  durationMinutes: '30',
  available: true,
};

export default function ServiceFormModal({ open, initial, onClose, onSaved }) {
  const isEdit = Boolean(initial);
  const { notify } = useToast();
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setError(null);
    setSaving(false);
    if (initial) {
      setForm({
        title: initial.title || '',
        description: initial.description || '',
        category: initial.category || 'OTHER',
        price: String(initial.price ?? ''),
        location: initial.location || '',
        openTime: initial.openTime || '08:00',
        closeTime: initial.closeTime || '18:00',
        durationMinutes: String(initial.durationMinutes ?? ''),
        available: Boolean(initial.available),
      });
    } else {
      setForm({ ...EMPTY_FORM });
    }
  }, [open, initial]);

  function update(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSaving(true);
    setError(null);

    const payload = {
      title: form.title.trim(),
      description: form.description.trim(),
      category: form.category,
      price: Number(form.price),
      location: form.location.trim(),
      openTime: form.openTime,
      closeTime: form.closeTime,
      durationMinutes: Number(form.durationMinutes),
    };

    if (isEdit) {
      payload.available = Boolean(form.available);
    }

    try {
      const saved = isEdit
        ? await updateService(initial.id, payload)
        : await createService(payload);
      notify(isEdit ? 'Service updated.' : 'Service created.');
      onSaved(saved, isEdit);
      onClose();
    } catch (submitError) {
      setError(submitError);
    } finally {
      setSaving(false);
    }
  }

  const submit = (
    <>
      <button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>
        Cancel
      </button>
      <button type="submit" form="service-form" className="btn btn-primary" disabled={saving}>
        {saving ? 'Saving…' : isEdit ? 'Save changes' : 'Create service'}
      </button>
    </>
  );

  return (
    <Modal
      open={open}
      title={isEdit ? 'Edit service' : 'Create a service'}
      description={
        isEdit
          ? 'Update the listing details, price and availability.'
          : 'Describe what students can book. New listings are available immediately.'
      }
      onClose={saving ? undefined : onClose}
      footer={submit}
      size="lg"
    >
      <form id="service-form" className="form-stack" onSubmit={handleSubmit}>
        {error && <ErrorBanner title="Could not save the service" error={error} />}

        <div className="field">
          <label htmlFor="service-title">Service title</label>
          <input
            id="service-title"
            className={`input${fieldErrorFor(error, 'title') ? ' input-error' : ''}`}
            value={form.title}
            onChange={(event) => update('title', event.target.value)}
            placeholder="e.g. A4 black-and-white printing"
            maxLength={120}
            required
            autoFocus
          />
          {fieldErrorFor(error, 'title') && (
            <span className="field-error">{fieldErrorFor(error, 'title')}</span>
          )}
        </div>

        <div className="field">
          <label htmlFor="service-description">Description</label>
          <textarea
            id="service-description"
            className={`input textarea${fieldErrorFor(error, 'description') ? ' input-error' : ''}`}
            value={form.description}
            onChange={(event) => update('description', event.target.value)}
            placeholder="What is included, how long it takes, and anything students should bring."
            rows={3}
            maxLength={600}
            required
          />
          {fieldErrorFor(error, 'description') && (
            <span className="field-error">{fieldErrorFor(error, 'description')}</span>
          )}
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="service-category">Category</label>
            <select
              id="service-category"
              className="input select"
              value={form.category}
              onChange={(event) => update('category', event.target.value)}
              required
            >
              {CATEGORIES.map((category) => (
                <option key={category.value} value={category.value}>
                  {category.label}
                </option>
              ))}
            </select>
          </div>

          <div className="field">
            <label htmlFor="service-price">Price (RM)</label>
            <input
              id="service-price"
              type="number"
              className={`input${fieldErrorFor(error, 'price') ? ' input-error' : ''}`}
              value={form.price}
              onChange={(event) => update('price', event.target.value)}
              min="0"
              step="0.01"
              placeholder="8.00"
              required
            />
            {fieldErrorFor(error, 'price') && (
              <span className="field-error">{fieldErrorFor(error, 'price')}</span>
            )}
          </div>
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="service-location">Campus location</label>
            <input
              id="service-location"
              className={`input${fieldErrorFor(error, 'location') ? ' input-error' : ''}`}
              value={form.location}
              onChange={(event) => update('location', event.target.value)}
              list="service-location-options"
              placeholder="e.g. Block A"
              maxLength={80}
              required
            />
            <datalist id="service-location-options">
              {CAMPUS_LOCATIONS.map((location) => (
                <option key={location} value={location} />
              ))}
            </datalist>
            {fieldErrorFor(error, 'location') && (
              <span className="field-error">{fieldErrorFor(error, 'location')}</span>
            )}
          </div>

          <div className="field">
            <label htmlFor="service-duration">Service duration (minutes)</label>
            <input
              id="service-duration"
              type="number"
              className={`input${fieldErrorFor(error, 'durationMinutes') ? ' input-error' : ''}`}
              value={form.durationMinutes}
              onChange={(event) => update('durationMinutes', event.target.value)}
              min="1"
              max="480"
              step="1"
              required
            />
            {fieldErrorFor(error, 'durationMinutes') && (
              <span className="field-error">{fieldErrorFor(error, 'durationMinutes')}</span>
            )}
          </div>
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="service-open">Opens at</label>
            <input
              id="service-open"
              type="time"
              className={`input${fieldErrorFor(error, 'openTime') ? ' input-error' : ''}`}
              value={form.openTime}
              onChange={(event) => update('openTime', event.target.value)}
              required
            />
            {fieldErrorFor(error, 'openTime') && (
              <span className="field-error">{fieldErrorFor(error, 'openTime')}</span>
            )}
          </div>

          <div className="field">
            <label htmlFor="service-close">Closes at</label>
            <input
              id="service-close"
              type="time"
              className={`input${fieldErrorFor(error, 'closeTime') ? ' input-error' : ''}`}
              value={form.closeTime}
              onChange={(event) => update('closeTime', event.target.value)}
              required
            />
            {fieldErrorFor(error, 'closeTime') && (
              <span className="field-error">{fieldErrorFor(error, 'closeTime')}</span>
            )}
          </div>
        </div>

        {isEdit && (
          <label className="checkbox-row">
            <input
              type="checkbox"
              checked={form.available}
              onChange={(event) => update('available', event.target.checked)}
            />
            <span>
              <strong>Available for booking</strong>
              <small>Turn this off to hide the listing from the marketplace.</small>
            </span>
          </label>
        )}
      </form>
    </Modal>
  );
}
