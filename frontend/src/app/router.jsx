import { createBrowserRouter } from "react-router-dom";
import { Typography } from "@mui/material";

import AppLayout from "../components/layout/AppLayout.jsx";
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

// User Management module
import UsersPage from "../features/users/pages/UsersPage.jsx";
import CreateUserPage from "../features/users/pages/CreateUserPage.jsx";
import EditUserPage from "../features/users/pages/EditUserPage.jsx";
import UserDetailsPage from "../features/users/pages/UserDetailsPage.jsx";

function ModulePlaceholder({ title }) {
  return <Typography variant="h5">{title} — implementation pending</Typography>;
}

const router = createBrowserRouter([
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

      // Business module (organization-scoped)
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
        element: <ModulePlaceholder title="Daily Work" />,
      },
      {
        path: "billing",
        element: <ModulePlaceholder title="Billing" />,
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
]);

export default router;
