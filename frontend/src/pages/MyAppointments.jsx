import { useEffect, useState } from 'react';
import {
    CalendarDays,
    Clock,
    IndianRupee,
    XCircle
} from 'lucide-react';

import api from '../api/axiosConfig';
import './MyAppointments.css';

function MyAppointments() {
    const [appointments, setAppointments] = useState([]);
    const [status, setStatus] = useState('ALL');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [cancellingId, setCancellingId] = useState(null);

    // Load patient appointments.
    useEffect(() => {
        let ignore = false;

        const loadAppointments = async () => {
            try {
                const token = localStorage.getItem('token');

                const response = await api.get('/appointments/my', {
                    headers: {
                        Authorization: `Bearer ${token}`,
                    },
                });

                if (!ignore) {
                    setAppointments(response.data || []);
                }
            } catch (err) {
                if (!ignore) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load your appointments.'
                    );
                }
            } finally {
                if (!ignore) {
                    setLoading(false);
                }
            }
        };

        loadAppointments();

        return () => {
            ignore = true;
        };
    }, []);

    // Filter appointments by status.
    const filteredAppointments = status === 'ALL'
        ? appointments
        : appointments.filter(
            appointment => appointment.status === status
        );

    // Cancel an appointment.
    const handleCancel = async (appointmentId) => {
        const confirmed = window.confirm(
            'Are you sure you want to cancel this appointment?'
        );

        if (!confirmed) return;

        try {
            setCancellingId(appointmentId);
            setError('');
            setMessage('');

            const token = localStorage.getItem('token');

            await api.patch(
                `/appointments/${appointmentId}/cancel`,
                {},
                {
                    headers: {
                        Authorization: `Bearer ${token}`,
                    },
                }
            );

            setMessage('Appointment cancelled successfully.');

            // Refresh appointments after cancellation.
            const response = await api.get('/appointments/my', {
                headers: {
                    Authorization: `Bearer ${token}`,
                },
            });

            setAppointments(response.data || []);

        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to cancel this appointment.'
            );
        } finally {
            setCancellingId(null);
        }
    };

    return (
        <div className="my-appointments">

            <div className="appointments-heading">
                <div>
                    <h2>My Appointments</h2>
                    <p>View and manage your doctor appointments.</p>
                </div>
            </div>

            <div className="appointment-filters">
                {[
                    'ALL',
                    'BOOKED',
                    'ACCEPTED',
                    'COMPLETED',
                    'CANCELLED',
                    'REJECTED'
                ].map(item => (
                    <button
                        key={item}
                        className={status === item ? 'active' : ''}
                        onClick={() => setStatus(item)}
                    >
                        {item === 'ALL' ? 'All' : item}
                    </button>
                ))}
            </div>

            {message && (
                <div className="appointment-success">
                    {message}
                </div>
            )}

            {error && (
                <div className="appointment-error">
                    {error}
                </div>
            )}

            {loading ? (
                <p className="appointment-loading">
                    Loading appointments...
                </p>
            ) : filteredAppointments.length === 0 ? (
                <div className="no-appointments">
                    <CalendarDays size={42} />
                    <h3>No appointments found</h3>
                    <p>Your appointments will appear here.</p>
                </div>
            ) : (
                <div className="appointment-list">

                    {filteredAppointments.map(appointment => (
                        <div
                            className="appointment-card"
                            key={appointment.appointmentId}
                        >

                            <div className="appointment-card-header">
                                <div>
                                    <h3>{appointment.doctorName}</h3>
                                    <p>{appointment.specialization}</p>
                                </div>

                                <span
                                    className={`appointment-status ${appointment.status?.toLowerCase()}`}
                                >
                                    {appointment.status}
                                </span>
                            </div>

                            <div className="appointment-details">

                                <div>
                                    <CalendarDays size={18} />
                                    <span>
                                        {appointment.appointmentDate}
                                    </span>
                                </div>

                                <div>
                                    <Clock size={18} />
                                    <span>
                                        {appointment.startTime?.slice(0, 5)}
                                        {' - '}
                                        {appointment.endTime?.slice(0, 5)}
                                    </span>
                                </div>

                                <div>
                                    <IndianRupee size={18} />
                                    <span>
                                        {appointment.consultationFee}
                                    </span>
                                </div>

                            </div>

                            {['BOOKED', 'ACCEPTED'].includes(
                                appointment.status
                            ) && (
                                <button
                                    className="cancel-appointment-button"
                                    onClick={() => handleCancel(
                                        appointment.appointmentId
                                    )}
                                    disabled={
                                        cancellingId === appointment.appointmentId
                                    }
                                >
                                    <XCircle size={17} />

                                    {cancellingId === appointment.appointmentId
                                        ? 'Cancelling...'
                                        : 'Cancel Appointment'}
                                </button>
                            )}

                        </div>
                    ))}

                </div>
            )}

        </div>
    );
}

export default MyAppointments;
