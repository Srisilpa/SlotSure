import { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';

import {
    HeartPulse,
    LayoutDashboard,
    Users,
    Stethoscope,
    CalendarDays,
    LogOut,
    RefreshCw,
    Clock,
    CheckCircle,
    XCircle,
    UserRound,
} from 'lucide-react';

import api from '../api/axiosConfig';
import './AdminDashboard.css';

// Shared Admin Layout
function AdminDashboard() {
    const navigate = useNavigate();
    const user = JSON.parse(localStorage.getItem('user') || '{}');

    const handleLogout = () => {
        localStorage.removeItem('token');
        localStorage.removeItem('user');
        navigate('/login');
    };

    return (
        <div className="admin-layout">
            <aside className="admin-sidebar">
                <NavLink to="/admin" className="admin-logo">
                    <HeartPulse size={28} />
                    <span>SlotSure</span>
                </NavLink>

                <div className="admin-user">
                    <div className="admin-avatar">
                        <UserRound size={24} />
                    </div>

                    <div>
                        <h3>{user.fullName || 'Administrator'}</h3>
                        <p>Administrator</p>
                    </div>
                </div>

                <nav className="admin-navigation">
                    <NavLink
                        to="/admin"
                        end
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <LayoutDashboard size={19} />
                        Dashboard
                    </NavLink>

                    <NavLink
                        to="/admin/doctors"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <Stethoscope size={19} />
                        Manage Doctors
                    </NavLink>

                    <NavLink
                        to="/admin/patients"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <Users size={19} />
                        Manage Patients
                    </NavLink>

                    <NavLink
                        to="/admin/appointments"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <CalendarDays size={19} />
                        Appointments
                    </NavLink>
                </nav>

                <button
                    className="admin-logout"
                    onClick={handleLogout}
                >
                    <LogOut size={19} />
                    Logout
                </button>
            </aside>

            <main className="admin-main">
                <Outlet />
            </main>
        </div>
    );
}


// Admin Dashboard Home
export function AdminDashboardHome() {
    const [stats, setStats] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    // Initial dashboard data loading
    useEffect(() => {
        let isMounted = true;

        const loadDashboard = async () => {
            try {
                const response = await api.get('/admin/dashboard');

                if (isMounted) {
                    setStats(response.data);
                    setError('');
                }
            } catch (err) {
                if (isMounted) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load dashboard statistics.'
                    );
                }
            } finally {
                if (isMounted) {
                    setLoading(false);
                }
            }
        };

        loadDashboard();

        return () => {
            isMounted = false;
        };
    }, []);

    // Manual refresh
    const fetchDashboard = async () => {
        try {
            setLoading(true);
            setError('');

            const response = await api.get('/admin/dashboard');
            setStats(response.data);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to load dashboard statistics.'
            );
        } finally {
            setLoading(false);
        }
    };

    const statCards = stats
        ? [
              {
                  title: 'Total Patients',
                  value: stats.totalPatients,
                  icon: Users,
                  color: 'blue',
              },
              {
                  title: 'Total Doctors',
                  value: stats.totalDoctors,
                  icon: Stethoscope,
                  color: 'purple',
              },
              {
                  title: 'Pending Doctors',
                  value: stats.pendingDoctors,
                  icon: Clock,
                  color: 'orange',
              },
              {
                  title: 'Approved Doctors',
                  value: stats.approvedDoctors,
                  icon: CheckCircle,
                  color: 'green',
              },
              {
                  title: 'Rejected Doctors',
                  value: stats.rejectedDoctors,
                  icon: XCircle,
                  color: 'red',
              },
              {
                  title: 'Total Appointments',
                  value: stats.totalAppointments,
                  icon: CalendarDays,
                  color: 'teal',
              },
          ]
        : [];

    const appointmentStats = stats
        ? [
              ['Booked', stats.bookedAppointments],
              ['Accepted', stats.acceptedAppointments],
              ['Rejected', stats.rejectedAppointments],
              ['Cancelled', stats.cancelledAppointments],
              ['Completed', stats.completedAppointments],
          ]
        : [];

    return (
        <>
            <div className="admin-page-header">
                <div>
                    <span className="admin-eyebrow">ADMIN PORTAL</span>
                    <h1>Dashboard Overview</h1>
                    <p>
                        Monitor and manage your SlotSure platform.
                    </p>
                </div>

                <button
                    className="admin-refresh-button"
                    onClick={fetchDashboard}
                    disabled={loading}
                >
                    <RefreshCw size={17} />
                    Refresh
                </button>
            </div>

            {loading && (
                <div className="admin-message">
                    Loading dashboard statistics...
                </div>
            )}

            {error && (
                <div className="admin-error">
                    {error}
                    <button onClick={fetchDashboard}>
                        Try again
                    </button>
                </div>
            )}

            {!loading && !error && stats && (
                <>
                    <section className="admin-stats-grid">
                        {statCards.map((card) => {
                            const Icon = card.icon;

                            return (
                                <article
                                    className="admin-stat-card"
                                    key={card.title}
                                >
                                    <div
                                        className={`admin-stat-icon ${card.color}`}
                                    >
                                        <Icon size={23} />
                                    </div>

                                    <div>
                                        <p>{card.title}</p>
                                        <h2>{card.value}</h2>
                                    </div>
                                </article>
                            );
                        })}
                    </section>

                    <section className="admin-appointments-section">
                        <div className="admin-section-heading">
                            <div>
                                <h2>Appointment Overview</h2>
                                <p>
                                    Summary of all appointment statuses.
                                </p>
                            </div>
                        </div>

                        <div className="admin-appointment-grid">
                            {appointmentStats.map(([label, value]) => (
                                <div
                                    className="admin-appointment-card"
                                    key={label}
                                >
                                    <span>{label}</span>
                                    <strong>{value}</strong>
                                </div>
                            ))}
                        </div>
                    </section>
                </>
            )}
        </>
    );
}

export default AdminDashboard;
