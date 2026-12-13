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
} from "@mui/material";

import MenuIcon from "@mui/icons-material/Menu";
import AccountCircleIcon from "@mui/icons-material/AccountCircle";
import LogoutIcon from "@mui/icons-material/Logout";

import { useNavigate } from "react-router-dom";
import { useAuth } from "../../features/auth/context/AuthContext";

export default function Topbar({ title, onMenuClick, showMenu }) {
  const { user, logout } = useAuth();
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

  return (
    <AppBar
      position="sticky"
      color="inherit"
      elevation={0}
      sx={{ borderBottom: "1px solid #e6ebe4" }}
    >
      <Toolbar>
        {showMenu && (
          <IconButton
            edge="start"
            onClick={onMenuClick}
            sx={{ mr: 2 }}
            aria-label="Open navigation"
          >
            <MenuIcon />
          </IconButton>
        )}

        <Typography fontWeight={700} sx={{ flexGrow: 1 }}>
          {title}
        </Typography>

        <Chip
          label="Business Admin"
          color="success"
          variant="outlined"
          size="small"
          sx={{ mr: 1 }}
        />

        <IconButton
          onClick={handleProfileClick}
          aria-label="Open profile menu"
          aria-controls={anchorEl ? "profile-menu" : undefined}
          aria-haspopup="true"
          aria-expanded={Boolean(anchorEl)}
        >
          <AccountCircleIcon />
        </IconButton>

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
          <Box sx={{ px: 2, py: 1, minWidth: 180 }}>
            <Typography fontWeight={600}>{user?.fullName || "User"}</Typography>
            <Typography variant="body2" color="text.secondary">
              {user?.email || ""}
            </Typography>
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
