const DEFAULT_CURRENCY = "INR";

/**
 * Format a monetary amount.
 *
 * @param {number|string|null|undefined} amount
 * @param {string} currencyCode
 * @returns {string}
 */
export const formatCurrency = (amount, currencyCode = DEFAULT_CURRENCY) => {
  const numericAmount = Number(amount ?? 0);

  if (!Number.isFinite(numericAmount)) {
    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: currencyCode,
    }).format(0);
  }

  try {
    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: currencyCode || DEFAULT_CURRENCY,
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(numericAmount);
  } catch {
    return numericAmount.toFixed(2);
  }
};

/**
 * Format a date as DD MMM YYYY.
 *
 * Accepts ISO date strings such as 2026-12-20.
 *
 * @param {string|null|undefined} date
 * @returns {string}
 */
export const formatDate = (date) => {
  if (!date) {
    return "-";
  }

  const parsedDate = new Date(`${date}`.slice(0, 10) + "T00:00:00");

  if (Number.isNaN(parsedDate.getTime())) {
    return "-";
  }

  return new Intl.DateTimeFormat("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  }).format(parsedDate);
};

/**
 * Format a date and time.
 *
 * @param {string|null|undefined} dateTime
 * @returns {string}
 */
export const formatDateTime = (dateTime) => {
  if (!dateTime) {
    return "-";
  }

  const parsedDate = new Date(dateTime);

  if (Number.isNaN(parsedDate.getTime())) {
    return "-";
  }

  return new Intl.DateTimeFormat("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(parsedDate);
};

/**
 * Format a numeric quantity without unnecessary trailing zeroes.
 *
 * @param {number|string|null|undefined} quantity
 * @returns {string}
 */
export const formatQuantity = (quantity) => {
  const numericQuantity = Number(quantity);

  if (!Number.isFinite(numericQuantity)) {
    return "0";
  }

  return new Intl.NumberFormat("en-IN", {
    maximumFractionDigits: 3,
  }).format(numericQuantity);
};

/**
 * Return a safe display value for an invoice number.
 *
 * @param {string|null|undefined} invoiceNumber
 * @returns {string}
 */
export const formatInvoiceNumber = (invoiceNumber) => {
  return invoiceNumber?.trim() || "-";
};

/**
 * Convert a value to a non-negative numeric amount.
 *
 * @param {number|string|null|undefined} amount
 * @returns {number}
 */
export const toAmount = (amount) => {
  const numericAmount = Number(amount ?? 0);

  return Number.isFinite(numericAmount) ? numericAmount : 0;
};
