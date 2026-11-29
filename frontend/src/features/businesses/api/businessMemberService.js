import apiClient from "../../../api/client";

const getBasePath = (organizationId, businessId) => {
  if (!organizationId || !businessId) {
    throw new Error("Organization ID and Business ID are required");
  }

  return `/organizations/${organizationId}/businesses/${businessId}/members`;
};

const getMemberPath = (organizationId, businessId, memberId) => {
  if (!memberId) {
    throw new Error("Business Member ID is required");
  }

  return `${getBasePath(organizationId, businessId)}/${memberId}`;
};

const businessMemberService = {
  async getMembers(organizationId, businessId) {
    const response = await apiClient.get(
      getBasePath(organizationId, businessId),
    );
    return response.data.data;
  },

  async getMember(organizationId, businessId, memberId) {
    const response = await apiClient.get(
      getMemberPath(organizationId, businessId, memberId),
    );
    return response.data.data;
  },

  async assignMember(organizationId, businessId, request) {
    const response = await apiClient.post(
      getBasePath(organizationId, businessId),
      request,
    );
    return response.data.data;
  },

  async updateMember(organizationId, businessId, memberId, request) {
    const response = await apiClient.put(
      getMemberPath(organizationId, businessId, memberId),
      request,
    );
    return response.data.data;
  },

  async unassignMember(organizationId, businessId, memberId) {
    const response = await apiClient.delete(
      getMemberPath(organizationId, businessId, memberId),
    );
    return response.data;
  },
};

export default businessMemberService;
