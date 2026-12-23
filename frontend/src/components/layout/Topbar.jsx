import { useState } from "react";

import {
  AppBar,
  Box,
  Chip,
  IconButton,
  Toolbar,
  Typography,
  Menu,
  MenuItem,
  Divider,
  Stack,
} from "@mui/material";

import MenuIcon from "@mui/icons-material/Menu";
import AccountCircleIcon from "@mui/icons-material/AccountCircle";
import LogoutIcon from "@mui/icons-material/Logout";

import { useNavigate } from "react-router-dom";

import { useAuth } from "../../features/auth/context/AuthContext";
import BusinessSelector from "./BusinessSelector";

export default function Topbar({ title, onMenuClick, showMenu }) {
  const { user, logout, activeBusiness } = useAuth();
  const navigate = useNavigate();

  const [anchorEl, setAnchorEl] = useState(null);

  const handleProfileClick = (event) => {
    setAnchorEl(event.currentTarget);
  };

  const handleClose = () => {
    setAnchorEl(null);
  };

  const handleLogout = () => {
    handleClose();
    logout();
    navigate("/login", { replace: true });
  };

  const businessRole =
    activeBusiness?.role ??
    activeBusiness?.businessRole ??
    user?.role ??
    "User";

  return (
    <AppBar
      position="sticky"
      color="inherit"
      elevation={0}
      sx={{ borderBottom: "1px solid #e6ebe4" }}
    >
      <Toolbar sx={{ gap: 2 }}>
        {showMenu && (
          <IconButton
            edge="start"
            onClick={onMenuClick}
            sx={{ mr: 0.5 }}
            aria-label="Open navigation"
          >
            <MenuIcon />
          </IconButton>
        )}

        <Typography
          fontWeight={700}
          sx={{
            flexGrow: 1,
            minWidth: 0,
          }}
          noWrap
        >
          {title}
        </Typography>

        <Stack direction="row" alignItems="center" spacing={1.5}>
          <BusinessSelector />

          {activeBusiness && (
            <Chip
              label={businessRole}
              color="success"
              variant="outlined"
              size="small"
              sx={{ display: { xs: "none", sm: "flex" } }}
            />
          )}

          <IconButton
            onClick={handleProfileClick}
            aria-label="Open profile menu"
            aria-controls={anchorEl ? "profile-menu" : undefined}
            aria-haspopup="true"
            aria-expanded={Boolean(anchorEl)}
          >
            <AccountCircleIcon />
          </IconButton>
        </Stack>

        <Menu
          id="profile-menu"
          anchorEl={anchorEl}
          open={Boolean(anchorEl)}
          onClose={handleClose}
          anchorOrigin={{
            vertical: "bottom",
            horizontal: "right",
          }}
          transformOrigin={{
            vertical: "top",
            horizontal: "right",
          }}
        >
          <Box sx={{ px: 2, py: 1, minWidth: 200 }}>
            <Typography fontWeight={600}>{user?.fullName || "User"}</Typography>

            <Typography variant="body2" color="text.secondary">
              {user?.email || ""}
            </Typography>

            {activeBusiness && (
              <>
                <Divider sx={{ my: 1 }} />

                <Typography variant="caption" color="text.secondary">
                  Active business
                </Typography>

                <Typography variant="body2" fontWeight={600}>
                  {activeBusiness.businessName ??
                    activeBusiness.name ??
                    "Business"}
                </Typography>
              </>
            )}
          </Box>

          <Divider />

          <MenuItem onClick={handleLogout}>
            <LogoutIcon fontSize="small" sx={{ mr: 1.5 }} />
            Logout
          </MenuItem>
        </Menu>
      </Toolbar>
    </AppBar>
  );
}
