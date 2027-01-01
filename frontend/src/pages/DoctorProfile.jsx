import { useEffect, useState } from 'react';
import {
    UserRound,
    Mail,
    Stethoscope,
    GraduationCap,
    BriefcaseBusiness,
    IndianRupee,
    Save,
    Edit3,
    X,
    ShieldCheck,
    CheckCircle,
    Clock,
    XCircle,
} from 'lucide-react';

import api from '../api/axiosConfig';
import './DoctorProfile.css';

function DoctorProfile() {
    const [profile, setProfile] = useState(null);

    const [formData, setFormData] = useState({
        fullName: '',
        specialization: '',
        qualification: '',
        experience: '',
        consultationFee: '',
    });

    const [editing, setEditing] = useState(false);
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');

    useEffect(() => {
        let ignore = false;

        const loadProfile = async () => {
            try {
                const response = await api.get('/doctor/profile');

                if (!ignore) {
                    setProfile(response.data);
                    setFormData({
                        fullName: response.data.fullName || '',
                        specialization: response.data.specialization || '',
                        qualification: response.data.qualification || '',
                        experience: response.data.experience ?? '',
                        consultationFee: response.data.consultationFee ?? '',
                    });
                }
            } catch (err) {
                if (!ignore) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load your profile.'
                    );
                }
            } finally {
                if (!ignore) {
                    setLoading(false);
                }
            }
        };

        loadProfile();

        return () => {
            ignore = true;
        };
    }, []);

    const handleChange = (event) => {
        const { name, value } = event.target;

        setFormData(previous => ({
            ...previous,
            [name]: value,
        }));
    };

    const startEditing = () => {
        setEditing(true);
        setError('');
        setMessage('');
    };

    const handleSave = async (event) => {
        event.preventDefault();

        if (
            !formData.fullName.trim() ||
            !formData.specialization.trim() ||
            !formData.qualification.trim()
        ) {
            setError('Please fill in all required fields.');
            return;
        }

        if (
            formData.experience === '' ||
            !Number.isInteger(Number(formData.experience)) ||
            Number(formData.experience) < 0
        ) {
            setError('Please enter a valid experience in years.');
            return;
        }

        if (
            formData.consultationFee === '' ||
            !Number.isFinite(Number(formData.consultationFee)) ||
            Number(formData.consultationFee) <= 0
        ) {
            setError('Consultation fee must be greater than zero.');
            return;
        }

        try {
            setSaving(true);
            setError('');
            setMessage('');

            const response = await api.put('/doctor/profile', {
                fullName: formData.fullName.trim(),
                specialization: formData.specialization.trim(),
                qualification: formData.qualification.trim(),
                experience: Number(formData.experience),
                consultationFee: Number(formData.consultationFee),
            });

            setProfile(response.data);

            setFormData({
                fullName: response.data.fullName || '',
                specialization: response.data.specialization || '',
                qualification: response.data.qualification || '',
                experience: response.data.experience ?? '',
                consultationFee: response.data.consultationFee ?? '',
            });

            setEditing(false);
            setMessage('Your profile has been updated successfully.');
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to update your profile.'
            );
        } finally {
            setSaving(false);
        }
    };

    const handleCancel = () => {
        setFormData({
            fullName: profile.fullName || '',
            specialization: profile.specialization || '',
            qualification: profile.qualification || '',
            experience: profile.experience ?? '',
            consultationFee: profile.consultationFee ?? '',
        });

        setEditing(false);
        setError('');
        setMessage('');
    };

    if (loading) {
        return <div className="doctor-profile-loading">Loading your profile...</div>;
    }

    if (!profile) {
        return (
            <div className="doctor-profile-error">
                {error || 'Profile not found.'}
            </div>
        );
    }

    const initials = (profile.fullName || 'Doctor')
        .split(' ')
        .filter(Boolean)
        .map(part => part[0])
        .slice(0, 2)
        .join('')
        .toUpperCase();

    const statusDetails = {
        APPROVED: {
            icon: <CheckCircle size={17} />,
            label: 'Approved',
            className: 'approved',
        },
        PENDING: {
            icon: <Clock size={17} />,
            label: 'Pending Approval',
            className: 'pending',
        },
        REJECTED: {
            icon: <XCircle size={17} />,
            label: 'Rejected',
            className: 'rejected',
        },
    };

    const status = statusDetails[profile.status] || statusDetails.PENDING;

    return (
        <div className="doctor-profile">
            <div className="doctor-profile-heading">
                <div>
                    <span className="doctor-profile-eyebrow">
                        ACCOUNT SETTINGS
                    </span>
                    <h2>My Profile</h2>
                    <p>Manage your professional information and account details.</p>
                </div>

                {!editing && (
                    <button
                        type="button"
                        className="doctor-edit-profile-button"
                        onClick={startEditing}
                    >
                        <Edit3 size={18} />
                        Edit Profile
                    </button>
                )}
            </div>

            {message && (
                <div className="doctor-profile-success">
                    <ShieldCheck size={19} />
                    {message}
                </div>
            )}

            {error && (
                <div className="doctor-profile-error">
                    {error}
                </div>
            )}

            <div className="doctor-profile-layout">
                <section className="doctor-profile-card">
                    <div className="doctor-profile-cover"></div>

                    <div className="doctor-profile-main">
                        <div className="doctor-profile-avatar-wrapper">
                            <div className="doctor-profile-avatar">
                                {initials || <UserRound size={42} />}
                            </div>
                        </div>

                        <div className="doctor-profile-user-heading">
                            <h3>{profile.fullName}</h3>
                            <p>{profile.specialization || 'Doctor'}</p>
                            <span className={`doctor-status-badge ${status.className}`}>
                                {status.icon}
                                {status.label}
                            </span>
                        </div>

                        <div className="doctor-profile-divider"></div>

                        {editing ? (
                            <form onSubmit={handleSave}>
                                <div className="doctor-profile-section-heading">
                                    <h4>Professional Information</h4>
                                    <p>Update your professional details below.</p>
                                </div>

                                <div className="doctor-profile-form-grid">
                                    <div className="doctor-profile-form-group">
                                        <label htmlFor="doctorFullName">Full Name</label>
                                        <div className="doctor-profile-input-wrapper">
                                            <UserRound size={19} />
                                            <input
                                                id="doctorFullName"
                                                name="fullName"
                                                value={formData.fullName}
                                                onChange={handleChange}
                                                maxLength={100}
                                                required
                                            />
                                        </div>
                                    </div>

                                    <div className="doctor-profile-form-group">
                                        <label htmlFor="doctorEmail">Email Address</label>
                                        <div className="doctor-profile-input-wrapper disabled">
                                            <Mail size={19} />
                                            <input
                                                id="doctorEmail"
                                                type="email"
                                                value={profile.email || ''}
                                                disabled
                                            />
                                        </div>
                                        <small>Email address cannot be changed here.</small>
                                    </div>

                                    <div className="doctor-profile-form-group">
                                        <label htmlFor="specialization">Specialization</label>
                                        <div className="doctor-profile-input-wrapper">
                                            <Stethoscope size={19} />
                                            <input
                                                id="specialization"
                                                name="specialization"
                                                value={formData.specialization}
                                                onChange={handleChange}
                                                maxLength={100}
                                                required
                                            />
                                        </div>
                                    </div>

                                    <div className="doctor-profile-form-group">
                                        <label htmlFor="qualification">Qualification</label>
                                        <div className="doctor-profile-input-wrapper">
                                            <GraduationCap size={19} />
                                            <input
                                                id="qualification"
                                                name="qualification"
                                                value={formData.qualification}
                                                onChange={handleChange}
                                                maxLength={150}
                                                required
                                            />
                                        </div>
                                    </div>

                                    <div className="doctor-profile-form-group">
                                        <label htmlFor="experience">Experience (Years)</label>
                                        <div className="doctor-profile-input-wrapper">
                                            <BriefcaseBusiness size={19} />
                                            <input
                                                id="experience"
                                                type="number"
                                                name="experience"
                                                min="0"
                                                step="1"
                                                value={formData.experience}
                                                onChange={handleChange}
                                                required
                                            />
                                        </div>
                                    </div>

                                    <div className="doctor-profile-form-group">
                                        <label htmlFor="consultationFee">
                                            Consultation Fee (₹)
                                        </label>
                                        <div className="doctor-profile-input-wrapper">
                                            <IndianRupee size={19} />
                                            <input
                                                id="consultationFee"
                                                type="number"
                                                name="consultationFee"
                                                min="0.01"
                                                step="0.01"
                                                value={formData.consultationFee}
                                                onChange={handleChange}
                                                required
                                            />
                                        </div>
                                    </div>
                                </div>

                                <div className="doctor-profile-actions">
                                    <button
                                        type="submit"
                                        className="doctor-save-profile-button"
                                        disabled={saving}
                                    >
                                        <Save size={18} />
                                        {saving ? 'Saving...' : 'Save Changes'}
                                    </button>

                                    <button
                                        type="button"
                                        className="doctor-cancel-edit-button"
                                        onClick={handleCancel}
                                        disabled={saving}
                                    >
                                        <X size={18} />
                                        Cancel
                                    </button>
                                </div>
                            </form>
                        ) : (
                            <>
                                <div className="doctor-profile-section-heading">
                                    <h4>Professional Information</h4>
                                    <p>Your registered professional details.</p>
                                </div>

                                <div className="doctor-profile-information">
                                    <div className="doctor-profile-info-row">
                                        <div className="doctor-profile-info-icon">
                                            <UserRound size={20} />
                                        </div>
                                        <div>
                                            <span>Full Name</span>
                                            <strong>{profile.fullName}</strong>
                                        </div>
                                    </div>

                                    <div className="doctor-profile-info-row">
                                        <div className="doctor-profile-info-icon">
                                            <Mail size={20} />
                                        </div>
                                        <div>
                                            <span>Email Address</span>
                                            <strong>{profile.email}</strong>
                                        </div>
                                    </div>

                                    <div className="doctor-profile-info-row">
                                        <div className="doctor-profile-info-icon">
                                            <Stethoscope size={20} />
                                        </div>
                                        <div>
                                            <span>Specialization</span>
                                            <strong>{profile.specialization}</strong>
                                        </div>
                                    </div>

                                    <div className="doctor-profile-info-row">
                                        <div className="doctor-profile-info-icon">
                                            <GraduationCap size={20} />
                                        </div>
                                        <div>
                                            <span>Qualification</span>
                                            <strong>{profile.qualification}</strong>
                                        </div>
                                    </div>

                                    <div className="doctor-profile-info-row">
                                        <div className="doctor-profile-info-icon">
                                            <BriefcaseBusiness size={20} />
                                        </div>
                                        <div>
                                            <span>Experience</span>
                                            <strong>{profile.experience} years</strong>
                                        </div>
                                    </div>

                                    <div className="doctor-profile-info-row">
                                        <div className="doctor-profile-info-icon">
                                            <IndianRupee size={20} />
                                        </div>
                                        <div>
                                            <span>Consultation Fee</span>
                                            <strong>₹{profile.consultationFee}</strong>
                                        </div>
                                    </div>
                                </div>
                            </>
                        )}
                    </div>
                </section>

                <aside className="doctor-profile-side-card">
                    <div className="doctor-profile-side-icon">
                        <ShieldCheck size={25} />
                    </div>

                    <h4>Your Account</h4>
                    <p>
                        Your professional information is securely managed
                        through your SlotSure doctor account.
                    </p>

                    <div className="doctor-profile-account-detail">
                        <span>Account Type</span>
                        <strong>Doctor</strong>
                    </div>

                    <div className="doctor-profile-account-detail">
                        <span>Doctor ID</span>
                        <strong>#{profile.id}</strong>
                    </div>

                    <div className="doctor-profile-account-detail">
                        <span>Approval Status</span>
                        <strong>{profile.status}</strong>
                    </div>

                    <div className="doctor-profile-account-detail">
                        <span>Account Status</span>
                        <strong>{profile.active ? 'Active' : 'Inactive'}</strong>
                    </div>
                </aside>
            </div>
        </div>
    );
}

export default DoctorProfile;
