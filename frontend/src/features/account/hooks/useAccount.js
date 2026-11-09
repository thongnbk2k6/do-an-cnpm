import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { accountApi } from "../../../api/accountApi";
import { useToast } from "../../../components/ui/Toast/ToastContext";

export function useProfile(enabled = true) {
  return useQuery({ queryKey: ["me"], queryFn: accountApi.getProfile, enabled });
}

export function useAddresses(enabled = true) {
  return useQuery({ queryKey: ["addresses"], queryFn: accountApi.listAddresses, enabled });
}

export function useAddressActions() {
  const qc = useQueryClient();
  const toast = useToast();
  const done = (msg) => () => {
    qc.invalidateQueries({ queryKey: ["addresses"] });
    if (msg) toast.success(msg);
  };
  const onError = (e) => toast.error(e.message);
  return {
    create: useMutation({ mutationFn: accountApi.createAddress, onSuccess: done("Đã thêm địa chỉ"), onError }),
    update: useMutation({ mutationFn: ({ id, data }) => accountApi.updateAddress(id, data), onSuccess: done("Đã lưu địa chỉ"), onError }),
    remove: useMutation({ mutationFn: accountApi.deleteAddress, onSuccess: done("Đã xóa địa chỉ"), onError }),
  };
}
