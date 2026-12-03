import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Paper,
  Snackbar,
  Stack,
  Typography,
} from "@mui/material";

import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import PersonAddAlt1Icon from "@mui/icons-material/PersonAddAlt1";

import apiClient from "../../../api/client";

import useBusinessMembers from "../hooks/useBusinessMembers";
import BusinessMemberForm from "../components/BusinessMemberForm";
import BusinessMemberTable from "../components/BusinessMemberTable";

const unwrap = (response) => response.data?.data ?? response.data;

export default function BusinessMembersPage() {
  const { organizationId, businessId } = useParams();
  const navigate = useNavigate();

  const {
    members,
    loading,
    saving,
    error,
    assignMember,
    updateMember,
    unassignMember,
  } = useBusinessMembers(organizationId, businessId);

  const [organizationMembers, setOrganizationMembers] = useState([]);
  const [organizationMembersLoading, setOrganizationMembersLoading] =
    useState(true);

  const [formOpen, setFormOpen] = useState(false);
  const [selectedMember, setSelectedMember] = useState(null);
  const [removeTarget, setRemoveTarget] = useState(null);
  const [removing, setRemoving] = useState(false);

  const [notification, setNotification] = useState({
    open: false,
    message: "",
    severity: "success",
  });

  useEffect(() => {
    let active = true;

    const loadOrganizationMembers = async () => {
      setOrganizationMembersLoading(true);

      try {
        const response = await apiClient.get(
          `/organizations/${organizationId}/members`,
        );

        if (active) {
          const result = unwrap(response);
          setOrganizationMembers(Array.isArray(result) ? result : []);
        }
      } catch (err) {
        if (active) {
          setNotification({
            open: true,
            message:
              err.response?.data?.detail ||
              err.response?.data?.message ||
              "Unable to load organization members.",
            severity: "error",
          });
        }
      } finally {
        if (active) {
          setOrganizationMembersLoading(false);
        }
      }
    };

    if (organizationId) {
      loadOrganizationMembers();
    } else {
      setOrganizationMembersLoading(false);
    }

    return () => {
      active = false;
    };
  }, [organizationId]);

  const availableMembers = useMemo(() => {
    const assignedIds = new Set(
      members.map((member) => member.organizationMemberId),
    );

    return organizationMembers.filter(
      (member) =>
        member.membershipStatus === "ACTIVE" && !assignedIds.has(member.id),
    );
  }, [members, organizationMembers]);

  const showNotification = (message, severity = "success") => {
    setNotification({
      open: true,
      message,
      severity,
    });
  };

  const handleAssign = () => {
    setSelectedMember(null);
    setFormOpen(true);
  };

  const handleEdit = (member) => {
    setSelectedMember(member);
    setFormOpen(true);
  };

  const handleFormSubmit = async (request) => {
    const success = selectedMember
      ? await updateMember(selectedMember.id, request)
      : await assignMember(request);

    if (success) {
      showNotification(
        selectedMember
          ? "Business member updated successfully."
          : "Business member assigned successfully.",
      );
    }

    return success;
  };

  const handleRemove = async () => {
    if (!removeTarget) return;

    setRemoving(true);

    try {
      const success = await unassignMember(removeTarget.id);

      if (success) {
        showNotification("Business member removed successfully.");
        setRemoveTarget(null);
      } else {
        showNotification("Unable to remove business member.", "error");
      }
    } catch {
      showNotification("Unable to remove business member.", "error");
    } finally {
      setRemoving(false);
    }
  };

  const activeCount = members.filter(
    (member) => member.membershipStatus === "ACTIVE",
  ).length;

  const suspendedCount = members.filter(
    (member) => member.membershipStatus === "SUSPENDED",
  ).length;

  const getMemberName = (member) => member?.fullName?.trim() || "this member";

  return (
    <Box sx={{ p: { xs: 2, md: 3 } }}>
      <Stack spacing={3}>
        {/* Page Header */}
        <Box>
          <Button
            startIcon={<ArrowBackIcon />}
            onClick={() => navigate(-1)}
            sx={{ mb: 2 }}
          >
            Back
          </Button>

          <Stack
            direction={{ xs: "column", sm: "row" }}
            justifyContent="space-between"
            alignItems={{ xs: "stretch", sm: "center" }}
            spacing={2}
          >
            <Box>
              <Typography variant="h4" fontWeight={700}>
                Business Members
              </Typography>

              <Typography color="text.secondary">
                Manage access and roles for this business.
              </Typography>
            </Box>

            <Button
              variant="contained"
              startIcon={<PersonAddAlt1Icon />}
              onClick={handleAssign}
              disabled={
                organizationMembersLoading || availableMembers.length === 0
              }
            >
              Assign Member
            </Button>
          </Stack>
        </Box>

        {/* Member Summary */}
        <Stack direction={{ xs: "column", sm: "row" }} spacing={2}>
          <Paper sx={{ p: 2, flex: 1 }}>
            <Typography color="text.secondary" variant="body2">
              Total Members
            </Typography>

            <Typography variant="h4" fontWeight={700}>
              {members.length}
            </Typography>
          </Paper>

          <Paper sx={{ p: 2, flex: 1 }}>
            <Typography color="text.secondary" variant="body2">
              Active Members
            </Typography>

            <Typography variant="h4" fontWeight={700}>
              {activeCount}
            </Typography>
          </Paper>

          <Paper sx={{ p: 2, flex: 1 }}>
            <Typography color="text.secondary" variant="body2">
              Suspended Members
            </Typography>

            <Typography variant="h4" fontWeight={700}>
              {suspendedCount}
            </Typography>
          </Paper>
        </Stack>

        {/* Error State */}
        {error && <Alert severity="error">{error}</Alert>}

        {/* Organization Members Loading */}
        {organizationMembersLoading && (
          <Stack direction="row" spacing={2} alignItems="center">
            <CircularProgress size={20} />

            <Typography color="text.secondary">
              Loading organization members...
            </Typography>
          </Stack>
        )}

        {/* Business Members Table */}
        <BusinessMemberTable
          members={members}
          organizationMembers={organizationMembers}
          loading={loading}
          onEdit={handleEdit}
          onRemove={setRemoveTarget}
        />
      </Stack>

      {/* Assign / Edit Business Member */}
      <BusinessMemberForm
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onSubmit={handleFormSubmit}
        organizationMembers={availableMembers}
        member={selectedMember}
        saving={saving}
      />

      {/* Remove Confirmation */}
      <Dialog
        open={Boolean(removeTarget)}
        onClose={removing ? undefined : () => setRemoveTarget(null)}
        maxWidth="xs"
        fullWidth
      >
        <DialogTitle>Remove Business Member?</DialogTitle>

        <DialogContent>
          <Typography>
            Are you sure you want to remove{" "}
            <strong>{getMemberName(removeTarget)}</strong> from this business?
          </Typography>

          {removeTarget?.email && (
            <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
              {removeTarget.email}
            </Typography>
          )}

          <Alert severity="info" sx={{ mt: 2 }}>
            Their organization membership will remain unchanged. Only their
            access to this business will be removed.
          </Alert>
        </DialogContent>

        <DialogActions>
          <Button onClick={() => setRemoveTarget(null)} disabled={removing}>
            Cancel
          </Button>

          <Button
            color="error"
            variant="contained"
            onClick={handleRemove}
            disabled={removing}
          >
            {removing ? "Removing..." : "Remove"}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Notifications */}
      <Snackbar
        open={notification.open}
        autoHideDuration={4000}
        onClose={() =>
          setNotification((previous) => ({
            ...previous,
            open: false,
          }))
        }
      >
        <Alert
          severity={notification.severity}
          variant="filled"
          onClose={() =>
            setNotification((previous) => ({
              ...previous,
              open: false,
            }))
          }
        >
          {notification.message}
        </Alert>
      </Snackbar>
    </Box>
  );
}
