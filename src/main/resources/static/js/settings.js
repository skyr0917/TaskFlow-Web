// Settings Page JS

let selectedTheme = 'aurora';

document.addEventListener('DOMContentLoaded', loadProfile);

async function loadProfile() {
    try {
        const response = await apiFetch('/api/v1/users/me');
        const data = await response.json();
        const user = data.data;

        document.getElementById('settingsName').value = user.name || '';
        document.getElementById('settingsProfileImage').value = user.profileImage || '';

        selectedTheme = user.theme || 'aurora';
        updateThemeSelection();

        document.getElementById('infoEmail').textContent = user.email || '-';
        document.getElementById('infoRole').textContent = user.role || '-';
        document.getElementById('infoTheme').textContent = user.theme || 'aurora';
        document.getElementById('infoCreatedAt').textContent = user.createdAt ? user.createdAt.substring(0, 10) : '-';
    } catch (error) {
        showToast('Failed to load profile', 'error');
    }
}

function selectTheme(theme) {
    selectedTheme = theme;
    updateThemeSelection();
}

function updateThemeSelection() {
    document.querySelectorAll('.theme-option').forEach(btn => {
        btn.classList.toggle('selected', btn.dataset.theme === selectedTheme);
    });
}

async function saveProfile() {
    const name = document.getElementById('settingsName').value.trim();
    const profileImage = document.getElementById('settingsProfileImage').value.trim();

    if (!name) {
        showToast('Name is required', 'error');
        return;
    }

    try {
        const response = await apiFetch('/api/v1/users/me', {
            method: 'PUT',
            body: JSON.stringify({
                name,
                profileImage: profileImage || null,
                theme: selectedTheme
            })
        });
        if (!response.ok) throw new Error('Failed to update');
        showToast('Profile updated', 'success');
        loadProfile();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function changePassword() {
    const currentPassword = document.getElementById('currentPassword').value;
    const newPassword = document.getElementById('newPassword').value;
    const confirmPassword = document.getElementById('confirmPassword').value;

    if (!currentPassword || !newPassword || !confirmPassword) {
        showToast('Please fill in all fields', 'error');
        return;
    }

    if (newPassword.length < 8) {
        showToast('New password must be at least 8 characters', 'error');
        return;
    }

    if (newPassword !== confirmPassword) {
        showToast('Passwords do not match', 'error');
        return;
    }

    try {
        const response = await apiFetch('/api/v1/users/me/password', {
            method: 'PATCH',
            body: JSON.stringify({ currentPassword, newPassword })
        });

        if (!response.ok) {
            const data = await response.json();
            throw new Error(data.message || 'Failed to change password');
        }

        showToast('Password changed successfully', 'success');
        document.getElementById('currentPassword').value = '';
        document.getElementById('newPassword').value = '';
        document.getElementById('confirmPassword').value = '';
    } catch (error) {
        showToast(error.message, 'error');
    }
}
