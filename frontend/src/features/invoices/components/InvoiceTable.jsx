import {
  Box,
  IconButton,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tooltip,
  Typography,
} from "@mui/material";

import { Visibility, Edit } from "@mui/icons-material";

import InvoiceStatusChip from "./InvoiceStatusChip";

import {
  formatCurrency,
  formatDate,
  formatInvoiceNumber,
} from "../utils/invoiceFormatters";

const InvoiceTable = ({ invoices = [], loading = false, onView, onEdit }) => {
  if (!loading && invoices.length === 0) {
    return (
      <Paper
        variant="outlined"
        sx={{
          p: 4,
          textAlign: "center",
          borderRadius: 2,
        }}
      >
        <Typography variant="h6" gutterBottom>
          No invoices found
        </Typography>

        <Typography color="text.secondary" variant="body2">
          Create an invoice to see it listed here.
        </Typography>
      </Paper>
    );
  }

  return (
    <TableContainer
      component={Paper}
      variant="outlined"
      sx={{ borderRadius: 2 }}
    >
      <Table size="medium">
        <TableHead>
          <TableRow sx={{ backgroundColor: "action.hover" }}>
            <TableCell>Invoice Number</TableCell>
            <TableCell>Farmer</TableCell>
            <TableCell>Invoice Date</TableCell>
            <TableCell>Due Date</TableCell>
            <TableCell align="right">Total Amount</TableCell>
            <TableCell align="right">Paid</TableCell>
            <TableCell align="right">Outstanding</TableCell>
            <TableCell>Status</TableCell>
            <TableCell align="center">Actions</TableCell>
          </TableRow>
        </TableHead>

        <TableBody>
          {loading ? (
            <TableRow>
              <TableCell colSpan={9} align="center">
                Loading invoices...
              </TableCell>
            </TableRow>
          ) : (
            invoices.map((invoice) => (
              <TableRow key={invoice.id} hover>
                <TableCell>
                  <Typography fontWeight={600}>
                    {formatInvoiceNumber(invoice.invoiceNumber)}
                  </Typography>
                </TableCell>

                <TableCell>{invoice.customerName || "-"}</TableCell>

                <TableCell>{formatDate(invoice.invoiceDate)}</TableCell>

                <TableCell>{formatDate(invoice.dueDate)}</TableCell>

                <TableCell align="right">
                  {formatCurrency(invoice.totalAmount, invoice.currencyCode)}
                </TableCell>

                <TableCell align="right">
                  {formatCurrency(invoice.paidAmount, invoice.currencyCode)}
                </TableCell>

                <TableCell align="right">
                  {formatCurrency(
                    invoice.outstandingAmount,
                    invoice.currencyCode,
                  )}
                </TableCell>

                <TableCell>
                  <InvoiceStatusChip status={invoice.status} />
                </TableCell>

                <TableCell align="center">
                  <Box display="flex" justifyContent="center" gap={0.5}>
                    <Tooltip title="View Invoice">
                      <IconButton
                        size="small"
                        color="primary"
                        onClick={() => onView?.(invoice)}
                      >
                        <Visibility fontSize="small" />
                      </IconButton>
                    </Tooltip>

                    {invoice.status === "DRAFT" && (
                      <Tooltip title="Edit Draft">
                        <IconButton
                          size="small"
                          color="secondary"
                          onClick={() => onEdit?.(invoice)}
                        >
                          <Edit fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    )}
                  </Box>
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </TableContainer>
  );
};

export default InvoiceTable;
