import { useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { planErrands } from '../api/errands.js';
import Badge, { StatusBadge } from '../components/Badge.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import PageHeader from '../components/PageHeader.jsx';
import {
  CAMPUS_LOCATIONS,
  CATEGORIES,
  FEASIBILITY_META,
  PRIORITIES,
  STOP_STATUS_META,
} from '../utils/constants.js';
import {
  defaultDeadline,
  formatDateTimeInput,
  formatEnum,
  formatTime,
  toLocalDateTimeInput,
} from '../utils/format.js';
import { useToast } from '../context/ToastContext.jsx';

function addMinutesToTime(time, minutes) {
  const [hours, mins] = time.split(':').map(Number);
  const total = (hours * 60 + mins + minutes) % (24 * 60);
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;
}

function nextQuarterHour() {
  const base = new Date();
  base.setSeconds(0, 0);
  const minutes = base.getMinutes();
  base.setMinutes(minutes <= 30 ? 30 : 0);
  if (minutes > 30) base.setHours(base.getHours() + 1);
  if (base.getHours() < 8) {
    base.setHours(9, 0, 0, 0);
  }
  if (base.getHours() >= 19) {
    base.setDate(base.getDate() + 1);
    base.setHours(9, 0, 0, 0);
  }
  return base;
}

export default function AssistantPage() {
  const { notify } = useToast();
  const nextId = useRef(2);
  const [startingLocation, setStartingLocation] = useState('Library');
  const [startTime, setStartTime] = useState('');
  const [deadline, setDeadline] = useState(() => defaultDeadline());
  const [errands, setErrands] = useState(() => [
    {
      id: 1,
      name: '',
      category: 'PRINTING',
      priority: 'MEDIUM',
      preferredCompletionTime: '',
      estimatedDurationMinutes: '15',
      location: '',
    },
  ]);
  const [plan, setPlan] = useState(null);
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  function addErrand() {
    if (errands.length >= 20) return;
    setErrands((current) => [
      ...current,
      {
        id: nextId.current++,
        name: '',
        category: 'PRINTING',
        priority: 'MEDIUM',
        preferredCompletionTime: '',
        estimatedDurationMinutes: '15',
        location: '',
      },
    ]);
  }

  function removeErrand(id) {
    setErrands((current) => current.filter((errand) => errand.id !== id));
  }

  function updateErrand(id, field, value) {
    setErrands((current) =>
      current.map((errand) => (errand.id === id ? { ...errand, [field]: value } : errand)),
    );
  }

  function fillExample() {
    const base = nextQuarterHour();
    const start = `${String(base.getHours()).padStart(2, '0')}:${String(base.getMinutes()).padStart(2, '0')}`;
    const deadlineDate = new Date(base.getTime() + 90 * 60 * 1000);

    setStartingLocation('Library');
    setStartTime(start);
    setDeadline(toLocalDateTimeInput(deadlineDate));
    setPlan(null);
    setError(null);
    setErrands([
      {
        id: nextId.current++,
        name: 'Print assignment',
        category: 'PRINTING',
        priority: 'HIGH',
        preferredCompletionTime: addMinutesToTime(start, 20),
        estimatedDurationMinutes: '10',
        location: 'Library',
      },
      {
        id: nextId.current++,
        name: 'Collect parcel',
        category: 'PARCEL',
        priority: 'URGENT',
        preferredCompletionTime: addMinutesToTime(start, 40),
        estimatedDurationMinutes: '15',
        location: 'Block C',
      },
      {
        id: nextId.current++,
        name: 'Buy notebook',
        category: 'ESSENTIALS',
        priority: 'MEDIUM',
        preferredCompletionTime: addMinutesToTime(start, 55),
        estimatedDurationMinutes: '10',
        location: 'Student Center',
      },
    ]);
    notify('Example errands loaded. Generate the plan to see the backend schedule.', 'info');
  }

  async function handleGenerate(event) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    setPlan(null);

    const payload = {
      startingLocation: startingLocation.trim(),
      deadline,
      errands: errands.map((errand) => {
        const item = {
          name: errand.name.trim(),
          category: errand.category,
          priority: errand.priority,
          estimatedDurationMinutes: Number(errand.estimatedDurationMinutes),
        };
        if (errand.preferredCompletionTime) {
          item.preferredCompletionTime = errand.preferredCompletionTime;
        }
        if (errand.location && errand.location.trim()) {
          item.location = errand.location.trim();
        }
        return item;
      }),
    };

    if (startTime) {
      payload.startTime = startTime;
    }

    try {
      const result = await planErrands(payload);
      setPlan(result);
      notify(
        result.feasible
          ? 'Plan generated. Check the timeline below.'
          : 'Plan generated, but it does not fit the deadline.',
        result.feasible ? 'success' : 'info',
      );
    } catch (planError) {
      setError(planError);
    } finally {
      setSubmitting(false);
    }
  }

  const feasibility = plan ? FEASIBILITY_META[plan.feasibility] || FEASIBILITY_META.FEASIBLE : null;

  return (
    <section className="section assistant-page">
      <div className="container">
        <PageHeader
          eyebrow="Smart Errand Assistant"
          title="Plan every errand in one route"
          description="Add your tasks and deadline. The Java backend matches providers, checks opening hours and travel time, then returns a transparent schedule with warnings."
          actions={
            <Link to="/marketplace" className="btn btn-secondary">
              <Icon name="bag" size={17} />
              Browse services
            </Link>
          }
        />

        <div className="assistant-layout">
          <form className="planner-form panel" onSubmit={handleGenerate}>
            <div className="planner-form-head">
              <div>
                <span className="eyebrow">Step 1</span>
                <h2>Plan details</h2>
              </div>
              <button type="button" className="text-button" onClick={fillExample}>
                <Icon name="sparkles" size={15} />
                Load example
              </button>
            </div>

            <div className="field">
              <label htmlFor="plan-start-location">Starting location</label>
              <input
                id="plan-start-location"
                className="input"
                value={startingLocation}
                onChange={(event) => setStartingLocation(event.target.value)}
                list="plan-location-options"
                placeholder="e.g. Library"
                maxLength={80}
                required
              />
              <datalist id="plan-location-options">
                {CAMPUS_LOCATIONS.map((location) => (
                  <option key={location} value={location} />
                ))}
              </datalist>
              <span className="field-hint">
                Use a listed campus location for accurate walking estimates.
              </span>
            </div>

            <div className="form-grid form-grid-2">
              <div className="field">
                <label htmlFor="plan-start-time">
                  Start time <span className="label-optional">optional</span>
                </label>
                <input
                  id="plan-start-time"
                  type="time"
                  className="input"
                  value={startTime}
                  onChange={(event) => setStartTime(event.target.value)}
                />
              </div>

              <div className="field">
                <label htmlFor="plan-deadline">Overall deadline</label>
                <input
                  id="plan-deadline"
                  type="datetime-local"
                  className="input"
                  value={deadline}
                  onChange={(event) => setDeadline(event.target.value)}
                  required
                />
              </div>
            </div>

            <div className="planner-form-head planner-errands-head">
              <div>
                <span className="eyebrow">Step 2</span>
                <h2>Your errands</h2>
              </div>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={addErrand}
                disabled={errands.length >= 20}
              >
                <Icon name="plus" size={16} />
                Add errand
              </button>
            </div>

            <div className="errand-list">
              {errands.map((errand, index) => (
                <div className="errand-editor" key={errand.id}>
                  <div className="errand-editor-head">
                    <span className="errand-number">Errand {index + 1}</span>
                    <button
                      type="button"
                      className="icon-button icon-button-danger"
                      onClick={() => removeErrand(errand.id)}
                      disabled={errands.length === 1}
                      aria-label={`Remove errand ${index + 1}`}
                    >
                      <Icon name="trash" size={17} />
                    </button>
                  </div>

                  <div className="field">
                    <label htmlFor={`errand-name-${errand.id}`}>Name</label>
                    <input
                      id={`errand-name-${errand.id}`}
                      className="input"
                      value={errand.name}
                      onChange={(event) => updateErrand(errand.id, 'name', event.target.value)}
                      placeholder="e.g. Collect parcel"
                      maxLength={120}
                      required
                    />
                  </div>

                  <div className="form-grid form-grid-2">
                    <div className="field">
                      <label htmlFor={`errand-category-${errand.id}`}>Category</label>
                      <select
                        id={`errand-category-${errand.id}`}
                        className="input select"
                        value={errand.category}
                        onChange={(event) => updateErrand(errand.id, 'category', event.target.value)}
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
                      <label htmlFor={`errand-priority-${errand.id}`}>Priority</label>
                      <select
                        id={`errand-priority-${errand.id}`}
                        className="input select"
                        value={errand.priority}
                        onChange={(event) => updateErrand(errand.id, 'priority', event.target.value)}
                        required
                      >
                        {PRIORITIES.map((priority) => (
                          <option key={priority.value} value={priority.value}>
                            {priority.label}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>

                  <div className="form-grid form-grid-2">
                    <div className="field">
                      <label htmlFor={`errand-preferred-${errand.id}`}>
                        Preferred time <span className="label-optional">optional</span>
                      </label>
                      <input
                        id={`errand-preferred-${errand.id}`}
                        type="time"
                        className="input"
                        value={errand.preferredCompletionTime}
                        onChange={(event) =>
                          updateErrand(errand.id, 'preferredCompletionTime', event.target.value)
                        }
                      />
                    </div>

                    <div className="field">
                      <label htmlFor={`errand-duration-${errand.id}`}>Estimate (minutes)</label>
                      <input
                        id={`errand-duration-${errand.id}`}
                        type="number"
                        className="input"
                        value={errand.estimatedDurationMinutes}
                        onChange={(event) =>
                          updateErrand(errand.id, 'estimatedDurationMinutes', event.target.value)
                        }
                        min="1"
                        max="480"
                        step="1"
                        required
                      />
                    </div>
                  </div>

                  <div className="field">
                    <label htmlFor={`errand-location-${errand.id}`}>
                      Self-run location <span className="label-optional">optional</span>
                    </label>
                    <input
                      id={`errand-location-${errand.id}`}
                      className="input"
                      value={errand.location}
                      onChange={(event) => updateErrand(errand.id, 'location', event.target.value)}
                      list="plan-location-options"
                      placeholder="Used when no marketplace provider matches"
                      maxLength={80}
                    />
                  </div>
                </div>
              ))}
            </div>

            <button
              type="submit"
              className="btn btn-primary btn-block btn-lg"
              disabled={submitting || errands.length === 0}
            >
              {submitting ? 'Generating plan…' : 'Generate schedule'}
              {!submitting && <Icon name="sparkles" size={18} />}
            </button>

            <p className="form-note">
              Planning is read-only. It does not create bookings or save errand files.
              The backend checks all fields; only complete plans are scheduled.
            </p>
          </form>

          <div className="planner-results">
            {!plan && !error && (
              <div className="panel plan-welcome">
                <EmptyState
                  icon="route"
                  title="Your schedule will appear here"
                  message="Add at least one errand and a deadline, then generate the plan. The sequence, travel times, warnings and suggestions are produced entirely by the Java backend."
                />
                <div className="plan-welcome-steps">
                  <div>
                    <Icon name="flag" size={18} />
                    <span>Set a hard deadline</span>
                  </div>
                  <div>
                    <Icon name="route" size={18} />
                    <span>See the visiting order</span>
                  </div>
                  <div>
                    <Icon name="alert" size={18} />
                    <span>Read deadline warnings</span>
                  </div>
                </div>
              </div>
            )}

            {error && (
              <div className="panel">
                <ErrorBanner title="Plan could not be generated" error={error} />
                {error.fieldErrors && error.fieldErrors.length > 0 && (
                  <ul className="field-error-list">
                    {error.fieldErrors.map((item, index) => (
                      <li key={`${item.field}-${index}`}>
                        <code>{item.field}</code> — {item.message}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )}

            {plan && (
              <>
                <div className={`plan-verdict verdict-${plan.feasibility.toLowerCase()}`}>
                  <span className="plan-verdict-icon">
                    <Icon
                      name={
                        plan.feasibility === 'INFEASIBLE'
                          ? 'alert'
                          : plan.feasibility === 'TIGHT'
                            ? 'clock'
                            : 'checkCircle'
                      }
                      size={26}
                    />
                  </span>
                  <div>
                    <div className="plan-verdict-head">
                      <h2>{feasibility?.label}</h2>
                      <Badge tone={feasibility?.tone || 'slate'} dot>
                        {plan.feasible ? 'Within deadline' : 'Deadline missed'}
                      </Badge>
                    </div>
                    <p>{plan.message}</p>
                  </div>
                </div>

                <div className="plan-metrics">
                  <div>
                    <small>Completion</small>
                    <strong>{formatTime(plan.estimatedCompletionTime)}</strong>
                  </div>
                  <div>
                    <small>Slack</small>
                    <strong className={plan.slackMinutes < 0 ? 'text-danger' : ''}>
                      {plan.slackMinutes} min
                    </strong>
                  </div>
                  <div>
                    <small>Travel</small>
                    <strong>{plan.totalTravelMinutes} min</strong>
                  </div>
                  <div>
                    <small>Tasks</small>
                    <strong>{plan.totalTaskMinutes} min</strong>
                  </div>
                  <div>
                    <small>Waiting</small>
                    <strong>{plan.totalWaitMinutes} min</strong>
                  </div>
                  <div>
                    <small>Total</small>
                    <strong>{plan.totalDurationMinutes} min</strong>
                  </div>
                </div>

                <div className="plan-context card">
                  <span>
                    <Icon name="mapPin" size={15} />
                    From {plan.startingLocation}
                  </span>
                  <span>
                    <Icon name="clock" size={15} />
                    Starts {formatTime(plan.startTime)}
                  </span>
                  <span>
                    <Icon name="flag" size={15} />
                    Due {formatDateTimeInput(plan.deadline)}
                  </span>
                  <span>
                    <Icon name="route" size={15} />
                    {plan.stopCount} stops
                  </span>
                </div>

                <div className="panel">
                  <div className="panel-head">
                    <div>
                      <span className="eyebrow">Recommended sequence</span>
                      <h2>Your route</h2>
                    </div>
                    <Badge tone="slate">Greedy heuristic</Badge>
                  </div>

                  <ol className="plan-timeline">
                    {plan.stops.map((stop) => (
                      <li className="timeline-item" key={stop.order}>
                        <span className={`timeline-marker timeline-marker-${stop.status.toLowerCase()}`}>
                          {stop.order}
                        </span>
                        <div className="timeline-card card">
                          <div className="timeline-head">
                            <div>
                              <span className="timeline-tags">
                                {formatEnum(stop.category)} · {formatEnum(stop.priority)}
                              </span>
                              <h3>{stop.errandName}</h3>
                            </div>
                            <StatusBadge status={stop.status} meta={STOP_STATUS_META} />
                          </div>

                          <div className="timeline-provider">
                            <Badge tone={stop.providerType === 'MARKETPLACE' ? 'blue' : 'amber'}>
                              {stop.providerType === 'MARKETPLACE' ? 'Marketplace' : 'Self-run'}
                            </Badge>
                            <strong>{stop.serviceTitle}</strong>
                            {stop.vendorId > 0 && <span>· {stop.vendorName}</span>}
                          </div>

                          <div className="timeline-grid">
                            <div>
                              <small>Travel from</small>
                              <strong>{stop.travelFrom}</strong>
                            </div>
                            <div>
                              <small>Travel</small>
                              <strong>{stop.travelMinutes} min</strong>
                            </div>
                            <div>
                              <small>Arrive</small>
                              <strong>{formatTime(stop.arrivalTime)}</strong>
                            </div>
                            <div>
                              <small>Wait</small>
                              <strong>{stop.waitMinutes} min</strong>
                            </div>
                            <div>
                              <small>Start</small>
                              <strong>{formatTime(stop.startTime)}</strong>
                            </div>
                            <div>
                              <small>Task</small>
                              <strong>{stop.taskDurationMinutes} min</strong>
                            </div>
                            <div>
                              <small>Complete</small>
                              <strong>{formatTime(stop.completionTime)}</strong>
                            </div>
                            <div>
                              <small>Slack</small>
                              <strong className={stop.slackMinutes < 0 ? 'text-danger' : ''}>
                                {stop.slackMinutes} min
                              </strong>
                            </div>
                          </div>

                          <div className="timeline-location">
                            <Icon name="mapPin" size={15} />
                            {stop.location}
                            {stop.openingHours && ` · Open ${stop.openingHours}`}
                          </div>

                          {Array.isArray(stop.warnings) && stop.warnings.length > 0 && (
                            <ul className="warning-list warning-list-compact">
                              {stop.warnings.map((warning, index) => (
                                <li key={`${stop.order}-${index}`}>
                                  <Icon name="alert" size={14} />
                                  {warning}
                                </li>
                              ))}
                            </ul>
                          )}
                        </div>
                      </li>
                    ))}
                  </ol>
                </div>

                <div className="plan-notes-grid">
                  <div className="panel">
                    <div className="panel-head">
                      <div>
                        <span className="eyebrow">Pay attention</span>
                        <h2>Warnings</h2>
                      </div>
                    </div>
                    {plan.warnings.length === 0 ? (
                      <p className="muted">
                        <Icon name="checkCircle" size={16} /> No warnings for this plan.
                      </p>
                    ) : (
                      <ul className="warning-list">
                        {plan.warnings.map((warning, index) => (
                          <li key={`warning-${index}`}>
                            <Icon name="alert" size={16} />
                            {warning}
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>

                  <div className="panel">
                    <div className="panel-head">
                      <div>
                        <span className="eyebrow">Make it work</span>
                        <h2>Suggestions</h2>
                      </div>
                    </div>
                    {plan.suggestions.length === 0 ? (
                      <p className="muted">
                        <Icon name="checkCircle" size={16} /> No suggestions needed.
                      </p>
                    ) : (
                      <ul className="suggestion-list">
                        {plan.suggestions.map((suggestion, index) => (
                          <li key={`suggestion-${index}`}>
                            <Icon name="sparkles" size={16} />
                            {suggestion}
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                </div>

                <details className="plan-algorithm panel">
                  <summary>
                    <Icon name="info" size={17} />
                    How was this plan built?
                  </summary>
                  <p>{plan.algorithm}</p>
                  <p className="muted">
                    This response explicitly reports <code>optimal: {String(plan.optimal)}</code>.
                    The scheduler is a transparent greedy heuristic, not a proven
                    globally optimal route solver.
                  </p>
                </details>

                <details className="plan-algorithm panel">
                  <summary>
                    <Icon name="book" size={17} />
                    Plain-text summary from the Java model
                  </summary>
                  <pre className="text-summary">{plan.textSummary}</pre>
                </details>
              </>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
