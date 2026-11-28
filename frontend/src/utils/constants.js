/**
 * Display-only constants. These labels never make business decisions; the Java
 * backend still validates every category, priority and status.
 */

// Change this single value if your campus uses another currency symbol.
export const CURRENCY_SYMBOL = 'RM';

export const CATEGORIES = [
  {
    value: 'PRINTING',
    label: 'Printing',
    icon: 'printer',
    blurb: 'Assignments, notes and posters',
  },
  {
    value: 'LAUNDRY',
    label: 'Laundry',
    icon: 'shirt',
    blurb: 'Wash, dry and iron',
  },
  {
    value: 'PARCEL',
    label: 'Parcels',
    icon: 'package',
    blurb: 'Collect and send packages',
  },
  {
    value: 'ESSENTIALS',
    label: 'Essentials',
    icon: 'bag',
    blurb: 'Notebooks, snacks and supplies',
  },
  {
    value: 'DELIVERY',
    label: 'Delivery',
    icon: 'truck',
    blurb: 'Pickup and drop-off runs',
  },
  {
    value: 'OTHER',
    label: 'Other',
    icon: 'grid',
    blurb: 'Everything else on campus',
  },
];

export const CATEGORY_BY_VALUE = Object.fromEntries(
  CATEGORIES.map((category) => [category.value, category]),
);

export const PRIORITIES = [
  { value: 'LOW', label: 'Low', tone: 'slate' },
  { value: 'MEDIUM', label: 'Medium', tone: 'blue' },
  { value: 'HIGH', label: 'High', tone: 'amber' },
  { value: 'URGENT', label: 'Urgent', tone: 'red' },
];

export const CAMPUS_LOCATIONS = [
  'Library',
  'Block A',
  'Block B',
  'Block C',
  'Student Center',
  'Hostel',
  'Main Gate',
  'Sports Complex',
  'Cafeteria',
];

export const BOOKING_STATUS_META = {
  PENDING: { label: 'Pending', tone: 'amber' },
  ACCEPTED: { label: 'Accepted', tone: 'blue' },
  IN_PROGRESS: { label: 'In progress', tone: 'indigo' },
  READY_FOR_COLLECTION: { label: 'Ready for collection', tone: 'teal' },
  COMPLETED: { label: 'Completed', tone: 'green' },
  REJECTED: { label: 'Rejected', tone: 'red' },
  CANCELLED: { label: 'Cancelled', tone: 'slate' },
};

export const ACTIVE_BOOKING_STATUSES = [
  'PENDING',
  'ACCEPTED',
  'IN_PROGRESS',
  'READY_FOR_COLLECTION',
];

export const STOP_STATUS_META = {
  ON_TIME: { label: 'On time', tone: 'green' },
  LATE: { label: 'Late', tone: 'amber' },
  OUTSIDE_OPENING_HOURS: { label: 'Outside opening hours', tone: 'red' },
};

export const FEASIBILITY_META = {
  FEASIBLE: { label: 'Feasible', tone: 'green' },
  TIGHT: { label: 'Tight', tone: 'amber' },
  INFEASIBLE: { label: 'Infeasible', tone: 'red' },
};

export const BOOKING_ACTION_LABELS = {
  ACCEPTED: 'Accept request',
  REJECTED: 'Reject',
  IN_PROGRESS: 'Start work',
  READY_FOR_COLLECTION: 'Mark ready',
  COMPLETED: 'Complete',
  CANCELLED: 'Cancel booking',
};

export const ROLE_LABELS = {
  STUDENT: 'Student',
  VENDOR: 'Vendor',
  ADMIN: 'Admin',
};
