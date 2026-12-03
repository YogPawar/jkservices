import { useEffect, useState } from "react";
import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  TextField,
  Typography,
} from "@mui/material";

const ROLES = ["OWNER", "ADMIN", "MEMBER"];
const STATUSES = ["ACTIVE", "SUSPENDED"];

const OrganizationMemberForm = ({
  open,
  onClose,
  onSubmit,
  users = [],
  usersLoading = false,
  member = null,
  submitting = false,
}) => {
  const isEdit = member != null;

  const [userId, setUserId] = useState("");
  const [role, setRole] = useState("MEMBER");
  const [membershipStatus, setMembershipStatus] = useState("ACTIVE");
  const [validationError, setValidationError] = useState("");

  useEffect(() => {
    if (!open) return;

    setUserId(member?.userId != null ? String(member.userId) : "");
    setRole(ROLES.includes(member?.role) ? member.role : "MEMBER");
    setMembershipStatus(
      STATUSES.includes(member?.membershipStatus)
        ? member.membershipStatus
        : "ACTIVE",
    );
    setValidationError("");
  }, [open, member]);

  const getUserDetails = (user) => ({
    fullName: user.fullName || user.name || user.email || `User #${user.id}`,
    email: user.email || "",
  });

  const handleSubmit = async (event) => {
    event.preventDefault();
    setValidationError("");

    if (!isEdit && (!userId || Number(userId) <= 0)) {
      setValidationError("Please select a valid platform user.");
      return;
    }

    const payload = isEdit
      ? { role, membershipStatus }
      : { userId: Number(userId), role };

    try {
      await onSubmit(payload);
      onClose();
    } catch (error) {
      setValidationError(
        error.response?.data?.detail ||
          error.response?.data?.message ||
          "Unable to save organization member.",
      );
    }
  };

  return (
    <Dialog
      open={open}
      onClose={submitting ? undefined : onClose}
      fullWidth
      maxWidth="sm"
    >
      <form onSubmit={handleSubmit}>
        <DialogTitle>
          {isEdit ? "Update Organization Member" : "Add Organization Member"}
        </DialogTitle>

        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {isEdit ? (
              <TextField
                label="Platform User ID"
                value={member?.userId ?? ""}
                fullWidth
                disabled
              />
            ) : (
              <TextField
                select
                required
                label="Platform User"
                value={userId}
                onChange={(event) => setUserId(event.target.value)}
                fullWidth
                disabled={usersLoading || users.length === 0}
                helperText={
                  usersLoading
                    ? "Loading platform users..."
                    : users.length === 0
                      ? "No platform users available."
                      : "Select an existing platform user."
                }
              >
                {users.map((user) => {
                  const details = getUserDetails(user);

                  return (
                    <MenuItem key={user.id} value={String(user.id)}>
                      <Stack spacing={0.25}>
                        <Typography variant="body2" fontWeight={600}>
                          {details.fullName}
                        </Typography>
                        {details.email && (
                          <Typography variant="caption" color="text.secondary">
                            {details.email}
                          </Typography>
                        )}
                      </Stack>
                    </MenuItem>
                  );
                })}
              </TextField>
            )}

            <FormControl fullWidth>
              <InputLabel id="organization-member-role-label">Role</InputLabel>
              <Select
                labelId="organization-member-role-label"
                value={role}
                label="Role"
                disabled={submitting}
                onChange={(event) => setRole(event.target.value)}
              >
                {ROLES.map((value) => (
                  <MenuItem key={value} value={value}>
                    {value}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>

            {isEdit && (
              <FormControl fullWidth>
                <InputLabel id="organization-member-status-label">
                  Membership Status
                </InputLabel>
                <Select
                  labelId="organization-member-status-label"
                  value={membershipStatus}
                  label="Membership Status"
                  disabled={submitting}
                  onChange={(event) => setMembershipStatus(event.target.value)}
                >
                  {STATUSES.map((value) => (
                    <MenuItem key={value} value={value}>
                      {value}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
            )}

            {validationError && (
              <Typography color="error" role="alert">
                {validationError}
              </Typography>
            )}
          </Stack>
        </DialogContent>

        <DialogActions>
          <Button onClick={onClose} disabled={submitting}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="contained"
            disabled={submitting || (!isEdit && (!userId || usersLoading))}
          >
            {submitting ? "Saving..." : isEdit ? "Save Changes" : "Add Member"}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
};

export default OrganizationMemberForm;
