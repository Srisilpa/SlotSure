import { useNavigate, NavLink, Outlet } from 'react-router-dom';

import {
    HeartPulse,
    LayoutDashboard,
    CalendarDays,
    Clock,
    UserRound,
    LogOut,
    Stethoscope,
} from 'lucide-react';

import './DoctorDashboard.css';

function DoctorDashboard() {
    const navigate = useNavigate();
    const user = JSON.parse(localStorage.getItem('user') || '{}');

    const handleLogout = () => {
        localStorage.removeItem('token');
        localStorage.removeItem('user');
        navigate('/login');
    };

    return (
        <div className="doctor-dashboard">
            <aside className="doctor-sidebar">

                <NavLink to="/" className="doctor-logo">
                    <HeartPulse size={28} />
                    <span>SlotSure</span>
                </NavLink>

                <div className="doctor-sidebar-profile">
                    <div className="doctor-avatar">
                        <Stethoscope size={25} />
                    </div>

                    <div>
                        <h3>{user.fullName || 'Doctor'}</h3>
                        <p>Doctor Account</p>
                    </div>
                </div>

                <nav className="doctor-navigation">

                    <NavLink
                        to="/doctor"
                        end
                        className={({ isActive }) =>
                            `doctor-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <LayoutDashboard size={19} />
                        Dashboard
                    </NavLink>

                    <NavLink
                        to="/doctor/availability"
                        className={({ isActive }) =>
                            `doctor-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <CalendarDays size={19} />
                        Manage Availability
                    </NavLink>

                    <NavLink
                        to="/doctor/appointments"
                        className={({ isActive }) =>
                            `doctor-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <Clock size={19} />
                        Appointments
                    </NavLink>

                    <NavLink
                        to="/doctor/profile"
                        className={({ isActive }) =>
                            `doctor-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <UserRound size={19} />
                        My Profile
                    </NavLink>

                </nav>

                <button
                    className="doctor-logout"
                    onClick={handleLogout}
                >
                    <LogOut size={19} />
                    Logout
                </button>

            </aside>

            <main className="doctor-main">
                <Outlet />
            </main>
        </div>
    );
}

export function DoctorDashboardHome() {
    const user = JSON.parse(localStorage.getItem('user') || '{}');

    return (
        <>
            <header className="doctor-topbar">
                <div>
                    <h1>Doctor Dashboard</h1>
                    <p>Welcome back, {user.fullName || 'Doctor'}!</p>
                </div>
            </header>

            <section className="doctor-welcome-card">
                <div>
                    <span>DOCTOR PORTAL</span>

                    <h2>Manage your appointments with ease.</h2>

                    <p>
                        Set your available dates and consultation hours
                        so patients can book appointments with you.
                    </p>

                    <NavLink
                        to="/doctor/availability"
                        className="doctor-primary-button"
                    >
                        Manage Availability
                    </NavLink>
                </div>

                <div className="doctor-welcome-icon">
                    <CalendarDays size={75} />
                </div>
            </section>

            <section className="doctor-dashboard-cards">

                <article className="doctor-dashboard-card">
                    <CalendarDays size={28} />

                    <h3>Manage Availability</h3>

                    <p>
                        Add or update your working dates and time slots.
                    </p>

                    <NavLink to="/doctor/availability">
                        Set Availability →
                    </NavLink>
                </article>

                <article className="doctor-dashboard-card">
                    <Clock size={28} />

                    <h3>Appointments</h3>

                    <p>
                        View, accept, reject and manage patient appointments.
                    </p>

                    <NavLink to="/doctor/appointments">
                        View Appointments →
                    </NavLink>
                </article>

                <article className="doctor-dashboard-card">
                    <UserRound size={28} />

                    <h3>My Profile</h3>

                    <p>
                        View and update your professional information.
                    </p>

                    <NavLink to="/doctor/profile">
                        View Profile →
                    </NavLink>
                </article>

            </section>
        </>
    );
}

export default DoctorDashboard;
