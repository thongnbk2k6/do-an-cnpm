import { useLocation, useNavigate } from "react-router-dom";
import { Tabs } from "../../../components/ui/misc/misc";

/** Header "Tài khoản" + tab Hồ sơ / Địa chỉ / Bảo mật (ACC-01~03 dùng chung 1 màn hình). */
export default function AccountTabs() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  return (
    <>
      <h1 className="h1">Tài khoản</h1>
      <Tabs
        value={pathname}
        onChange={navigate}
        items={[
          { value: "/account/profile", label: "Hồ sơ" },
          { value: "/account/addresses", label: "Địa chỉ" },
          { value: "/account/security", label: "Bảo mật" },
        ]}
      />
    </>
  );
}
