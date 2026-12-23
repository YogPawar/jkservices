import { useState, useCallback, useEffect, useMemo } from "react";
import { useNavigate, useParams } from "react-router-dom";

import {
  Alert,
  Box,
  Breadcrumbs,
  Button,
  CircularProgress,
  Container,
  Link,
  Typography,
} from "@mui/material";

import ArrowBackIcon from "@mui/icons-material/ArrowBack";

import { useAuth } from "../../auth/context/AuthContext";
import useFarmers from "../../farmers/hooks/useFarmers";

import invoiceApi from "../api/invoiceApi";
import InvoiceForm from "../components/InvoiceForm";
import useInvoiceDetails from "../hooks/useInvoiceDetails";

const EditDraftInvoicePage = () => {
  const navigate = useNavigate();
  const { invoiceId } = useParams();

  const { activeBusinessId, activeBusiness, isInitializing } = useAuth();

  const [saving, setSaving] = useState(false);
  const [submitError, setSubmitError] = useState("");

  const [selectedFarmerId, setSelectedFarmerId] = useState(null);
  const [availableWorkItems, setAvailableWorkItems] = useState([]);
  const [workItemsLoading, setWorkItemsLoading] = useState(false);
  const [workItemsError, setWorkItemsError] = useState("");
  const [workItemsRetry, setWorkItemsRetry] = useState(0);

  const validBusinessId =
    activeBusinessId !== null &&
    activeBusinessId !== undefined &&
    Number.isInteger(Number(activeBusinessId)) &&
    Number(activeBusinessId) > 0;

  const businessId = validBusinessId ? Number(activeBusinessId) : null;

  // Load farmers belonging to the active business.
  const {
    farmers = [],
    isLoading: farmersLoading,
    error: farmerError,
    loadFarmers,
  } = useFarmers(businessId);

  // Load invoice details.
  const loadInvoice = useCallback(
    (id) => {
      if (!businessId) {
        throw new Error("Please select a business.");
      }

      return invoiceApi.getInvoiceDetails(businessId, id);
    },
    [businessId],
  );

  const {
    invoice,
    loading: invoiceLoading,
    error: invoiceError,
  } = useInvoiceDetails(loadInvoice, invoiceId);

  // Initialize selected farmer from the existing invoice.
  useEffect(() => {
    if (invoice?.customerId != null) {
      setSelectedFarmerId(invoice.customerId);
    }
  }, [invoice?.customerId]);

  // Load available work items whenever the selected farmer changes.
  useEffect(() => {
    let cancelled = false;

    const loadWorkItems = async () => {
      if (!businessId || !selectedFarmerId) {
        setAvailableWorkItems([]);
        setWorkItemsError("");
        setWorkItemsLoading(false);
        return;
      }

      setAvailableWorkItems([]);
      setWorkItemsError("");
      setWorkItemsLoading(true);

      try {
        const items = await invoiceApi.getAvailableWorkItems(
          businessId,
          Number(selectedFarmerId),
        );

        if (!cancelled) {
          setAvailableWorkItems(items);
        }
      } catch (error) {
        if (!cancelled) {
          setAvailableWorkItems([]);

          setWorkItemsError(
            error?.response?.data?.detail ||
              error?.response?.data?.message ||
              error?.message ||
              "Unable to load available work items.",
          );
        }
      } finally {
        if (!cancelled) {
          setWorkItemsLoading(false);
        }
      }
    };

    loadWorkItems();

    return () => {
      cancelled = true;
    };
  }, [businessId, selectedFarmerId, workItemsRetry]);

  const handleFarmerChange = useCallback((farmerId) => {
    setSelectedFarmerId(farmerId || null);
    setAvailableWorkItems([]);
    setWorkItemsError("");
  }, []);

  const handleRetryWorkItems = useCallback(() => {
    setWorkItemsRetry((previous) => previous + 1);
  }, []);

  const handleBack = useCallback(() => {
    navigate(`/invoices/${invoiceId}`);
  }, [navigate, invoiceId]);

  // Preserve existing work items from the invoice.
  const existingWorkItems = useMemo(() => {
    return (invoice?.items ?? [])
      .filter((item) => item.workEntryItemId != null)
      .map((item) => ({
        id: item.workEntryItemId,
        invoiceItemId: item.id,
        description: item.description,
        workDate: item.workDate,
        location: item.location,
        quantity: item.quantity,
        amount: item.amount,
      }));
  }, [invoice]);

  // Preserve existing manual invoice items.
  const existingManualItems = useMemo(() => {
    return (invoice?.items ?? [])
      .filter((item) => item.workEntryItemId == null)
      .map((item) => ({
        description: item.description ?? "",
        quantity: item.quantity ?? 1,
        amount: item.amount ?? 0,
        workDate: item.workDate ?? "",
        location: item.location ?? "",
      }));
  }, [invoice]);

  // Initialize the invoice form with existing values.
  const initialValues = useMemo(() => {
    if (!invoice) {
      return {};
    }

    return {
      farmerId: invoice.customerId ?? "",
      invoiceDate: invoice.invoiceDate ?? "",
      dueDate: invoice.dueDate ?? "",
      billingPeriodStart: invoice.billingPeriodStart ?? "",
      billingPeriodEnd: invoice.billingPeriodEnd ?? "",

      workEntryItemIds: existingWorkItems.map((item) => item.id),

      manualItems: existingManualItems,

      discountAmount: invoice.discountAmount ?? 0,
      adjustmentAmount: invoice.adjustmentAmount ?? 0,
      taxLabel: invoice.taxLabel ?? "",
      taxAmount: invoice.taxAmount ?? 0,
      notes: invoice.notes ?? "",
      terms: invoice.terms ?? "",
    };
  }, [invoice, existingWorkItems, existingManualItems]);

  // Update existing draft invoice.
  const handleSubmit = useCallback(
    async (request) => {
      if (!businessId) {
        setSubmitError("Please select an active business.");
        return;
      }

      try {
        setSaving(true);
        setSubmitError("");

        const updatedInvoice = await invoiceApi.updateInvoice(
          businessId,
          invoiceId,
          request,
        );

        navigate(`/invoices/${invoiceId}`, {
          replace: true,
          state: {
            successMessage: "Invoice draft updated successfully.",
          },
        });

        return updatedInvoice;
      } catch (error) {
        setSubmitError(
          error?.response?.data?.detail ||
            error?.response?.data?.message ||
            error?.message ||
            "Unable to update the invoice. Please try again.",
        );
      } finally {
        setSaving(false);
      }
    },
    [businessId, invoiceId, navigate],
  );

  // Wait for authentication and invoice details.
  if (isInitializing || invoiceLoading) {
    return (
      <Container maxWidth="xl" sx={{ py: 8 }}>
        <Box display="flex" justifyContent="center">
          <CircularProgress />
        </Box>
      </Container>
    );
  }

  if (!validBusinessId) {
    return (
      <Container maxWidth="xl" sx={{ py: 3 }}>
        <Alert severity="warning" sx={{ mb: 2 }}>
          No active business is selected. Select a business before editing an
          invoice.
        </Alert>

        <Button
          variant="outlined"
          startIcon={<ArrowBackIcon />}
          onClick={() => navigate("/invoices")}
        >
          Back to Invoices
        </Button>
      </Container>
    );
  }

  if (invoiceError) {
    return (
      <Container maxWidth="xl" sx={{ py: 3 }}>
        <Alert severity="error" sx={{ mb: 2 }}>
          {typeof invoiceError === "string"
            ? invoiceError
            : invoiceError.message || "Unable to load invoice."}
        </Alert>

        <Button
          variant="outlined"
          startIcon={<ArrowBackIcon />}
          onClick={() => navigate("/invoices")}
        >
          Back to Invoices
        </Button>
      </Container>
    );
  }

  if (!invoice) {
    return (
      <Container maxWidth="xl" sx={{ py: 3 }}>
        <Alert severity="warning">Invoice not found.</Alert>

        <Button sx={{ mt: 2 }} onClick={() => navigate("/invoices")}>
          Back to Invoices
        </Button>
      </Container>
    );
  }

  if (invoice.status !== "DRAFT") {
    return (
      <Container maxWidth="xl" sx={{ py: 3 }}>
        <Alert severity="warning">Only draft invoices can be edited.</Alert>

        <Button sx={{ mt: 2 }} onClick={handleBack}>
          Back to Invoice
        </Button>
      </Container>
    );
  }

  return (
    <Container maxWidth="xl" sx={{ py: 3 }}>
      <Breadcrumbs sx={{ mb: 2 }}>
        <Link
          component="button"
          underline="hover"
          color="inherit"
          onClick={() => navigate("/invoices")}
        >
          Invoices
        </Link>

        <Link
          component="button"
          underline="hover"
          color="inherit"
          onClick={handleBack}
        >
          {invoice.invoiceNumber}
        </Link>

        <Typography color="text.primary">Edit Draft</Typography>
      </Breadcrumbs>

      <Box
        display="flex"
        justifyContent="space-between"
        alignItems="center"
        mb={3}
        gap={2}
      >
        <Box>
          <Typography variant="h4" fontWeight={700}>
            Edit Draft Invoice
          </Typography>

          <Typography variant="body2" color="text.secondary">
            {invoice.invoiceNumber}
          </Typography>

          {activeBusiness?.businessName && (
            <Typography variant="body2" color="primary" fontWeight={600} mt={1}>
              Business: {activeBusiness.businessName}
            </Typography>
          )}
        </Box>

        <Button
          variant="outlined"
          startIcon={<ArrowBackIcon />}
          onClick={handleBack}
        >
          Back
        </Button>
      </Box>

      {farmerError && (
        <Alert
          severity="error"
          sx={{ mb: 3 }}
          action={
            <Button
              color="inherit"
              size="small"
              onClick={loadFarmers}
              disabled={farmersLoading}
            >
              Retry
            </Button>
          }
        >
          {typeof farmerError === "string"
            ? farmerError
            : farmerError.message || "Unable to load farmers."}
        </Alert>
      )}

      {workItemsError && (
        <Alert
          severity="error"
          sx={{ mb: 3 }}
          action={
            <Button
              color="inherit"
              size="small"
              onClick={handleRetryWorkItems}
              disabled={workItemsLoading}
            >
              Retry
            </Button>
          }
        >
          {workItemsError}
        </Alert>
      )}

      {submitError && (
        <Alert severity="error" sx={{ mb: 3 }}>
          {submitError}
        </Alert>
      )}

      <InvoiceForm
        initialValues={initialValues}
        initialSelectedWorkItems={existingWorkItems}
        onSubmit={handleSubmit}
        onFarmerChange={handleFarmerChange}
        loading={saving || farmersLoading}
        farmers={farmers}
        farmersLoading={farmersLoading}
        availableWorkItems={availableWorkItems}
        workItemsLoading={workItemsLoading}
      />
    </Container>
  );
};

export default EditDraftInvoicePage;
