import { useEffect } from "react";
import { BrowserRouter as Router } from "react-router-dom";
import { Toaster, toast } from "react-hot-toast";
import { useSWRConfig } from "swr";
import LayoutRoute from "./LayoutRoute";
import ScrollToTop from "./components/ScrollToTop";
import {
  AUTH_EXPIRED_EVENT,
  type AuthExpiredDetail,
  isScopedCacheKey,
} from "./utils/auth";

function SessionExpiredListener() {
  const { mutate } = useSWRConfig();

  useEffect(() => {
    const handleExpired = (event: Event) => {
      const customEvent = event as CustomEvent<AuthExpiredDetail>;
      const scope = customEvent.detail?.scope ?? "client";
      const message =
        customEvent.detail?.message ||
        "Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại.";

      void mutate((key) => isScopedCacheKey(key, scope), undefined, {
        revalidate: false,
      });
      toast.error(message, { id: `auth-expired-${scope}` });
    };

    window.addEventListener(AUTH_EXPIRED_EVENT, handleExpired);
    return () => {
      window.removeEventListener(AUTH_EXPIRED_EVENT, handleExpired);
    };
  }, [mutate]);

  return null;
}

function App() {
  return (
    <Router>
      <SessionExpiredListener />
      <Toaster position="top-right" />
      <ScrollToTop />
      <LayoutRoute />
    </Router>
  );
}

export default App;
