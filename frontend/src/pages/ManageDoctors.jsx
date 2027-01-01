import { useEffect, useState } from 'react';

import {
    Search,
    RefreshCw,
    Stethoscope,
    UserRound,
    Eye,
    Check,
    X,
} from 'lucide-react';

import api from '../api/axiosConfig';
import './ManageDoctors.css';

function ManageDoctors() {
    const [doctors, setDoctors] = useState([]);
    const [search, setSearch] = useState('');
    const [status, setStatus] = useState('');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const [selectedDoctor, setSelectedDoctor] = useState(null);
    const [detailsLoading, setDetailsLoading] = useState(false);
    const [actionLoading, setActionLoading] = useState(null);
    const [actionError, setActionError] = useState('');

    const fetchDoctors = async () => {
        try {
            setLoading(true);
            setError('');

            const params = {};

            if (search.trim()) {
                params.search = search.trim();
            }

            if (status) {
                params.status = status;
            }

            const response = await api.get('/admin/doctors', {
                params,
            });

            setDoctors(response.data);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to load doctors.'
            );
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        let isMounted = true;

        const loadDoctors = async () => {
            try {
                const response = await api.get('/admin/doctors');

                if (isMounted) {
                    setDoctors(response.data);
                    setError('');
                }
            } catch (err) {
                if (isMounted) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load doctors.'
                    );
                }
            } finally {
                if (isMounted) {
                    setLoading(false);
                }
            }
        };

        loadDoctors();

        return () => {
            isMounted = false;
        };
    }, []);

    const handleSearch = (event) => {
        event.preventDefault();
        fetchDoctors();
    };

    const handleStatusChange = (event) => {
        setStatus(event.target.value);
    };

    const handleViewDetails = async (doctorId) => {
        try {
            setDetailsLoading(true);
            setActionError('');
            setSelectedDoctor(null);

            const response = await api.get(
                `/admin/doctors/manage/${doctorId}`
            );

            setSelectedDoctor(response.data);
        } catch (err) {
            setActionError(
                err.response?.data?.message ||
                'Unable to load doctor details.'
            );
        } finally {
            setDetailsLoading(false);
        }
    };

    const handleDoctorAction = async (doctor, action) => {
        const actionLabel = action === 'approve' ? 'approve' : 'reject';

        const confirmed = window.confirm(
            `Are you sure you want to ${actionLabel} ${doctor.fullName}?`
        );

        if (!confirmed) {
            return;
        }

        try {
            setActionLoading(doctor.doctorId);
            setActionError('');

            await api.patch(
                `/admin/doctors/${doctor.doctorId}/${action}`
            );

            await fetchDoctors();

            if (selectedDoctor?.doctorId === doctor.doctorId) {
                setSelectedDoctor(null);
            }

            alert(`Doctor ${actionLabel}d successfully.`);
        } catch (err) {
            setActionError(
                err.response?.data?.message ||
                `Unable to ${actionLabel} doctor.`
            );
        } finally {
            setActionLoading(null);
        }
    };

    return (
        <div className="manage-doctors-page">
            <div className="manage-doctors-header">
                <div>
                    <span className="admin-eyebrow">ADMIN PORTAL</span>
                    <h1>Manage Doctors</h1>
                    <p>View and manage registered doctors.</p>
                </div>

                <button
                    className="admin-refresh-button"
                    onClick={fetchDoctors}
                    disabled={loading}
                >
                    <RefreshCw size={17} />
                    Refresh
                </button>
            </div>

            <form
                className="doctor-search-bar"
                onSubmit={handleSearch}
            >
                <div className="doctor-search-input">
                    <Search size={19} />

                    <input
                        type="text"
                        placeholder="Search by name, email or specialization..."
                        value={search}
                        onChange={(event) => setSearch(event.target.value)}
                    />
                </div>

                <select
                    value={status}
                    onChange={handleStatusChange}
                >
                    <option value="">All Statuses</option>
                    <option value="PENDING">Pending</option>
                    <option value="APPROVED">Approved</option>
                    <option value="REJECTED">Rejected</option>
                </select>

                <button type="submit" className="doctor-search-button">
                    Search
                </button>
            </form>

            {error && (
                <div className="admin-error">
                    {error}
                    <button onClick={fetchDoctors}>Try again</button>
                </div>
            )}

            {actionError && (
                <div className="admin-error">
                    {actionError}
                    <button onClick={() => setActionError('')}>
                        Dismiss
                    </button>
                </div>
            )}

            {loading ? (
                <div className="admin-message">
                    Loading doctors...
                </div>
            ) : !error && doctors.length === 0 ? (
                <div className="doctors-empty-state">
                    <Stethoscope size={40} />
                    <h3>No doctors found</h3>
                    <p>Try changing your search or status filter.</p>
                </div>
            ) : !error ? (
                <>
                    <div className="doctors-result-count">
                        Showing {doctors.length} doctor(s)
                    </div>

                    <div className="doctors-table-wrapper">
                        <table className="doctors-table">
                            <thead>
                                <tr>
                                    <th>Doctor</th>
                                    <th>Specialization</th>
                                    <th>Qualification</th>
                                    <th>Experience</th>
                                    <th>Consultation Fee</th>
                                    <th>Status</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>

                            <tbody>
                                {doctors.map((doctor) => (
                                    <tr key={doctor.doctorId}>
                                        <td>
                                            <div className="doctor-name-cell">
                                                <div className="doctor-table-avatar">
                                                    <UserRound size={20} />
                                                </div>

                                                <div>
                                                    <strong>{doctor.fullName}</strong>
                                                    <span>{doctor.email}</span>
                                                </div>
                                            </div>
                                        </td>

                                        <td>{doctor.specialization || '-'}</td>
                                        <td>{doctor.qualification || '-'}</td>

                                        <td>
                                            {doctor.experience ?? 0} years
                                        </td>

                                        <td>
                                            {doctor.consultationFee != null
                                                ? `₹${doctor.consultationFee}`
                                                : '-'}
                                        </td>

                                        <td>
                                            <span
                                                className={`doctor-status ${doctor.status?.toLowerCase()}`}
                                            >
                                                {doctor.status}
                                            </span>
                                        </td>

                                        <td>
                                            <div className="doctor-action-buttons">
                                                <button
                                                    className="doctor-view-button"
                                                    title="View details"
                                                    onClick={() =>
                                                        handleViewDetails(doctor.doctorId)
                                                    }
                                                >
                                                    <Eye size={16} />
                                                </button>

                                                {doctor.status === 'PENDING' && (
                                                    <>
                                                        <button
                                                            className="doctor-approve-button"
                                                            title="Approve doctor"
                                                            disabled={actionLoading === doctor.doctorId}
                                                            onClick={() =>
                                                                handleDoctorAction(doctor, 'approve')
                                                            }
                                                        >
                                                            <Check size={16} />
                                                        </button>

                                                        <button
                                                            className="doctor-reject-button"
                                                            title="Reject doctor"
                                                            disabled={actionLoading === doctor.doctorId}
                                                            onClick={() =>
                                                                handleDoctorAction(doctor, 'reject')
                                                            }
                                                        >
                                                            <X size={16} />
                                                        </button>
                                                    </>
                                                )}
                                            </div>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </>
            ) : null}

            {(detailsLoading || selectedDoctor) && (
                <div className="doctor-modal-overlay">
                    <div className="doctor-details-modal">
                        <div className="doctor-modal-header">
                            <h2>Doctor Details</h2>

                            <button
                                onClick={() => setSelectedDoctor(null)}
                                disabled={detailsLoading}
                            >
                                <X size={21} />
                            </button>
                        </div>

                        {detailsLoading ? (
                            <p>Loading doctor details...</p>
                        ) : selectedDoctor && (
                            <>
                                <div className="doctor-details-content">
                                    <h3>{selectedDoctor.fullName}</h3>

                                    <p>
                                        <strong>Email:</strong>{' '}
                                        {selectedDoctor.email}
                                    </p>

                                    <p>
                                        <strong>Specialization:</strong>{' '}
                                        {selectedDoctor.specialization || '-'}
                                    </p>

                                    <p>
                                        <strong>Qualification:</strong>{' '}
                                        {selectedDoctor.qualification || '-'}
                                    </p>

                                    <p>
                                        <strong>Experience:</strong>{' '}
                                        {selectedDoctor.experience ?? 0} years
                                    </p>

                                    <p>
                                        <strong>Consultation Fee:</strong>{' '}
                                        {selectedDoctor.consultationFee != null
                                            ? `₹${selectedDoctor.consultationFee}`
                                            : '-'}
                                    </p>

                                    <p>
                                        <strong>Status:</strong>{' '}
                                        {selectedDoctor.status}
                                    </p>

                                    <p>
                                        <strong>Account Active:</strong>{' '}
                                        {selectedDoctor.active ? 'Yes' : 'No'}
                                    </p>

                                    <p>
                                        <strong>Account Enabled:</strong>{' '}
                                        {selectedDoctor.enabled ? 'Yes' : 'No'}
                                    </p>

                                    <p>
                                        <strong>Email Verified:</strong>{' '}
                                        {selectedDoctor.emailVerified ? 'Yes' : 'No'}
                                    </p>

                                    <p>
                                        <strong>Registered:</strong>{' '}
                                        {selectedDoctor.createdAt
                                            ? new Date(selectedDoctor.createdAt).toLocaleString()
                                            : '-'}
                                    </p>
                                </div>

                                {selectedDoctor.status === 'PENDING' && (
                                    <div className="doctor-modal-actions">
                                        <button
                                            className="doctor-approve-button"
                                            disabled={actionLoading === selectedDoctor.doctorId}
                                            onClick={() =>
                                                handleDoctorAction(selectedDoctor, 'approve')
                                            }
                                        >
                                            <Check size={16} />
                                            Approve
                                        </button>

                                        <button
                                            className="doctor-reject-button"
                                            disabled={actionLoading === selectedDoctor.doctorId}
                                            onClick={() =>
                                                handleDoctorAction(selectedDoctor, 'reject')
                                            }
                                        >
                                            <X size={16} />
                                            Reject
                                        </button>
                                    </div>
                                )}
                            </>
                        )}
                    </div>
                </div>
            )}
        </div>
    );
}

export default ManageDoctors;