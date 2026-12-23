import {
  Box,
  Divider,
  GlobalStyles,
  Paper,
  Stack,
  Typography,
} from "@mui/material";

import InvoiceStatusChip from "./InvoiceStatusChip";
import InvoiceItemsTable from "./InvoiceItemsTable";
import InvoiceTotals from "./InvoiceTotals";

import { formatDate, formatCurrency } from "../utils/invoiceFormatters";

const InvoicePreview = ({ invoice, businessName: selectedBusinessName }) => {
  if (!invoice) return null;

  // Business information from invoice snapshots with selected-business fallback.
  const businessName =
    invoice.businessNameSnapshot ||
    invoice.businessName ||
    selectedBusinessName ||
    "JKServices";

  const businessAddress =
    invoice.businessAddressSnapshot || invoice.businessAddress;

  const businessPhone = invoice.businessPhoneSnapshot || invoice.businessPhone;

  const businessEmail = invoice.businessEmailSnapshot || invoice.businessEmail;

  // Customer information.
  const customerName =
    invoice.customerNameSnapshot || invoice.customerName || "-";

  const customerAddress =
    invoice.customerAddressSnapshot || invoice.customerAddress;

  const customerPhone = invoice.customerPhoneSnapshot || invoice.customerPhone;

  // Invoice amounts.
  const subtotal = invoice.subtotalAmount ?? invoice.subtotal ?? 0;
  const currencyCode = invoice.currencyCode || "INR";

  return (
    <>
      <GlobalStyles
        styles={{
          "@media print": {
            "@page": {
              size: "A4",
              margin: "12mm",
            },

            "html, body": {
              margin: "0 !important",
              padding: "0 !important",
              background: "#fff !important",
              WebkitPrintColorAdjust: "exact",
              printColorAdjust: "exact",
            },

            "body *": {
              visibility: "hidden",
            },

            "#invoice-print-area, #invoice-print-area *": {
              visibility: "visible",
            },

            "#invoice-print-area": {
              position: "absolute !important",
              left: "0 !important",
              top: "0 !important",
              width: "100% !important",
              margin: "0 !important",
              padding: "0 !important",
              border: "none !important",
              boxShadow: "none !important",
              borderRadius: "0 !important",
              background: "#fff !important",
              color: "#17251d !important",
              overflow: "visible !important",
            },

            "#invoice-print-area .MuiTypography-root": {
              color: "#17251d !important",
            },

            "#invoice-print-area .MuiDivider-root": {
              borderColor: "#d8dfda !important",
            },

            "#invoice-print-area table": {
              width: "100% !important",
              borderCollapse: "collapse !important",
            },

            "#invoice-print-area th": {
              backgroundColor: "#edf3ef !important",
              color: "#244d38 !important",
              fontWeight: "700 !important",
            },

            "#invoice-print-area th, #invoice-print-area td": {
              borderColor: "#d8dfda !important",
              padding: "10px 8px !important",
            },

            "#invoice-print-area tr": {
              breakInside: "avoid",
              pageBreakInside: "avoid",
            },

            "#invoice-print-area .MuiPaper-root": {
              boxShadow: "none !important",
            },

            ".invoice-actions": {
              display: "none !important",
            },
          },
        }}
      />

      <Paper
        id="invoice-print-area"
        variant="outlined"
        sx={{
          p: { xs: 2, md: 4 },
          borderRadius: 2,
          backgroundColor: "#fff",
          color: "#17251d",
          "@media print": {
            p: 0,
            border: 0,
            borderRadius: 0,
          },
        }}
      >
        <Stack spacing={3}>
          {/* Business identity and invoice heading */}
          <Box
            display="flex"
            justifyContent="space-between"
            alignItems="flex-start"
            gap={2}
          >
            <Box flex={1}>
              {/* JKServices logo and business name */}
              <Box display="flex" alignItems="center" gap={1.5}>
                <Box
                  sx={{
                    width: 42,
                    height: 42,
                    minWidth: 42,
                    borderRadius: 1.5,
                    backgroundColor: "#286044",
                    color: "#fff",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontSize: 19,
                    fontWeight: 900,
                    letterSpacing: -1,
                    "@media print": {
                      backgroundColor: "#286044 !important",
                      color: "#fff !important",
                    },
                  }}
                >
                  JK
                </Box>

                <Box minWidth={0}>
                  <Typography
                    sx={{
                      color: "#286044",
                      fontSize: "20px",
                      fontWeight: 800,
                      lineHeight: 1.25,
                      letterSpacing: 0.2,
                      overflowWrap: "anywhere",
                    }}
                  >
                    {businessName}
                  </Typography>

                  <Typography
                    sx={{
                      color: "#718078",
                      fontSize: "9px",
                      fontWeight: 700,
                      letterSpacing: 1.2,
                      mt: 0.3,
                    }}
                  >
                    POWERED BY JK SERVICES
                  </Typography>
                </Box>
              </Box>

              {businessAddress && (
                <Typography variant="body2" mt={1.5}>
                  {businessAddress}
                </Typography>
              )}

              {businessPhone && (
                <Typography variant="body2">Phone: {businessPhone}</Typography>
              )}

              {businessEmail && (
                <Typography variant="body2">Email: {businessEmail}</Typography>
              )}
            </Box>

            {/* Invoice information */}
            <Box textAlign="right" minWidth="125px">
              <Typography
                sx={{
                  color: "#286044",
                  fontSize: "17px",
                  fontWeight: 800,
                  letterSpacing: 1.2,
                }}
              >
                INVOICE
              </Typography>

              <Typography
                variant="body2"
                fontWeight={700}
                mt={1}
                sx={{ wordBreak: "break-word" }}
              >
                {invoice.invoiceNumber}
              </Typography>

              <Box mt={1} display="flex" justifyContent="flex-end">
                <InvoiceStatusChip status={invoice.status} />
              </Box>
            </Box>
          </Box>

          <Divider
            sx={{
              borderBottomWidth: 2,
              borderColor: "#286044",
            }}
          />

          {/* Billing and invoice information */}
          <Box
            display="grid"
            gridTemplateColumns={{ xs: "1fr", sm: "1.2fr 1fr" }}
            gap={3}
          >
            <Box
              sx={{
                backgroundColor: "#f3f7f4",
                p: 2,
                borderRadius: 2,
                borderLeft: "4px solid #286044",
                "@media print": {
                  backgroundColor: "#f3f7f4 !important",
                },
              }}
            >
              <Typography
                variant="overline"
                fontWeight={700}
                color="text.secondary"
              >
                BILL TO
              </Typography>

              <Typography variant="h6" fontWeight={700} mt={0.5}>
                {customerName}
              </Typography>

              {customerAddress && (
                <Typography variant="body2" mt={0.5}>
                  {customerAddress}
                </Typography>
              )}

              {customerPhone && (
                <Typography variant="body2">Phone: {customerPhone}</Typography>
              )}
            </Box>

            <Box
              sx={{
                p: 2,
                border: "1px solid #e0e6e1",
                borderRadius: 2,
              }}
            >
              <Stack spacing={1.2}>
                <Box display="flex" justifyContent="space-between" gap={2}>
                  <Typography variant="body2" color="text.secondary">
                    Invoice Date
                  </Typography>

                  <Typography variant="body2" fontWeight={700}>
                    {formatDate(invoice.invoiceDate)}
                  </Typography>
                </Box>

                <Box display="flex" justifyContent="space-between" gap={2}>
                  <Typography variant="body2" color="text.secondary">
                    Due Date
                  </Typography>

                  <Typography variant="body2" fontWeight={700}>
                    {invoice.dueDate ? formatDate(invoice.dueDate) : "-"}
                  </Typography>
                </Box>

                <Box display="flex" justifyContent="space-between" gap={2}>
                  <Typography variant="body2" color="text.secondary">
                    Billing Period
                  </Typography>

                  <Typography
                    variant="body2"
                    fontWeight={700}
                    textAlign="right"
                  >
                    {invoice.billingPeriodStart && invoice.billingPeriodEnd
                      ? `${formatDate(invoice.billingPeriodStart)} - ${formatDate(invoice.billingPeriodEnd)}`
                      : "-"}
                  </Typography>
                </Box>
              </Stack>
            </Box>
          </Box>

          {/* Invoice items */}
          <Box>
            <Typography
              variant="h6"
              fontWeight={800}
              mb={1.5}
              sx={{
                color: "#286044",
                fontSize: "17px",
              }}
            >
              Invoice Details
            </Typography>

            <InvoiceItemsTable
              items={invoice.items || []}
              currencyCode={currencyCode}
            />
          </Box>

          {/* Amount summary */}
          <Box display="flex" justifyContent="flex-end">
            <Box width={{ xs: "100%", sm: "55%" }}>
              <InvoiceTotals
                subtotal={subtotal}
                discountAmount={invoice.discountAmount}
                adjustmentAmount={invoice.adjustmentAmount}
                taxLabel={invoice.taxLabel}
                taxAmount={invoice.taxAmount}
                totalAmount={invoice.totalAmount}
                currencyCode={currencyCode}
              />
            </Box>
          </Box>

          {/* Payment information */}
          <Box display="grid" gridTemplateColumns="1fr 1fr" gap={2}>
            <Box
              sx={{
                p: 2,
                border: "1px solid #dce5de",
                borderRadius: 2,
              }}
            >
              <Typography variant="body2" color="text.secondary">
                Amount Paid
              </Typography>

              <Typography variant="h6" fontWeight={700}>
                {formatCurrency(invoice.paidAmount ?? 0, currencyCode)}
              </Typography>
            </Box>

            <Box
              sx={{
                p: 2,
                border: "1px solid #dce5de",
                borderRadius: 2,
                backgroundColor: "#f3f7f4",
                "@media print": {
                  backgroundColor: "#f3f7f4 !important",
                },
              }}
            >
              <Typography variant="body2" color="text.secondary">
                Balance Due
              </Typography>

              <Typography
                variant="h6"
                fontWeight={800}
                sx={{ color: "#286044" }}
              >
                {formatCurrency(invoice.outstandingAmount ?? 0, currencyCode)}
              </Typography>
            </Box>
          </Box>

          {/* Notes and terms */}
          {(invoice.notes || invoice.terms) && (
            <>
              <Divider />

              {invoice.notes && (
                <Box>
                  <Typography variant="subtitle1" fontWeight={700}>
                    Notes
                  </Typography>

                  <Typography variant="body2" mt={0.5}>
                    {invoice.notes}
                  </Typography>
                </Box>
              )}

              {invoice.terms && (
                <Box>
                  <Typography variant="subtitle1" fontWeight={700}>
                    Terms & Conditions
                  </Typography>

                  <Typography variant="body2" mt={0.5}>
                    {invoice.terms}
                  </Typography>
                </Box>
              )}
            </>
          )}

          {/* Footer and regards */}
          <Box
            textAlign="center"
            sx={{
              mt: 2,
              pt: 2,
              borderTop: "1px solid #d8dfda",
            }}
          >
            <Typography variant="body2" fontWeight={700}>
              Thank you for your business!
            </Typography>

            <Typography variant="body2" color="text.secondary" mt={0.5}>
              We appreciate your trust and support.
            </Typography>

            <Typography variant="body2" mt={2}>
              Regards,
            </Typography>

            <Box
              display="inline-flex"
              alignItems="center"
              justifyContent="center"
              gap={1}
              mt={0.5}
            >
              <Box
                sx={{
                  width: 25,
                  height: 25,
                  borderRadius: 1,
                  backgroundColor: "#286044",
                  color: "#fff",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  fontSize: 12,
                  fontWeight: 900,
                  "@media print": {
                    backgroundColor: "#286044 !important",
                    color: "#fff !important",
                  },
                }}
              >
                JK
              </Box>

              <Typography
                sx={{
                  fontSize: "16px",
                  fontWeight: 800,
                  color: "#286044",
                }}
              >
                JKServices Team
              </Typography>
            </Box>

            <Typography
              variant="caption"
              display="block"
              color="text.secondary"
              mt={0.5}
            >
              Simplifying your business operations.
            </Typography>
          </Box>
        </Stack>
      </Paper>
    </>
  );
};

export default InvoicePreview;
