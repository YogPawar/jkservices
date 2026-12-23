import api from "../../../api/client";

const validateId = (value, name) => {
  if (value === null || value === undefined || value === "") {
    throw new Error(`${name} is required`);
  }
};

export async function createWorkEntry(businessId, request) {
  validateId(businessId, "Business ID");

  const response = await api.post(
    `/businesses/${encodeURIComponent(businessId)}/work-entries`,
    request,
  );

  return response.data;
}

export async function getBusinessWorkEntries(
  businessId,
  page = 0,
  size = 20,
  filters = {},
) {
  validateId(businessId, "Business ID");

  const params = {
    page,
    size,
  };

  if (filters.search?.trim()) {
    params.search = filters.search.trim();
  }

  if (filters.fromDate) {
    params.fromDate = filters.fromDate;
  }

  if (filters.toDate) {
    params.toDate = filters.toDate;
  }

  if (filters.minAmount !== "" && filters.minAmount != null) {
    params.minAmount = filters.minAmount;
  }

  if (filters.maxAmount !== "" && filters.maxAmount != null) {
    params.maxAmount = filters.maxAmount;
  }

  params.sortBy = filters.sortBy || "DATE_DESC";

  const response = await api.get(
    `/businesses/${encodeURIComponent(businessId)}/work-entries`,
    { params },
  );

  return response.data;
}

export async function getFarmerWorkHistory(
  businessId,
  farmerId,
  page = 0,
  size = 20,
) {
  validateId(businessId, "Business ID");
  validateId(farmerId, "Farmer ID");

  const response = await api.get(
    `/businesses/${encodeURIComponent(businessId)}/farmers/${encodeURIComponent(farmerId)}/work-entries`,
    {
      params: { page, size, sort: "workDate,desc" },
    },
  );

  return response.data;
}

export async function getWorkEntry(businessId, farmerId, workEntryId) {
  validateId(businessId, "Business ID");
  validateId(farmerId, "Farmer ID");
  validateId(workEntryId, "Work Entry ID");

  const response = await api.get(
    `/businesses/${encodeURIComponent(businessId)}/farmers/${encodeURIComponent(farmerId)}/work-entries/${encodeURIComponent(workEntryId)}`,
  );

  return response.data;
}
