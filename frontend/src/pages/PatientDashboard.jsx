import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';

import {
  HeartPulse,
  LayoutDashboard,
  Search,
  CalendarDays,
  UserRound,
  LogOut,
} from 'lucide-react';

import './PatientDashboard.css';

function PatientDashboard() {
  const navigate = useNavigate();
  const user = JSON.parse(localStorage.getItem('user') || '{}');

  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    navigate('/login');
  };

  return (
    <div className="patient-dashboard">
      <aside className="patient-sidebar">
        <Link to="/" className="patient-logo">
          <HeartPulse size={30} />
          <span>SlotSure</span>
        </Link>

        <p className="sidebar-label">MENU</p>

        <nav className="sidebar-nav">
          <NavLink
            to="/patient"
            end
            className={({ isActive }) =>
              isActive ? 'sidebar-link active' : 'sidebar-link'
            }
          >
            <LayoutDashboard size={19} />
            Dashboard
          </NavLink>

          <NavLink
            to="/patient/doctors"
            className={({ isActive }) =>
              isActive ? 'sidebar-link active' : 'sidebar-link'
            }
          >
            <Search size={19} />
            Find Doctors
          </NavLink>

          <NavLink
            to="/patient/appointments"
            className={({ isActive }) =>
              isActive ? 'sidebar-link active' : 'sidebar-link'
            }
          >
            <CalendarDays size={19} />
            My Appointments
          </NavLink>

          <NavLink
            to="/patient/profile"
            className={({ isActive }) =>
              isActive ? 'sidebar-link active' : 'sidebar-link'
            }
          >
            <UserRound size={19} />
            My Profile
          </NavLink>
        </nav>

        <button className="sidebar-logout" onClick={handleLogout}>
          <LogOut size={19} />
          Logout
        </button>
      </aside>

      <main className="patient-main">
        <header className="patient-header">
          <div>
            <h2>Patient Portal</h2>
            <p>Manage your healthcare in one place.</p>
          </div>

          <div className="patient-avatar">
            {(user.fullName || 'P').charAt(0).toUpperCase()}
          </div>
        </header>

        <Outlet />
      </main>
    </div>
  );
}

export function PatientDashboardHome() {
  const user = JSON.parse(localStorage.getItem('user') || '{}');

  return (
    <>
      <section className="patient-welcome">
        <div>
          <span>WELCOME TO SLOTSURE</span>
          <h1>Hello, {user.fullName || 'Patient'}!</h1>
          <p>
            Take control of your health. Find trusted doctors
            and manage your appointments easily.
          </p>
        </div>

        <HeartPulse size={95} />
      </section>

      <section className="patient-stats">
        <Link to="/patient/appointments" className="patient-stat-card">
          <div className="stat-icon">
            <CalendarDays size={25} />
          </div>
          <h3>My Appointments</h3>
          <p>Manage your bookings</p>
        </Link>

        <Link to="/patient/doctors" className="patient-stat-card">
          <div className="stat-icon">
            <Search size={25} />
          </div>
          <h3>Find Doctors</h3>
          <p>Explore available specialists</p>
        </Link>

        <article className="patient-stat-card">
          <div className="stat-icon">
            <HeartPulse size={25} />
          </div>
          <h3>Healthcare</h3>
          <p>Your health, our priority</p>
        </article>
      </section>

      <section className="patient-quick-actions">
        <h2>Quick Actions</h2>

        <div className="quick-action-grid">
          <Link to="/patient/doctors" className="quick-action-card">
            <Search size={28} />
            <h3>Find a Doctor</h3>
            <p>Search doctors by specialization.</p>
          </Link>

          <Link to="/patient/doctors" className="quick-action-card">
            <CalendarDays size={28} />
            <h3>Book Appointment</h3>
            <p>Choose a doctor and available slot.</p>
          </Link>

          <Link to="/patient/appointments" className="quick-action-card">
            <CalendarDays size={28} />
            <h3>View Appointments</h3>
            <p>Check your upcoming appointments.</p>
          </Link>
        </div>
      </section>
    </>
  );
}

export default PatientDashboard;
