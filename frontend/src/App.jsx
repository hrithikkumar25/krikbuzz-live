import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import Layout from './components/Layout';
import HomePage from './pages/HomePage';
import LoginPage from './pages/LoginPage';
import SignupPage from './pages/SignupPage';
import MatchCentrePage from './pages/MatchCentrePage';
import CommentaryPage from './pages/CommentaryPage';
import ScorecardPage from './pages/ScorecardPage';
import StatsPage from './pages/StatsPage';
import PredictionsPage from './pages/PredictionsPage';
import LeaderboardPage from './pages/LeaderboardPage';
import FanZonePage from './pages/FanZonePage';
import RoarMeterPage from './pages/RoarMeterPage';
import CommentaryBattlePage from './pages/CommentaryBattlePage';
import TimeMachinePage from './pages/TimeMachinePage';
import InsightsPage from './pages/InsightsPage';
import AskMatchPage from './pages/AskMatchPage';
import ProfilePage from './pages/ProfilePage';
import AdminPage from './pages/AdminPage';

export default function App() {
  return (
    <AuthProvider>
      <ToastProvider>
        <BrowserRouter>
          <Layout>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/signup" element={<SignupPage />} />
            <Route path="/matches/:id" element={<MatchCentrePage />} />
            <Route path="/matches/:id/commentary" element={<CommentaryPage />} />
            <Route path="/matches/:id/scorecard" element={<ScorecardPage />} />
            <Route path="/matches/:id/stats" element={<StatsPage />} />
            <Route path="/matches/:id/predictions" element={<PredictionsPage />} />
            <Route path="/leaderboard" element={<LeaderboardPage />} />
            <Route path="/matches/:id/fanzone" element={<FanZonePage />} />
            <Route path="/matches/:id/roar" element={<RoarMeterPage />} />
            <Route path="/matches/:id/battle" element={<CommentaryBattlePage />} />
            <Route path="/matches/:id/timemachine" element={<TimeMachinePage />} />
            <Route path="/matches/:id/insights" element={<InsightsPage />} />
            <Route path="/matches/:id/ask" element={<AskMatchPage />} />
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/admin" element={<AdminPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Layout>
      </BrowserRouter>
      </ToastProvider>
    </AuthProvider>
  );
}
