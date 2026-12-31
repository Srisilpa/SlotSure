import { Link, useNavigate } from 'react-router-dom';
import {
  HeartPulse,
  LayoutDashboard,
  Search,
  CalendarDays,
  UserRound,
  LogOut,
  Clock,
  ShieldCheck,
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
          <a href="#dashboard" className="sidebar-link active">
            <LayoutDashboard size={19} />
            Dashboard
          </a>

		  <Link to="/patient/doctors" className="sidebar-link">
		    <Search size={19} />
		    Find Doctors
		  </Link>

          <a href="#appointments" className="sidebar-link">
            <CalendarDays size={19} />
            My Appointments
          </a>

          <a href="#profile" className="sidebar-link">
            <UserRound size={19} />
            My Profile
          </a>
        </nav>

        <button className="sidebar-logout" onClick={handleLogout}>
          <LogOut size={19} />
          Logout
        </button>
      </aside>

      <main className="patient-main" id="dashboard">
        <header className="patient-header">
          <div>
            <h2>Patient Dashboard</h2>
            <p>Manage your healthcare in one place.</p>
          </div>

          <div className="patient-avatar">
            {(user.fullName || 'P').charAt(0).toUpperCase()}
          </div>
        </header>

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
          <article className="patient-stat-card">
            <div className="stat-icon">
              <CalendarDays size={25} />
            </div>
            <h3>My Appointments</h3>
            <p>Manage your bookings</p>
          </article>

          <article className="patient-stat-card">
            <div className="stat-icon">
              <Search size={25} />
            </div>
            <h3>Find Doctors</h3>
            <p>Explore available specialists</p>
          </article>

          <article className="patient-stat-card">
            <div className="stat-icon">
              <ShieldCheck size={25} />
            </div>
            <h3>Secure Account</h3>
            <p>Your account is protected</p>
          </article>
        </section>

        <section className="patient-quick-actions">
          <h2>Quick Actions</h2>

          <div className="quick-action-grid">
            <div className="quick-action-card">
              <Search size={28} />
              <h3>Find a Doctor</h3>
              <p>Search doctors by specialization.</p>
            </div>

            <div className="quick-action-card">
              <CalendarDays size={28} />
              <h3>Book Appointment</h3>
              <p>Choose a doctor and available slot.</p>
            </div>

            <div className="quick-action-card">
              <Clock size={28} />
              <h3>View Appointments</h3>
              <p>Check your upcoming appointments.</p>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}

export default PatientDashboard;
