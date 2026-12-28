import apiClient from "../../../api/client";

/**
 * Invoice API
 *
 * All requests use the shared Axios client.
 * The API client's base URL is expected to be /api/v1.
 */
const invoiceApi = {
  async createInvoice(businessId, request) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    if (!request) {
      throw new Error("Invoice request data is required.");
    }

    const response = await apiClient.post(
      `/businesses/${businessId}/invoices`,
      request,
    );

    return response.data?.data ?? response.data;
  },

  async updateInvoice(businessId, invoiceId, request) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    if (!invoiceId || Number(invoiceId) <= 0) {
      throw new Error("A valid invoice ID is required.");
    }

    if (!request) {
      throw new Error("Invoice request data is required.");
    }

    const response = await apiClient.put(
      `/businesses/${businessId}/invoices/${invoiceId}`,
      request,
    );

    return response.data?.data ?? response.data;
  },

  async getAvailableWorkItems(businessId, farmerId) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    if (!farmerId || Number(farmerId) <= 0) {
      throw new Error("A valid farmer ID is required.");
    }

    const response = await apiClient.get(
      `/businesses/${businessId}/invoices/available-work-items`,
      {
        params: { farmerId },
      },
    );

    const data = response.data?.data ?? response.data;

    return Array.isArray(data) ? data : [];
  },

  async getInvoices(businessId, filters = {}) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    const params = {
      page: filters.page ?? 0,
      size: filters.size ?? 10,
    };

    if (filters.customerId) {
      params.customerId = filters.customerId;
    }

    if (filters.status) {
      params.status = filters.status;
    }

    const response = await apiClient.get(`/businesses/${businessId}/invoices`, {
      params,
    });

    return response.data?.data ?? response.data;
  },

  async getInvoiceDetails(businessId, invoiceId) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    if (!invoiceId || Number(invoiceId) <= 0) {
      throw new Error("A valid invoice ID is required.");
    }

    const response = await apiClient.get(
      `/businesses/${businessId}/invoices/${invoiceId}`,
    );

    return response.data?.data ?? response.data;
  },

  async cancelInvoice(businessId, invoiceId, reason) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    if (!invoiceId || Number(invoiceId) <= 0) {
      throw new Error("A valid invoice ID is required.");
    }

    const normalizedReason = typeof reason === "string" ? reason.trim() : "";

    if (normalizedReason.length > 1000) {
      throw new Error("Cancellation reason cannot exceed 1000 characters.");
    }

    const response = await apiClient.patch(
      `/businesses/${businessId}/invoices/${invoiceId}/cancel`,
      {
        reason: normalizedReason || null,
      },
    );

    return response.data?.data ?? response.data;
  },

  async issueInvoice(businessId, invoiceId) {
    if (!businessId || Number(businessId) <= 0) {
      throw new Error("A valid business ID is required.");
    }

    if (!invoiceId || Number(invoiceId) <= 0) {
      throw new Error("A valid invoice ID is required.");
    }

    const response = await apiClient.post(
      `/businesses/${businessId}/invoices/${invoiceId}/issue`,
    );

    return response.data?.data ?? response.data;
  },
};

export default invoiceApi;
