import { Chip } from "@mui/material";

const statusColors = {
  ACTIVE: "success",
  INVITED: "info",
  SUSPENDED: "warning",
};

export default function BusinessMemberStatusChip({ status }) {
  return (
    <Chip
      size="small"
      label={status || "UNKNOWN"}
      color={statusColors[status] || "default"}
      variant="outlined"
    />
  );
}
