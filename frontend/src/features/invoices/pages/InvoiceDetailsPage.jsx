import { useCallback, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Container,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  Snackbar,
  TextField,
} from "@mui/material";

import { useAuth } from "../../auth/context/AuthContext";

import invoiceApi from "../api/invoiceApi";
import InvoiceActions from "../components/InvoiceActions";
import InvoiceDetailsHeader from "../components/InvoiceDetailsHeader";
import InvoicePreview from "../components/InvoicePreview";
import useInvoiceDetails from "../hooks/useInvoiceDetails";
import { INVOICE_STATUS } from "../constants/invoiceConstants";

const InvoiceDetailsPage = () => {
  const navigate = useNavigate();
  const { invoiceId } = useParams();

  const { activeBusinessId, activeBusiness } = useAuth();

  // Issue invoice state
  const [issueDialogOpen, setIssueDialogOpen] = useState(false);
  const [issuing, setIssuing] = useState(false);
  const [issueError, setIssueError] = useState("");

  // Cancel invoice state
  const [cancelDialogOpen, setCancelDialogOpen] = useState(false);
  const [cancellationReason, setCancellationReason] = useState("");
  const [cancelling, setCancelling] = useState(false);
  const [cancelError, setCancelError] = useState("");

  const [successMessage, setSuccessMessage] = useState("");

  const loadInvoice = useCallback(
    (id) => {
      if (!activeBusinessId) {
        throw new Error("Please select a business.");
      }

      return invoiceApi.getInvoiceDetails(activeBusinessId, id);
    },
    [activeBusinessId],
  );

  const { invoice, loading, error, fetchInvoice } = useInvoiceDetails(
    loadInvoice,
    invoiceId,
  );

  const handleBack = useCallback(() => {
    navigate("/invoices");
  }, [navigate]);

  const handleEdit = useCallback(() => {
    if (invoice?.id) {
      navigate(`/invoices/${invoice.id}/edit`);
    }
  }, [navigate, invoice]);

  const handlePrint = useCallback(() => {
    window.print();
  }, []);

  const handleRetry = useCallback(() => {
    fetchInvoice();
  }, [fetchInvoice]);

  // ---------------------------------------------------------------------------
  // Issue invoice
  // ---------------------------------------------------------------------------

  const handleOpenIssueDialog = useCallback(() => {
    setIssueError("");
    setIssueDialogOpen(true);
  }, []);

  const handleCloseIssueDialog = useCallback(() => {
    if (issuing) return;

    setIssueDialogOpen(false);
    setIssueError("");
  }, [issuing]);

  const handleIssueInvoice = useCallback(async () => {
    if (invoice?.status !== INVOICE_STATUS.DRAFT) {
      setIssueError("Only draft invoices can be issued.");
      return;
    }

    if (!activeBusinessId || !invoice?.id) {
      setIssueError("Business or invoice information is missing.");
      return;
    }

    try {
      setIssuing(true);
      setIssueError("");

      await invoiceApi.issueInvoice(activeBusinessId, invoice.id);

      setIssueDialogOpen(false);
      setSuccessMessage("Invoice issued successfully.");

      await fetchInvoice();
    } catch (err) {
      setIssueError(
        err.response?.data?.message ||
          err.response?.data?.detail ||
          err.response?.data?.error ||
          err.message ||
          "Unable to issue invoice.",
      );
    } finally {
      setIssuing(false);
    }
  }, [activeBusinessId, invoice, fetchInvoice]);

  // ---------------------------------------------------------------------------
  // Cancel invoice
  // ---------------------------------------------------------------------------

  const handleOpenCancelDialog = useCallback(() => {
    setCancellationReason("");
    setCancelError("");
    setCancelDialogOpen(true);
  }, []);

  const handleCloseCancelDialog = useCallback(() => {
    if (cancelling) return;

    setCancelDialogOpen(false);
    setCancellationReason("");
    setCancelError("");
  }, [cancelling]);

  const handleCancelInvoice = useCallback(async () => {
    if (
      ![INVOICE_STATUS.DRAFT, INVOICE_STATUS.ISSUED].includes(invoice?.status)
    ) {
      setCancelError("Only draft or issued invoices can be cancelled.");
      return;
    }

    if (!activeBusinessId || !invoice?.id) {
      setCancelError("Business or invoice information is missing.");
      return;
    }

    if (cancellationReason.length > 1000) {
      setCancelError("Reason cannot exceed 1000 characters.");
      return;
    }

    try {
      setCancelling(true);
      setCancelError("");

      await invoiceApi.cancelInvoice(
        activeBusinessId,
        invoice.id,
        cancellationReason,
      );

      setCancelDialogOpen(false);
      setCancellationReason("");
      setSuccessMessage("Invoice cancelled successfully.");

      await fetchInvoice();
    } catch (err) {
      setCancelError(
        err.response?.data?.message ||
          err.response?.data?.detail ||
          err.response?.data?.error ||
          err.message ||
          "Unable to cancel invoice.",
      );
    } finally {
      setCancelling(false);
    }
  }, [activeBusinessId, invoice, cancellationReason, fetchInvoice]);

  // ---------------------------------------------------------------------------
  // Loading and error states
  // ---------------------------------------------------------------------------

  if (loading) {
    return (
      <Container maxWidth="xl" sx={{ py: 6 }}>
        <Box display="flex" justifyContent="center">
          <CircularProgress />
        </Box>
      </Container>
    );
  }

  if (error) {
    return (
      <Container maxWidth="xl" sx={{ py: 3 }}>
        <Alert
          severity="error"
          action={
            <Button color="inherit" size="small" onClick={handleRetry}>
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      </Container>
    );
  }

  if (!invoice) {
    return (
      <Container maxWidth="xl" sx={{ py: 3 }}>
        <Alert severity="info">Invoice not found.</Alert>
      </Container>
    );
  }

  return (
    <Container
      maxWidth="xl"
      sx={{
        py: 3,
        "@media print": {
          maxWidth: "100% !important",
          width: "100% !important",
          margin: "0 !important",
          padding: "0 !important",
        },
      }}
    >
      <Box
        className="invoice-details-header"
        sx={{
          "@media print": {
            display: "none",
          },
        }}
      >
        <InvoiceDetailsHeader invoice={invoice} />
      </Box>

      <InvoiceActions
        invoice={invoice}
        onBack={handleBack}
        onEdit={handleEdit}
        onPrint={handlePrint}
        onIssue={handleOpenIssueDialog}
        onCancel={handleOpenCancelDialog}
        issuing={issuing}
        cancelling={cancelling}
        loading={issuing || cancelling}
      />

      <InvoicePreview
        invoice={invoice}
        businessName={
          activeBusiness?.businessName || activeBusiness?.name || ""
        }
      />

      {/* Issue Invoice Confirmation */}
      <Dialog
        open={issueDialogOpen}
        onClose={handleCloseIssueDialog}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Issue Invoice</DialogTitle>

        <DialogContent>
          <DialogContentText sx={{ mb: 2 }}>
            Are you sure you want to issue invoice{" "}
            <strong>{invoice.invoiceNumber}</strong>?
          </DialogContentText>

          <Alert severity="info" sx={{ mb: 2 }}>
            Once issued, this invoice will no longer be editable as a draft. You
            can still cancel it if it has not been paid.
          </Alert>

          {issueError && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {issueError}
            </Alert>
          )}
        </DialogContent>

        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={handleCloseIssueDialog} disabled={issuing}>
            Keep as Draft
          </Button>

          <Button
            variant="contained"
            color="success"
            onClick={handleIssueInvoice}
            disabled={issuing}
            startIcon={
              issuing ? (
                <CircularProgress size={16} color="inherit" />
              ) : undefined
            }
          >
            {issuing ? "Issuing..." : "Confirm Issue"}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Cancel Invoice Confirmation */}
      <Dialog
        open={cancelDialogOpen}
        onClose={handleCloseCancelDialog}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Cancel Invoice</DialogTitle>

        <DialogContent>
          <DialogContentText sx={{ mb: 2 }}>
            Are you sure you want to cancel invoice{" "}
            <strong>{invoice.invoiceNumber}</strong>? This action cannot be
            undone.
          </DialogContentText>

          {cancelError && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {cancelError}
            </Alert>
          )}

          <TextField
            label="Cancellation Reason (Optional)"
            placeholder="Enter reason for cancellation"
            value={cancellationReason}
            onChange={(event) => setCancellationReason(event.target.value)}
            multiline
            rows={3}
            fullWidth
            inputProps={{ maxLength: 1000 }}
            helperText={`${cancellationReason.length}/1000 characters`}
            disabled={cancelling}
          />
        </DialogContent>

        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={handleCloseCancelDialog} disabled={cancelling}>
            Keep Invoice
          </Button>

          <Button
            variant="contained"
            color="error"
            onClick={handleCancelInvoice}
            disabled={cancelling || cancellationReason.length > 1000}
            startIcon={
              cancelling ? (
                <CircularProgress size={16} color="inherit" />
              ) : undefined
            }
          >
            {cancelling ? "Cancelling..." : "Confirm Cancellation"}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Success notification */}
      <Snackbar
        open={Boolean(successMessage)}
        autoHideDuration={4000}
        onClose={() => setSuccessMessage("")}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
      >
        <Alert
          severity="success"
          variant="filled"
          onClose={() => setSuccessMessage("")}
        >
          {successMessage}
        </Alert>
      </Snackbar>
    </Container>
  );
};

export default InvoiceDetailsPage;
