import {
  createBrowserRouter,
  Navigate,
  Outlet,
  useNavigate,
} from "react-router-dom";
import { CircularProgress, Box, Typography } from "@mui/material";
import { useRef, useState } from "react";

import AppLayout from "../components/layout/AppLayout.jsx";

import LoginPage from "../features/auth/pages/LoginPage.jsx";
import SignupPage from "../features/auth/pages/SignupPage.jsx";
import authService from "../features/auth/services/authService.js";
import { useAuth } from "../features/auth/context/AuthContext";

// Dashboard
import DashboardPage from "../features/dashboard/pages/DashboardPage.jsx";

// Organization module
import OrganizationPage from "../features/organization/pages/OrganizationPage.jsx";
import AddOrganizationPage from "../features/organization/pages/AddOrganizationPage.jsx";
import EditOrganizationPage from "../features/organization/pages/EditOrganizationPage.jsx";
import OrganizationDetailsPage from "../features/organization/pages/OrganizationDetailsPage.jsx";
import OrganizationMembersPage from "../features/organization/pages/OrganizationMembersPage.jsx";

// Business module
import BusinessesPage from "../features/businesses/pages/BusinessesPage.jsx";
import AddBusinessPage from "../features/businesses/pages/AddBusinessPage.jsx";
import EditBusinessPage from "../features/businesses/pages/EditBusinessPage.jsx";
import BusinessDetailsPage from "../features/businesses/pages/BusinessDetailsPage.jsx";
import BusinessMembersPage from "../features/businesses/pages/BusinessMembersPage.jsx";

// Farmer module
import FarmersPage from "../features/farmers/pages/FarmersPage.jsx";
import AddFarmerPage from "../features/farmers/pages/AddFarmerPage.jsx";
import EditFarmerPage from "../features/farmers/pages/EditFarmerPage.jsx";
import FarmerDetailsPage from "../features/farmers/pages/FarmerDetailsPage.jsx";

// Work module
import WorkListPage from "../features/work/pages/WorkListPage.jsx";
import AddWorkEntryPage from "../features/work/pages/AddWorkEntryPage.jsx";
import WorkEntryDetailsPage from "../features/work/pages/WorkEntryDetailsPage.jsx";

// Invoice module
import InvoiceListPage from "../features/invoices/pages/InvoiceListPage.jsx";
import CreateInvoicePage from "../features/invoices/pages/CreateInvoicePage.jsx";
import InvoiceDetailsPage from "../features/invoices/pages/InvoiceDetailsPage.jsx";
import EditDraftInvoicePage from "../features/invoices/pages/EditDraftInvoicePage.jsx";

// User Management module
import UsersPage from "../features/users/pages/UsersPage.jsx";
import CreateUserPage from "../features/users/pages/CreateUserPage.jsx";
import EditUserPage from "../features/users/pages/EditUserPage.jsx";
import UserDetailsPage from "../features/users/pages/UserDetailsPage.jsx";

function ModulePlaceholder({ title }) {
  return <Typography variant="h5">{title} — implementation pending</Typography>;
}

// Protects all application routes.
function ProtectedRoute() {
  const { isAuthenticated, isInitializing } = useAuth();

  if (isInitializing) {
    return (
      <Box
        sx={{
          minHeight: "100vh",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        <CircularProgress />
      </Box>
    );
  }

  return isAuthenticated ? <Outlet /> : <Navigate to="/login" replace />;
}

// Handles login and redirects after successful authentication.
function LoginRoute() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  const handleLogin = async (credentials) => {
    setLoading(true);
    setError("");

    try {
      await login(credentials);
      navigate("/", { replace: true });
    } catch (err) {
      setError(
        err?.response?.data?.detail ||
          err?.response?.data?.message ||
          err?.message ||
          "Login failed. Please check your credentials.",
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <LoginPage
      onLogin={handleLogin}
      onSignup={() => navigate("/signup")}
      loading={loading}
      error={error}
    />
  );
}

// Handles first-time organization registration.
function SignupRoute() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const redirectPathRef = useRef(null);

  if (isAuthenticated) {
    return <Navigate to={redirectPathRef.current || "/"} replace />;
  }

  const handleSignup = async (registration) => {
    setLoading(true);
    setError("");

    try {
      const result = await authService.registerOrganization(registration);

      if (!result?.organizationId) {
        throw new Error(
          "Organization registration did not return an organization ID.",
        );
      }

      redirectPathRef.current = `/organizations/${result.organizationId}/businesses/new`;

      await login({
        email: registration.email,
        password: registration.password,
      });

      navigate(redirectPathRef.current, { replace: true });
    } catch (err) {
      setError(
        err?.response?.data?.detail ||
          err?.message ||
          "Registration failed. Please try again.",
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <SignupPage
      onSignup={handleSignup}
      onLogin={() => navigate("/login")}
      loading={loading}
      error={error}
    />
  );
}

const router = createBrowserRouter([
  // Public routes
  {
    path: "/login",
    element: <LoginRoute />,
  },
  {
    path: "/signup",
    element: <SignupRoute />,
  },

  // Protected application routes
  {
    element: <ProtectedRoute />,
    children: [
      {
        path: "/",
        element: <AppLayout />,
        children: [
          // Dashboard
          {
            index: true,
            element: <DashboardPage />,
          },

          // Organization module
          {
            path: "organizations",
            element: <OrganizationPage />,
          },
          {
            path: "organizations/new",
            element: <AddOrganizationPage />,
          },
          {
            path: "organizations/:organizationId",
            element: <OrganizationDetailsPage />,
          },
          {
            path: "organizations/:organizationId/members",
            element: <OrganizationMembersPage />,
          },
          {
            path: "organizations/:organizationId/edit",
            element: <EditOrganizationPage />,
          },

          // Business module
          {
            path: "organizations/:organizationId/businesses",
            element: <BusinessesPage />,
          },
          {
            path: "organizations/:organizationId/businesses/new",
            element: <AddBusinessPage />,
          },
          {
            path: "organizations/:organizationId/businesses/:businessId",
            element: <BusinessDetailsPage />,
          },
          {
            path: "organizations/:organizationId/businesses/:businessId/edit",
            element: <EditBusinessPage />,
          },
          {
            path: "organizations/:organizationId/businesses/:businessId/members",
            element: <BusinessMembersPage />,
          },

          // Farmer module
          {
            path: "farmers",
            element: <FarmersPage />,
          },
          {
            path: "farmers/new",
            element: <AddFarmerPage />,
          },
          {
            path: "farmers/:farmerId",
            element: <FarmerDetailsPage />,
          },
          {
            path: "farmers/:farmerId/edit",
            element: <EditFarmerPage />,
          },

          // Work module
          {
            path: "work",
            element: <WorkListPage />,
          },
          {
            path: "work/new",
            element: <AddWorkEntryPage />,
          },
          {
            path: "farmers/:farmerId/work-entries/:workEntryId",
            element: <WorkEntryDetailsPage />,
          },

          // Invoice module
          {
            path: "invoices",
            element: <InvoiceListPage />,
          },
          {
            path: "invoices/new",
            element: <CreateInvoicePage />,
          },
          {
            path: "invoices/:invoiceId",
            element: <InvoiceDetailsPage />,
          },
          {
            path: "invoices/:invoiceId/edit",
            element: <EditDraftInvoicePage />,
          },

          // User Management module
          {
            path: "users",
            element: <UsersPage />,
          },
          {
            path: "users/new",
            element: <CreateUserPage />,
          },
          {
            path: "users/:id",
            element: <UserDetailsPage />,
          },
          {
            path: "users/:id/edit",
            element: <EditUserPage />,
          },

          // Other modules
          {
            path: "daily-work",
            element: <Navigate to="/work/new" replace />,
          },
          {
            path: "billing",
            element: <Navigate to="/invoices" replace />,
          },
          {
            path: "payments",
            element: <ModulePlaceholder title="Payments" />,
          },
          {
            path: "ledger",
            element: <ModulePlaceholder title="Farmer Ledger" />,
          },
          {
            path: "reports",
            element: <ModulePlaceholder title="Monthly Reports" />,
          },
        ],
      },
    ],
  },
]);

export default router;
