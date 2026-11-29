import { useEffect, useState } from "react";
import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  Button,
  TextField,
  MenuItem,
  Stack,
} from "@mui/material";

const ROLES = ["BUSINESS_ADMIN", "MANAGER", "OPERATOR", "VIEWER"];

const STATUSES = ["ACTIVE", "INVITED", "SUSPENDED"];

export default function BusinessMemberForm({
  open,
  onClose,
  onSubmit,
  organizationMembers = [],
  member = null,
  saving = false,
}) {
  const editing = Boolean(member);

  const [organizationMemberId, setOrganizationMemberId] = useState("");
  const [role, setRole] = useState("VIEWER");
  const [membershipStatus, setMembershipStatus] = useState("ACTIVE");

  useEffect(() => {
    if (open) {
      setOrganizationMemberId(member?.organizationMemberId ?? "");
      setRole(member?.role || "VIEWER");
      setMembershipStatus(member?.membershipStatus || "ACTIVE");
    }
  }, [open, member]);

  const handleSubmit = async (event) => {
    event.preventDefault();

    const request = editing
      ? { role, membershipStatus }
      : {
          organizationMemberId: Number(organizationMemberId),
          role,
        };

    const success = await onSubmit(request);

    if (success) onClose();
  };

  const getMemberLabel = (item) => {
    const user = item.user || item;
    const name =
      user.fullName || user.name || user.email || `Member #${item.id}`;

    return `${name} (ID: ${item.id})`;
  };

  return (
    <Dialog
      open={open}
      onClose={saving ? undefined : onClose}
      fullWidth
      maxWidth="sm"
    >
      <form onSubmit={handleSubmit}>
        <DialogTitle>
          {editing ? "Update Business Member" : "Assign Business Member"}
        </DialogTitle>

        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {editing ? (
              <TextField
                label="Organization Member ID"
                value={member?.organizationMemberId ?? ""}
                disabled
                fullWidth
              />
            ) : (
              <TextField
                select
                required
                label="Organization Member"
                value={organizationMemberId}
                onChange={(e) => setOrganizationMemberId(e.target.value)}
                fullWidth
              >
                {organizationMembers
                  .filter(
                    (item) =>
                      item.membershipStatus === "ACTIVE" && item.id != null,
                  )
                  .map((item) => (
                    <MenuItem key={item.id} value={item.id}>
                      {getMemberLabel(item)}
                    </MenuItem>
                  ))}
              </TextField>
            )}

            <TextField
              select
              required
              label="Business Role"
              value={role}
              onChange={(e) => setRole(e.target.value)}
              fullWidth
            >
              {ROLES.map((value) => (
                <MenuItem key={value} value={value}>
                  {value.replaceAll("_", " ")}
                </MenuItem>
              ))}
            </TextField>

            {editing && (
              <TextField
                select
                required
                label="Membership Status"
                value={membershipStatus}
                onChange={(e) => setMembershipStatus(e.target.value)}
                fullWidth
              >
                {STATUSES.map((value) => (
                  <MenuItem key={value} value={value}>
                    {value}
                  </MenuItem>
                ))}
              </TextField>
            )}
          </Stack>
        </DialogContent>

        <DialogActions>
          <Button onClick={onClose} disabled={saving}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="contained"
            disabled={saving || (!editing && !organizationMemberId)}
          >
            {saving ? "Saving..." : editing ? "Update" : "Assign"}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
