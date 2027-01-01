import './App.css';

import { Routes, Route, Link } from 'react-router-dom';

import {
    HeartPulse,
    CalendarCheck,
    Clock,
    ShieldCheck,
    ArrowRight,
} from 'lucide-react';

import Login from './pages/Login';
import Register from './pages/Register';
import VerifyEmail from './pages/VerifyEmail';
import ForgotPassword from './pages/ForgotPassword';
import ResetPassword from './pages/ResetPassword';

import MyAppointments from './pages/MyAppointments';
import MyProfile from './pages/MyProfile';

import DoctorProfile from './pages/DoctorProfile';
import ManageAvailability from './pages/ManageAvailability';
import DoctorAppointments from './pages/DoctorAppointments';

import AdminDashboard, {
    AdminDashboardHome,
} from './pages/AdminDashboard';

import ManageDoctors from './pages/ManageDoctors';

import PatientDashboard, {
    PatientDashboardHome,
} from './pages/PatientDashboard';

import FindDoctors from './pages/FindDoctors';
import DoctorDetails from './pages/DoctorDetails';
import BookAppointment from './pages/BookAppointment';

import DoctorDashboard, {
    DoctorDashboardHome,
} from './pages/DoctorDashboard';


function Home() {
    return (
        <div className="app">
            <header className="navbar">
                <Link to="/" className="logo">
                    <HeartPulse size={30} />
                    <span>SlotSure</span>
                </Link>

                <nav>
                    <a href="#home">Home</a>
                    <a href="#services">Services</a>
                    <a href="#about">About</a>
                </nav>

                <div className="nav-actions">
                    <Link to="/login" className="login-btn">Login</Link>
                    <Link to="/login" className="register-btn">Get Started</Link>
                </div>
            </header>

            <main>
                <section className="hero" id="home">
                    <div className="hero-content">
                        <span className="tagline">
                            YOUR HEALTH, OUR PRIORITY
                        </span>

                        <h1>
                            Healthcare made
                            <span> simple and accessible.</span>
                        </h1>

                        <p>
                            Find trusted doctors, explore available appointment
                            slots and book your consultation with ease.
                        </p>

                        <Link to="/login" className="primary-btn">
                            Book an Appointment <ArrowRight size={18} />
                        </Link>

                        <div className="hero-features">
                            <span>
                                <ShieldCheck size={18} />
                                Trusted Doctors
                            </span>

                            <span>
                                <Clock size={18} />
                                Easy Scheduling
                            </span>
                        </div>
                    </div>

                    <div className="hero-visual">
                        <div className="medical-icon">
                            <HeartPulse size={110} />
                        </div>

                        <div className="floating-card">
                            <CalendarCheck size={25} />

                            <div>
                                <strong>Easy Booking</strong>
                                <p>Appointments made simple</p>
                            </div>
                        </div>
                    </div>
                </section>

                <section className="services" id="services">
                    <span className="section-tag">WHY SLOTSURE?</span>

                    <h2>Healthcare at your convenience</h2>

                    <p className="section-description">
                        Everything you need to manage your doctor appointments.
                    </p>

                    <div className="service-cards">
                        <article className="service-card">
                            <HeartPulse size={32} />
                            <h3>Find Doctors</h3>
                            <p>
                                Discover doctors across different specializations.
                            </p>
                        </article>

                        <article className="service-card">
                            <CalendarCheck size={32} />
                            <h3>Book Appointments</h3>
                            <p>
                                Choose available dates and appointment slots.
                            </p>
                        </article>

                        <article className="service-card">
                            <ShieldCheck size={32} />
                            <h3>Secure Platform</h3>
                            <p>
                                Your account and appointment information are protected.
                            </p>
                        </article>
                    </div>
                </section>
            </main>

            <footer>
                <p>© 2026 SlotSure. Your health, our priority.</p>
            </footer>
        </div>
    );
}


function App() {
    return (
        <Routes>
            <Route path="/" element={<Home />} />

            {/* Authentication */}
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
            <Route path="/verify-email" element={<VerifyEmail />} />
            <Route path="/forgot-password" element={<ForgotPassword />} />
            <Route path="/reset-password" element={<ResetPassword />} />

            {/* Patient Dashboard */}
            <Route path="/patient" element={<PatientDashboard />}>
                <Route index element={<PatientDashboardHome />} />
                <Route path="doctors" element={<FindDoctors />} />
                <Route path="doctors/:id" element={<DoctorDetails />} />
                <Route path="doctors/:id/book" element={<BookAppointment />} />
                <Route path="appointments" element={<MyAppointments />} />
                <Route path="profile" element={<MyProfile />} />
            </Route>

            {/* Doctor Dashboard */}
            <Route path="/doctor" element={<DoctorDashboard />}>
                <Route index element={<DoctorDashboardHome />} />
                <Route path="availability" element={<ManageAvailability />} />
                <Route path="appointments" element={<DoctorAppointments />} />
                <Route path="profile" element={<DoctorProfile />} />
            </Route>

            {/* Admin Dashboard */}
            <Route path="/admin" element={<AdminDashboard />}>
                <Route index element={<AdminDashboardHome />} />
                <Route path="doctors" element={<ManageDoctors />} />
            </Route>
        </Routes>
    );
}

export default App;