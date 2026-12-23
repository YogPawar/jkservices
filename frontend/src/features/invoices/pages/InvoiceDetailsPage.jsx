import { useCallback } from "react";
import { useNavigate, useParams } from "react-router-dom";

import {
  Alert,
  Box,
  CircularProgress,
  Container,
  Typography,
} from "@mui/material";

import { useAuth } from "../../auth/context/AuthContext";

import invoiceApi from "../api/invoiceApi";
import InvoiceActions from "../components/InvoiceActions";
import InvoiceDetailsHeader from "../components/InvoiceDetailsHeader";
import InvoicePreview from "../components/InvoicePreview";
import useInvoiceDetails from "../hooks/useInvoiceDetails";

const InvoiceDetailsPage = () => {
  const navigate = useNavigate();
  const { invoiceId } = useParams();

  const { activeBusinessId, activeBusiness } = useAuth();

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
            <button
              type="button"
              onClick={handleRetry}
              style={{
                border: 0,
                background: "transparent",
                cursor: "pointer",
                fontWeight: 600,
              }}
            >
              Retry
            </button>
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
      />

      <InvoicePreview
        invoice={invoice}
        businessName={
          activeBusiness?.businessName || activeBusiness?.name || ""
        }
      />
    </Container>
  );
};

export default InvoiceDetailsPage;
