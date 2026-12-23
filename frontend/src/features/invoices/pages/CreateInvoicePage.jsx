import { useState, useCallback, useEffect } from "react";
import { useNavigate } from "react-router-dom";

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
import useCreateInvoice from "../hooks/useCreateInvoice";

const CreateInvoicePage = () => {
  const navigate = useNavigate();

  const { activeBusinessId, isInitializing, activeBusiness } = useAuth();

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

  // Invoice creation hook.
  const {
    createInvoice,
    loading,
    error: apiError,
  } = useCreateInvoice(businessId);

  // Load uninvoiced work items whenever the selected farmer changes.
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
              "Unable to load uninvoiced work items.",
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

  const handleSubmit = useCallback(
    async (request, action) => {
      setSubmitError("");

      if (!businessId) {
        setSubmitError(
          "Please select an active business before creating an invoice.",
        );
        return;
      }

      if (action === "ISSUE") {
        setSubmitError(
          "Invoice issuing is not available yet. You can save this invoice as a draft.",
        );
        return;
      }

      try {
        const createdInvoice = await createInvoice(request);

        if (!createdInvoice?.id) {
          throw new Error(
            "Invoice was created, but the response did not contain an invoice ID.",
          );
        }

        navigate(`/invoices/${createdInvoice.id}`, {
          replace: true,
          state: {
            successMessage: "Invoice draft created successfully.",
          },
        });
      } catch (error) {
        setSubmitError(
          error?.response?.data?.detail ||
            error?.response?.data?.message ||
            error?.message ||
            "Unable to create invoice.",
        );
      }
    },
    [businessId, createInvoice, navigate],
  );

  const handleBack = () => {
    navigate("/invoices");
  };

  const handleRetryWorkItems = () => {
    setWorkItemsRetry((previous) => previous + 1);
  };

  if (isInitializing) {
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
          No active business is selected. Select a business before creating an
          invoice.
        </Alert>

        <Button
          variant="outlined"
          startIcon={<ArrowBackIcon />}
          onClick={handleBack}
        >
          Back to Invoices
        </Button>
      </Container>
    );
  }

  return (
    <Container maxWidth="xl" sx={{ py: 3 }}>
      <Box mb={3}>
        <Breadcrumbs sx={{ mb: 2 }}>
          <Link
            component="button"
            underline="hover"
            color="inherit"
            onClick={handleBack}
            sx={{ cursor: "pointer" }}
          >
            Invoices
          </Link>

          <Typography color="text.primary">Create Invoice</Typography>
        </Breadcrumbs>

        <Box
          display="flex"
          justifyContent="space-between"
          alignItems={{ xs: "flex-start", sm: "center" }}
          flexDirection={{ xs: "column", sm: "row" }}
          gap={2}
        >
          <Box>
            <Typography variant="h4" fontWeight={700}>
              Create Invoice
            </Typography>

            <Typography variant="body2" color="text.secondary" mt={0.5}>
              Select a farmer's work items and create a new invoice draft.
            </Typography>

            {activeBusiness?.businessName && (
              <Typography
                variant="body2"
                color="primary"
                fontWeight={600}
                mt={1}
              >
                Business: {activeBusiness.businessName}
              </Typography>
            )}
          </Box>

          <Button
            variant="outlined"
            startIcon={<ArrowBackIcon />}
            onClick={handleBack}
          >
            Back to Invoices
          </Button>
        </Box>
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

      {(submitError || apiError) && (
        <Alert severity="error" sx={{ mb: 3 }}>
          {submitError ||
            (typeof apiError === "string"
              ? apiError
              : apiError?.message || "Unable to create invoice.")}
        </Alert>
      )}

      <InvoiceForm
        onSubmit={handleSubmit}
        onFarmerChange={handleFarmerChange}
        loading={loading || farmersLoading}
        farmers={farmers}
        farmersLoading={farmersLoading}
        availableWorkItems={availableWorkItems}
        workItemsLoading={workItemsLoading}
      />
    </Container>
  );
};

export default CreateInvoicePage;
