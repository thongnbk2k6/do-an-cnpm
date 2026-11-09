import AppProviders from "./providers";
import AppRoutes from "./router";
import RouteErrorBoundary from "./RouteErrorBoundary";

export default function App() {
  return (
    <AppProviders>
      <RouteErrorBoundary><AppRoutes /></RouteErrorBoundary>
    </AppProviders>
  );
}
