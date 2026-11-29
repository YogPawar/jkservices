import { Chip } from "@mui/material";

const roleColors = {
  BUSINESS_ADMIN: "error",
  MANAGER: "primary",
  OPERATOR: "success",
  VIEWER: "default",
};

export default function BusinessMemberRoleChip({ role }) {
  return (
    <Chip
      size="small"
      label={role?.replaceAll("_", " ") || "UNKNOWN"}
      color={roleColors[role] || "default"}
      variant="outlined"
    />
  );
}
