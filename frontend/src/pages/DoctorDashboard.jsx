import { useNavigate, Link } from 'react-router-dom';
import {
    HeartPulse,
    LayoutDashboard,
    CalendarDays,
    Clock,
    UserRound,
    LogOut,
    Stethoscope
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
                <Link to="/" className="doctor-logo">
                    <HeartPulse size={28} />
                    <span>SlotSure</span>
                </Link>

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
                    <Link to="/doctor" className="doctor-nav-link active">
                        <LayoutDashboard size={19} />
                        Dashboard
                    </Link>

                    <Link to="/doctor/availability" className="doctor-nav-link">
                        <CalendarDays size={19} />
                        Manage Availability
                    </Link>

                    <div className="doctor-nav-link disabled">
                        <Clock size={19} />
                        Appointments
                        <span>Coming soon</span>
                    </div>

                    <div className="doctor-nav-link disabled">
                        <UserRound size={19} />
                        My Profile
                        <span>Coming soon</span>
                    </div>
                </nav>

                <button className="doctor-logout" onClick={handleLogout}>
                    <LogOut size={19} />
                    Logout
                </button>
            </aside>

            <main className="doctor-main">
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
                        <Link
                            to="/doctor/availability"
                            className="doctor-primary-button"
                        >
                            Manage Availability
                        </Link>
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
                        <Link to="/doctor/availability">
                            Set Availability →
                        </Link>
                    </article>

                    <article className="doctor-dashboard-card">
                        <Clock size={28} />
                        <h3>Appointments</h3>
                        <p>
                            View and manage patient appointments.
                        </p>
                        <span>Coming soon</span>
                    </article>

                    <article className="doctor-dashboard-card">
                        <UserRound size={28} />
                        <h3>My Profile</h3>
                        <p>
                            View your doctor account information.
                        </p>
                        <span>Coming soon</span>
                    </article>
                </section>
            </main>
        </div>
    );
}

export default DoctorDashboard;
