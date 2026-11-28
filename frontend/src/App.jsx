import { Route, Routes } from 'react-router-dom';
import AppLayout from './components/AppLayout.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import AssistantPage from './pages/AssistantPage.jsx';
import LandingPage from './pages/LandingPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import MarketplacePage from './pages/MarketplacePage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import RegisterChoicePage from './pages/RegisterChoicePage.jsx';
import RegisterStudentPage from './pages/RegisterStudentPage.jsx';
import RegisterVendorPage from './pages/RegisterVendorPage.jsx';
import ServiceDetailsPage from './pages/ServiceDetailsPage.jsx';
import StudentBookingsPage from './pages/StudentBookingsPage.jsx';
import StudentDashboardPage from './pages/StudentDashboardPage.jsx';
import VendorDashboardPage from './pages/VendorDashboardPage.jsx';

export default function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<LandingPage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterChoicePage />} />
        <Route path="register/student" element={<RegisterStudentPage />} />
        <Route path="register/vendor" element={<RegisterVendorPage />} />
        <Route path="marketplace" element={<MarketplacePage />} />
        <Route path="services/:id" element={<ServiceDetailsPage />} />

        <Route
          path="student"
          element={
            <ProtectedRoute roles={['STUDENT']}>
              <StudentDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="student/bookings"
          element={
            <ProtectedRoute roles={['STUDENT']}>
              <StudentBookingsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="student/assistant"
          element={
            <ProtectedRoute roles={['STUDENT']}>
              <AssistantPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="vendor"
          element={
            <ProtectedRoute roles={['VENDOR']}>
              <VendorDashboardPage />
            </ProtectedRoute>
          }
        />

        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
