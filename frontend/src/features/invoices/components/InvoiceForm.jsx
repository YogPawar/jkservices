import { useMemo, useState } from "react";

import {
  Alert,
  Box,
  Button,
  Grid,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";

import SaveOutlinedIcon from "@mui/icons-material/SaveOutlined";
import ReceiptLongOutlinedIcon from "@mui/icons-material/ReceiptLongOutlined";
import WorkOutlineOutlinedIcon from "@mui/icons-material/WorkOutlineOutlined";
import PlaylistAddOutlinedIcon from "@mui/icons-material/PlaylistAddOutlined";
import TuneOutlinedIcon from "@mui/icons-material/TuneOutlined";
import CalculateOutlinedIcon from "@mui/icons-material/CalculateOutlined";

import InvoiceFarmerSelector from "./InvoiceFarmerSelector";
import InvoiceWorkItemSelector from "./InvoiceWorkItemSelector";
import ManualInvoiceItemsTable from "./ManualInvoiceItemsTable";
import InvoiceTotals from "./InvoiceTotals";

import { DEFAULT_INVOICE_FORM_VALUES } from "../constants/invoiceConstants";

import {
  validateInvoice,
  calculateInvoiceSubtotal,
} from "../utils/invoiceValidation";

const SECTION_SX = {
  p: { xs: 2, md: 3 },
  borderRadius: 3,
  borderColor: "divider",
  backgroundColor: "#FFFFFF",
};

const SECTION_HEADER_SX = {
  display: "flex",
  alignItems: "center",
  gap: 1.5,
  mb: 2.5,
};

const SECTION_ICON_SX = {
  width: 40,
  height: 40,
  borderRadius: 2,
  display: "flex",
  alignItems: "center",
  justifyContent: "center",
  backgroundColor: "#EAF2ED",
  color: "#286044",
};

const InvoiceForm = ({
  initialValues = DEFAULT_INVOICE_FORM_VALUES,
  initialSelectedWorkItems = [],
  onSubmit,
  onFarmerChange,
  loading = false,
  farmers = [],
  farmersLoading = false,
  availableWorkItems = [],
  workItemsLoading = false,
  currencyCode = "INR",
}) => {
  const [formValues, setFormValues] = useState(() => ({
    ...DEFAULT_INVOICE_FORM_VALUES,
    ...initialValues,
    workEntryItemIds: [...(initialValues.workEntryItemIds ?? [])],
    manualItems: [...(initialValues.manualItems ?? [])],
  }));

  // Restore existing work items when editing a draft invoice.
  const [selectedWorkItems, setSelectedWorkItems] = useState(() => {
    return Array.isArray(initialSelectedWorkItems)
      ? initialSelectedWorkItems.filter((item) => item && item.id != null)
      : [];
  });

  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState("");

  const updateField = (field, value) => {
    setFormValues((previous) => ({
      ...previous,
      [field]: value,
    }));

    setErrors((previous) => ({
      ...previous,
      [field]: undefined,
    }));

    setSubmitError("");
  };

  const handleFarmerChange = (farmerId) => {
    setFormValues((previous) => ({
      ...previous,
      farmerId,
      workEntryItemIds: [],
    }));

    setSelectedWorkItems([]);

    setErrors((previous) => ({
      ...previous,
      farmerId: undefined,
      items: undefined,
      workEntryItemIds: undefined,
    }));

    setSubmitError("");
    onFarmerChange?.(farmerId);
  };

  const handleWorkItemsChange = (items) => {
    const safeItems = Array.isArray(items)
      ? items.filter((item) => item && item.id != null)
      : [];

    setSelectedWorkItems(safeItems);

    updateField(
      "workEntryItemIds",
      safeItems.map((item) => Number(item.id)),
    );
  };

  const handleManualItemsChange = (items) => {
    updateField("manualItems", items);
  };

  const subtotal = useMemo(
    () => calculateInvoiceSubtotal(formValues, selectedWorkItems),
    [formValues, selectedWorkItems],
  );

  const totals = useMemo(() => {
    const discount = Number(formValues.discountAmount ?? 0);
    const adjustment = Number(formValues.adjustmentAmount ?? 0);
    const tax = Number(formValues.taxAmount ?? 0);

    return {
      subtotal,
      discount,
      adjustment,
      tax,
      total: Number((subtotal - discount + adjustment + tax).toFixed(2)),
    };
  }, [subtotal, formValues]);

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (loading) return;

    const validationErrors = validateInvoice(
      {
        ...formValues,
        workEntryItemIds: formValues.workEntryItemIds,
      },
      selectedWorkItems,
    );

    setErrors(validationErrors);

    if (Object.keys(validationErrors).length > 0) return;

    if (typeof onSubmit !== "function") {
      setSubmitError("Invoice submission is not configured.");
      return;
    }

    setSubmitError("");

    const request = {
      farmerId: Number(formValues.farmerId),
      invoiceDate: formValues.invoiceDate,
      dueDate: formValues.dueDate || null,
      billingPeriodStart: formValues.billingPeriodStart || null,
      billingPeriodEnd: formValues.billingPeriodEnd || null,

      workEntryItemIds: selectedWorkItems.map((item) => Number(item.id)),

      manualItems: formValues.manualItems.map((item) => ({
        description: item.description.trim(),
        quantity: Number(item.quantity),
        amount: Number(item.amount),
        workDate: item.workDate || null,
        location: item.location?.trim() || null,
      })),

      discountAmount: Number(formValues.discountAmount ?? 0),
      adjustmentAmount: Number(formValues.adjustmentAmount ?? 0),
      taxLabel: formValues.taxLabel?.trim() || null,
      taxAmount: Number(formValues.taxAmount ?? 0),
      notes: formValues.notes?.trim() || null,
      terms: formValues.terms?.trim() || null,
    };

    try {
      await onSubmit(request, "DRAFT");
    } catch (error) {
      setSubmitError(
        error?.response?.data?.detail ||
          error?.response?.data?.message ||
          error?.message ||
          "Unable to save invoice.",
      );
    }
  };

  const SectionHeader = ({ icon, title, subtitle }) => (
    <Box sx={SECTION_HEADER_SX}>
      <Box sx={SECTION_ICON_SX}>{icon}</Box>
      <Box>
        <Typography variant="h6" fontWeight={700} color="#26352C">
          {title}
        </Typography>

        {subtitle && (
          <Typography variant="body2" color="text.secondary">
            {subtitle}
          </Typography>
        )}
      </Box>
    </Box>
  );

  return (
    <Box component="form" noValidate onSubmit={handleSubmit}>
      <Stack spacing={3}>
        {submitError && (
          <Alert severity="error" sx={{ borderRadius: 2 }}>
            {submitError}
          </Alert>
        )}

        {/* Invoice Information */}
        <Paper variant="outlined" sx={SECTION_SX}>
          <SectionHeader
            icon={<ReceiptLongOutlinedIcon />}
            title="Invoice Information"
            subtitle="Choose the farmer and enter invoice dates."
          />

          <Grid container spacing={2.5}>
            <Grid size={{ xs: 12, md: 6 }}>
              <InvoiceFarmerSelector
                farmers={farmers}
                value={formValues.farmerId}
                onChange={handleFarmerChange}
                loading={farmersLoading}
                disabled={loading}
                error={Boolean(errors.farmerId)}
                helperText={errors.farmerId}
              />
            </Grid>

            <Grid size={{ xs: 12, md: 6 }}>
              <TextField
                fullWidth
                required
                type="date"
                label="Invoice Date"
                value={formValues.invoiceDate}
                onChange={(event) =>
                  updateField("invoiceDate", event.target.value)
                }
                error={Boolean(errors.invoiceDate)}
                helperText={errors.invoiceDate}
                disabled={loading}
                slotProps={{
                  inputLabel: { shrink: true },
                }}
              />
            </Grid>

            <Grid size={{ xs: 12, md: 4 }}>
              <TextField
                fullWidth
                type="date"
                label="Due Date"
                value={formValues.dueDate}
                onChange={(event) => updateField("dueDate", event.target.value)}
                error={Boolean(errors.dueDate)}
                helperText={errors.dueDate}
                disabled={loading}
                slotProps={{
                  inputLabel: { shrink: true },
                }}
              />
            </Grid>

            <Grid size={{ xs: 12, md: 4 }}>
              <TextField
                fullWidth
                type="date"
                label="Billing Period Start"
                value={formValues.billingPeriodStart}
                onChange={(event) =>
                  updateField("billingPeriodStart", event.target.value)
                }
                error={Boolean(errors.billingPeriodStart)}
                helperText={errors.billingPeriodStart}
                disabled={loading}
                slotProps={{
                  inputLabel: { shrink: true },
                }}
              />
            </Grid>

            <Grid size={{ xs: 12, md: 4 }}>
              <TextField
                fullWidth
                type="date"
                label="Billing Period End"
                value={formValues.billingPeriodEnd}
                onChange={(event) =>
                  updateField("billingPeriodEnd", event.target.value)
                }
                error={Boolean(errors.billingPeriodEnd)}
                helperText={errors.billingPeriodEnd}
                disabled={loading}
                slotProps={{
                  inputLabel: { shrink: true },
                }}
              />
            </Grid>
          </Grid>
        </Paper>

        {/* Work Items */}
        <Paper variant="outlined" sx={SECTION_SX}>
          <SectionHeader
            icon={<WorkOutlineOutlinedIcon />}
            title="Select Work Items"
            subtitle="Choose uninvoiced work completed for this farmer."
          />

          <InvoiceWorkItemSelector
            farmerId={formValues.farmerId}
            workItems={availableWorkItems}
            selectedItems={selectedWorkItems}
            onChange={handleWorkItemsChange}
            loading={workItemsLoading}
            disabled={!formValues.farmerId || loading}
            currencyCode={currencyCode}
          />

          {!formValues.farmerId && (
            <Alert severity="info" sx={{ mt: 2, borderRadius: 2 }}>
              Select a farmer above to view their available work items.
            </Alert>
          )}

          {errors.items && (
            <Alert severity="error" sx={{ mt: 2, borderRadius: 2 }}>
              {errors.items}
            </Alert>
          )}

          {errors.workEntryItemIds && (
            <Alert severity="error" sx={{ mt: 2, borderRadius: 2 }}>
              {errors.workEntryItemIds}
            </Alert>
          )}
        </Paper>

        {/* Manual Items */}
        <Paper variant="outlined" sx={SECTION_SX}>
          <SectionHeader
            icon={<PlaylistAddOutlinedIcon />}
            title="Additional Invoice Items"
            subtitle="Add any extra charges or services not linked to work entries."
          />

          <ManualInvoiceItemsTable
            items={formValues.manualItems}
            onChange={handleManualItemsChange}
            errors={errors}
            disabled={loading}
          />
        </Paper>

        {/* Adjustments */}
        <Paper variant="outlined" sx={SECTION_SX}>
          <SectionHeader
            icon={<TuneOutlinedIcon />}
            title="Invoice Adjustments"
            subtitle="Apply discounts, adjustments, and taxes where applicable."
          />

          <Grid container spacing={2.5}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField
                fullWidth
                type="number"
                label="Discount Amount"
                value={formValues.discountAmount}
                onChange={(event) =>
                  updateField("discountAmount", event.target.value)
                }
                error={Boolean(errors.discountAmount)}
                helperText={errors.discountAmount}
                disabled={loading}
                inputProps={{ min: 0, step: "0.01" }}
              />
            </Grid>

            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField
                fullWidth
                type="number"
                label="Adjustment Amount"
                value={formValues.adjustmentAmount}
                onChange={(event) =>
                  updateField("adjustmentAmount", event.target.value)
                }
                error={Boolean(errors.adjustmentAmount)}
                helperText={errors.adjustmentAmount}
                disabled={loading}
                inputProps={{ step: "0.01" }}
              />
            </Grid>

            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField
                fullWidth
                label="Tax Label"
                placeholder="e.g. GST"
                value={formValues.taxLabel}
                onChange={(event) =>
                  updateField("taxLabel", event.target.value)
                }
                disabled={loading}
              />
            </Grid>

            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField
                fullWidth
                type="number"
                label="Tax Amount"
                value={formValues.taxAmount}
                onChange={(event) =>
                  updateField("taxAmount", event.target.value)
                }
                error={Boolean(errors.taxAmount)}
                helperText={errors.taxAmount}
                disabled={loading}
                inputProps={{ min: 0, step: "0.01" }}
              />
            </Grid>
          </Grid>
        </Paper>

        {/* Notes and Terms */}
        <Paper variant="outlined" sx={SECTION_SX}>
          <Typography variant="h6" fontWeight={700} mb={0.5} color="#26352C">
            Notes and Payment Terms
          </Typography>

          <Typography variant="body2" color="text.secondary" mb={2.5}>
            Add optional information to appear on the invoice.
          </Typography>

          <Stack spacing={2.5}>
            <TextField
              fullWidth
              multiline
              minRows={2}
              label="Notes"
              placeholder="Add any additional notes..."
              value={formValues.notes}
              onChange={(event) => updateField("notes", event.target.value)}
              disabled={loading}
            />

            <TextField
              fullWidth
              multiline
              minRows={2}
              label="Payment Terms"
              placeholder="e.g. Payment due within 15 days"
              value={formValues.terms}
              onChange={(event) => updateField("terms", event.target.value)}
              disabled={loading}
            />
          </Stack>
        </Paper>

        {/* Invoice Summary */}
        <Paper
          variant="outlined"
          sx={{
            ...SECTION_SX,
            backgroundColor: "#F5F8F5",
            borderColor: "#C8D9CE",
          }}
        >
          <SectionHeader
            icon={<CalculateOutlinedIcon />}
            title="Invoice Summary"
            subtitle="Review the calculated invoice amount before saving."
          />

          <InvoiceTotals
            subtotal={totals.subtotal}
            discountAmount={totals.discount}
            adjustmentAmount={totals.adjustment}
            taxLabel={formValues.taxLabel}
            taxAmount={totals.tax}
            totalAmount={totals.total}
            currencyCode={currencyCode}
          />
        </Paper>

        {/* Actions */}
        <Paper
          variant="outlined"
          sx={{
            p: 2,
            borderRadius: 3,
            position: "sticky",
            bottom: 12,
            zIndex: 2,
            backgroundColor: "rgba(255,255,255,0.96)",
            backdropFilter: "blur(8px)",
            borderColor: "#D5DED8",
          }}
        >
          <Stack
            direction={{ xs: "column", sm: "row" }}
            alignItems={{ xs: "stretch", sm: "center" }}
            justifyContent="space-between"
            spacing={2}
          >
            <Box>
              <Typography variant="body2" color="text.secondary">
                Invoice Total
              </Typography>

              <Typography variant="h5" fontWeight={800} color="#286044">
                {new Intl.NumberFormat("en-IN", {
                  style: "currency",
                  currency: currencyCode,
                  maximumFractionDigits: 2,
                }).format(totals.total)}
              </Typography>
            </Box>

            <Button
              type="submit"
              variant="contained"
              size="large"
              disabled={loading}
              startIcon={<SaveOutlinedIcon />}
              sx={{
                px: 4,
                py: 1.4,
                borderRadius: 2,
                fontWeight: 700,
                backgroundColor: "#286044",
                "&:hover": {
                  backgroundColor: "#1E4934",
                },
              }}
            >
              {loading ? "Saving Invoice..." : "Save as Draft"}
            </Button>
          </Stack>
        </Paper>
      </Stack>
    </Box>
  );
};

export default InvoiceForm;
