export const INVOICE_STATUS = {
  DRAFT: "DRAFT",
  ISSUED: "ISSUED",
  PARTIALLY_PAID: "PARTIALLY_PAID",
  PAID: "PAID",
  OVERDUE: "OVERDUE",
  CANCELLED: "CANCELLED",
};

export const INVOICE_STATUS_OPTIONS = [
  { value: INVOICE_STATUS.DRAFT, label: "Draft" },
  { value: INVOICE_STATUS.ISSUED, label: "Issued" },
  { value: INVOICE_STATUS.PARTIALLY_PAID, label: "Partially Paid" },
  { value: INVOICE_STATUS.PAID, label: "Paid" },
  { value: INVOICE_STATUS.OVERDUE, label: "Overdue" },
  { value: INVOICE_STATUS.CANCELLED, label: "Cancelled" },
];

export const INVOICE_STATUS_LABELS = {
  [INVOICE_STATUS.DRAFT]: "Draft",
  [INVOICE_STATUS.ISSUED]: "Issued",
  [INVOICE_STATUS.PARTIALLY_PAID]: "Partially Paid",
  [INVOICE_STATUS.PAID]: "Paid",
  [INVOICE_STATUS.OVERDUE]: "Overdue",
  [INVOICE_STATUS.CANCELLED]: "Cancelled",
};

export const INVOICE_STATUS_COLORS = {
  [INVOICE_STATUS.DRAFT]: "default",
  [INVOICE_STATUS.ISSUED]: "info",
  [INVOICE_STATUS.PARTIALLY_PAID]: "warning",
  [INVOICE_STATUS.PAID]: "success",
  [INVOICE_STATUS.OVERDUE]: "error",
  [INVOICE_STATUS.CANCELLED]: "default",
};

export const INVOICE_SORT_OPTIONS = [
  { value: "DATE_DESC", label: "Newest First" },
  { value: "DATE_ASC", label: "Oldest First" },
  { value: "AMOUNT_DESC", label: "Amount: High to Low" },
  { value: "AMOUNT_ASC", label: "Amount: Low to High" },
];

export const DEFAULT_INVOICE_SORT = "DATE_DESC";

export const DEFAULT_INVOICE_PAGE = 0;

export const DEFAULT_INVOICE_PAGE_SIZE = 10;

export const INVOICE_PAGE_SIZE_OPTIONS = [10, 25, 50, 100];

export const DEFAULT_INVOICE_FILTERS = {
  search: "",
  status: "",
  fromDate: null,
  toDate: null,
  minAmount: "",
  maxAmount: "",
  sortBy: DEFAULT_INVOICE_SORT,
};

export const DEFAULT_INVOICE_FORM_VALUES = {
  farmerId: "",
  invoiceDate: new Date().toISOString().slice(0, 10),
  dueDate: "",
  billingPeriodStart: "",
  billingPeriodEnd: "",
  workEntryItemIds: [],
  manualItems: [],
  discountAmount: 0,
  adjustmentAmount: 0,
  taxLabel: "",
  taxAmount: 0,
  notes: "",
  terms: "",
};
