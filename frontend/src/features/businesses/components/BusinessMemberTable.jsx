import {
  Box,
  Button,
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

import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";

import BusinessMemberRoleChip from "./BusinessMemberRoleChip";
import BusinessMemberStatusChip from "./BusinessMemberStatusChip";

export default function BusinessMemberTable({
  members,
  organizationMembers = [],
  loading,
  onEdit,
  onRemove,
}) {
  const organizationMemberMap = new Map(
    organizationMembers.map((member) => [member.id, member]),
  );

  const getMemberDetails = (organizationMemberId) => {
    const member = organizationMemberMap.get(organizationMemberId);

    if (!member) {
      return {
        name: `Organization Member #${organizationMemberId}`,
        email: "",
      };
    }

    const user = member.user || member;

    return {
      name:
        user.fullName ||
        user.name ||
        user.email ||
        `Member #${organizationMemberId}`,
      email: user.email || "",
    };
  };

  if (loading) {
    return <Typography sx={{ p: 3 }}>Loading business members...</Typography>;
  }

  if (!members.length) {
    return (
      <Paper sx={{ p: 4, textAlign: "center" }}>
        <Typography variant="h6">No business members found</Typography>
        <Typography color="text.secondary" sx={{ mt: 1 }}>
          Assign an existing organization member to this business.
        </Typography>
      </Paper>
    );
  }

  return (
    <TableContainer component={Paper}>
      <Table>
        <TableHead>
          <TableRow>
            <TableCell>Member</TableCell>
            <TableCell>Organization Member ID</TableCell>
            <TableCell>Business Role</TableCell>
            <TableCell>Status</TableCell>
            <TableCell>Created At</TableCell>
            <TableCell align="right">Actions</TableCell>
          </TableRow>
        </TableHead>

        <TableBody>
          {members.map((member) => {
            const details = getMemberDetails(member.organizationMemberId);

            return (
              <TableRow key={member.id} hover>
                <TableCell>
                  <Typography fontWeight={600}>{details.name}</Typography>
                  {details.email && (
                    <Typography variant="caption" color="text.secondary">
                      {details.email}
                    </Typography>
                  )}
                </TableCell>

                <TableCell>{member.organizationMemberId}</TableCell>

                <TableCell>
                  <BusinessMemberRoleChip role={member.role} />
                </TableCell>

                <TableCell>
                  <BusinessMemberStatusChip status={member.membershipStatus} />
                </TableCell>

                <TableCell>
                  {member.createdAt
                    ? new Date(member.createdAt).toLocaleDateString()
                    : "-"}
                </TableCell>

                <TableCell align="right">
                  <Tooltip title="Edit membership">
                    <IconButton
                      color="primary"
                      onClick={() => onEdit(member)}
                      aria-label="Edit business member"
                    >
                      <EditOutlinedIcon />
                    </IconButton>
                  </Tooltip>

                  <Tooltip title="Remove from business">
                    <IconButton
                      color="error"
                      onClick={() => onRemove(member)}
                      aria-label="Remove business member"
                    >
                      <DeleteOutlineIcon />
                    </IconButton>
                  </Tooltip>
                </TableCell>
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
    </TableContainer>
  );
}
