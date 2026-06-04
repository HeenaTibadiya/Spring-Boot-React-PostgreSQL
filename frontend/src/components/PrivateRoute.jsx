import { Navigate, Outlet } from "react-router-dom";
import Header from "./Header";
import useAuthStore from "../store/authStore";

const PrivateRoute = () => {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated);

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div className="min-h-screen bg-slate-100">
      <Header />
      <Outlet />
    </div>
  );
};

export default PrivateRoute;
