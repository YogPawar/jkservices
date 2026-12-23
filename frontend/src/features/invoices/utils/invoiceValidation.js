const isValidAmount = (value) => {
  if (value === "" || value === null || value === undefined) {
    return false;
  }

  const amount = Number(value);
  return Number.isFinite(amount) && amount >= 0;
};

export const calculateInvoiceSubtotal = (values, selectedWorkItems = []) => {
  const workItemsTotal = selectedWorkItems.reduce(
    (total, item) => total + (Number(item.amount) || 0),
    0,
  );

  const manualItemsTotal = (values.manualItems || []).reduce(
    (total, item) => total + (Number(item.amount) || 0),
    0,
  );

  return Number((workItemsTotal + manualItemsTotal).toFixed(2));
};

export const validateInvoice = (values, selectedWorkItems = []) => {
  const errors = {};

  if (!values.farmerId) {
    errors.farmerId = "Please select a farmer.";
  }

  if (!values.invoiceDate) {
    errors.invoiceDate = "Invoice date is required.";
  }

  if (
    values.invoiceDate &&
    values.dueDate &&
    values.dueDate < values.invoiceDate
  ) {
    errors.dueDate = "Due date cannot be before invoice date.";
  }

  if (
    values.billingPeriodStart &&
    values.billingPeriodEnd &&
    values.billingPeriodStart > values.billingPeriodEnd
  ) {
    errors.billingPeriodEnd = "Billing period end cannot be before its start.";
  }

  const workItemIds = values.workEntryItemIds || [];

  if (new Set(workItemIds.map(Number)).size !== workItemIds.length) {
    errors.workEntryItemIds = "Duplicate work items are not allowed.";
  }

  const manualItems = values.manualItems || [];

  manualItems.forEach((item, index) => {
    if (!item.description?.trim()) {
      errors[`manualItems.${index}.description`] = "Description is required.";
    }

    const quantity = Number(item.quantity);

    if (item.quantity === "" || !Number.isFinite(quantity) || quantity <= 0) {
      errors[`manualItems.${index}.quantity`] =
        "Quantity must be greater than zero.";
    }

    if (!isValidAmount(item.amount)) {
      errors[`manualItems.${index}.amount`] =
        "Enter a valid non-negative amount.";
    }
  });

  if (workItemIds.length === 0 && manualItems.length === 0) {
    errors.items =
      "Select at least one work item or add a manual invoice item.";
  }

  const discount = Number(values.discountAmount || 0);
  const adjustment = Number(values.adjustmentAmount || 0);
  const tax = Number(values.taxAmount || 0);

  if (!isValidAmount(values.discountAmount ?? 0)) {
    errors.discountAmount = "Discount must be a non-negative amount.";
  }

  if (!isValidAmount(values.adjustmentAmount ?? 0)) {
    errors.adjustmentAmount = "Adjustment must be a non-negative amount.";
  }

  if (!isValidAmount(values.taxAmount ?? 0)) {
    errors.taxAmount = "Tax must be a non-negative amount.";
  }

  const subtotal = calculateInvoiceSubtotal(values, selectedWorkItems);

  if (Number.isFinite(discount) && discount > subtotal) {
    errors.discountAmount = "Discount cannot exceed the invoice subtotal.";
  }

  const total = subtotal - discount + adjustment + tax;

  if (total < 0) {
    errors.totalAmount = "Invoice total cannot be negative.";
  }

  return errors;
};

export default validateInvoice;
