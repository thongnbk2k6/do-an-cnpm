import { Component } from "react";
import { useLocation } from "react-router-dom";

class ErrorBoundary extends Component {
  state = { error: null };

  static getDerivedStateFromError(error) {
    return { error };
  }

  componentDidCatch(error, info) {
    console.error("Không thể hiển thị trang:", error, info.componentStack);
  }

  componentDidUpdate(previousProps) {
    if (this.state.error && previousProps.locationKey !== this.props.locationKey) {
      this.setState({ error: null });
    }
  }

  render() {
    if (this.state.error) {
      return (
        <main role="alert" style={{ maxWidth: 560, margin: "80px auto", padding: 24, textAlign: "center" }}>
          <h1>Không thể tải trang</h1>
          <p>Trang có thể đã được cập nhật hoặc xảy ra lỗi kết nối. Vui lòng tải lại để tiếp tục.</p>
          <button type="button" onClick={() => window.location.reload()} style={{ marginTop: 20 }}>Tải lại trang</button>
        </main>
      );
    }
    return this.props.children;
  }
}

export default function RouteErrorBoundary({ children }) {
  const location = useLocation();
  return <ErrorBoundary locationKey={location.key}>{children}</ErrorBoundary>;
}
