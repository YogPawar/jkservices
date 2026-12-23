import { Chip } from "@mui/material";

import {
  INVOICE_STATUS_LABELS,
  INVOICE_STATUS_COLORS,
} from "../constants/invoiceConstants";

const InvoiceStatusChip = ({ status, size = "small" }) => {
  const normalizedStatus = status?.toUpperCase();

  const label = INVOICE_STATUS_LABELS[normalizedStatus] ?? "Unknown";

  const color = INVOICE_STATUS_COLORS[normalizedStatus] ?? "default";

  return <Chip label={label} color={color} size={size} variant="outlined" />;
};

export default InvoiceStatusChip;
