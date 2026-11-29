import { useCallback, useEffect, useState } from "react";
import businessMemberService from "../api/businessMemberService";

export default function useBusinessMembers(organizationId, businessId) {
  const [members, setMembers] = useState([]);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const loadMembers = useCallback(async () => {
    if (!organizationId || !businessId) return;

    setLoading(true);
    setError("");

    try {
      const result = await businessMemberService.getMembers(
        organizationId,
        businessId,
      );
      setMembers(Array.isArray(result) ? result : []);
    } catch (err) {
      setError(
        err.response?.data?.detail ||
          err.response?.data?.message ||
          "Unable to load business members.",
      );
    } finally {
      setLoading(false);
    }
  }, [organizationId, businessId]);

  useEffect(() => {
    loadMembers();
  }, [loadMembers]);

  const assignMember = async (request) => {
    setSaving(true);
    setError("");

    try {
      await businessMemberService.assignMember(
        organizationId,
        businessId,
        request,
      );
      await loadMembers();
      return true;
    } catch (err) {
      setError(
        err.response?.data?.detail ||
          err.response?.data?.message ||
          "Unable to assign business member.",
      );
      return false;
    } finally {
      setSaving(false);
    }
  };

  const updateMember = async (memberId, request) => {
    setSaving(true);
    setError("");

    try {
      await businessMemberService.updateMember(
        organizationId,
        businessId,
        memberId,
        request,
      );
      await loadMembers();
      return true;
    } catch (err) {
      setError(
        err.response?.data?.detail ||
          err.response?.data?.message ||
          "Unable to update business member.",
      );
      return false;
    } finally {
      setSaving(false);
    }
  };

  const unassignMember = async (memberId) => {
    setSaving(true);
    setError("");

    try {
      await businessMemberService.unassignMember(
        organizationId,
        businessId,
        memberId,
      );
      await loadMembers();
      return true;
    } catch (err) {
      setError(
        err.response?.data?.detail ||
          err.response?.data?.message ||
          "Unable to remove business member.",
      );
      return false;
    } finally {
      setSaving(false);
    }
  };

  return {
    members,
    loading,
    saving,
    error,
    loadMembers,
    assignMember,
    updateMember,
    unassignMember,
  };
}
