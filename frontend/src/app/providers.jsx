import { useState } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter } from "react-router-dom";
import { AuthProvider } from "../features/auth/AuthContext";
import { ToastProvider } from "../components/ui/Toast/ToastContext";

const createQueryClient = () =>
  new QueryClient({
  defaultOptions: {
    queries: {
      retry: (count, err) => err?.status >= 500 && count < 2,
      refetchOnWindowFocus: false,
      staleTime: 30 * 1000,
    },
  },
  });

/** Thứ tự: Router -> Query -> Auth (dùng queryClient) -> Toast (dùng Link). */
export default function AppProviders({ children }) {
  const [queryClient] = useState(createQueryClient);
  return (
    <BrowserRouter>
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <ToastProvider>{children}</ToastProvider>
        </AuthProvider>
      </QueryClientProvider>
    </BrowserRouter>
  );
}
