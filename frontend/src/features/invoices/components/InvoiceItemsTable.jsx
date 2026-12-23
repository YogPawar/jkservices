import {
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from "@mui/material";

import {
  formatCurrency,
  formatDate,
  formatQuantity,
} from "../utils/invoiceFormatters";

const InvoiceItemsTable = ({ items = [], currencyCode = "INR" }) => {
  if (!items.length) {
    return (
      <Paper variant="outlined" sx={{ p: 3, borderRadius: 2 }}>
        <Typography variant="body2" color="text.secondary" textAlign="center">
          No invoice items found.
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
      <Table>
        <TableHead>
          <TableRow sx={{ backgroundColor: "action.hover" }}>
            <TableCell width="6%">#</TableCell>
            <TableCell>Description</TableCell>
            <TableCell>Work Date</TableCell>
            <TableCell>Location</TableCell>
            <TableCell align="right">Quantity</TableCell>
            <TableCell align="right">Amount</TableCell>
          </TableRow>
        </TableHead>

        <TableBody>
          {items.map((item, index) => (
            <TableRow key={item.id ?? index} hover>
              <TableCell>{item.lineNumber ?? index + 1}</TableCell>

              <TableCell>
                <Typography variant="body2" fontWeight={600}>
                  {item.description || "-"}
                </Typography>
              </TableCell>

              <TableCell>
                {item.workDate ? formatDate(item.workDate) : "-"}
              </TableCell>

              <TableCell>{item.location || "-"}</TableCell>

              <TableCell align="right">
                {formatQuantity(item.quantity)}
              </TableCell>

              <TableCell align="right">
                <Typography fontWeight={600} variant="body2">
                  {formatCurrency(item.amount, currencyCode)}
                </Typography>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  );
};

export default InvoiceItemsTable;
