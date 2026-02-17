// Admin Users JS

document.addEventListener('DOMContentLoaded', loadUsers);

async function loadUsers() {
    try {
        const response = await apiFetch('/api/v1/admin/users');
        const data = await response.json();
        const users = data.data || [];
        const tbody = document.getElementById('userTable');
        tbody.innerHTML = '';

        users.forEach(user => {
            const statusBadge = user.status === 'ACTIVE'
                ? '<span class="badge badge-success">ACTIVE</span>'
                : '<span class="badge badge-danger">INACTIVE</span>';
            const roleBadge = user.role === 'ADMIN'
                ? '<span class="badge badge-primary">ADMIN</span>'
                : '<span class="badge badge-info">USER</span>';

            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td class="fw-600">${user.name}</td>
                <td>${user.email}</td>
                <td>${user.departmentName || '-'}</td>
                <td>${roleBadge}</td>
                <td>${statusBadge}</td>
                <td class="text-muted text-sm">${formatDate(user.createdAt)}</td>
                <td>
                    <button class="btn btn-ghost btn-sm" onclick="editUser(${user.id})">Edit</button>
                    <button class="btn btn-ghost btn-sm" onclick="viewUserProjects(${user.id})">Projects</button>
                    <button class="btn btn-ghost btn-sm" style="color: var(--danger);" onclick="deactivateUser(${user.id})">Deactivate</button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    } catch (error) {
        showToast('Failed to load users', 'error');
    }
}

function openAddUserModal() {
    document.getElementById('userId').value = '';
    document.getElementById('userName').value = '';
    document.getElementById('userEmail').value = '';
    document.getElementById('userPassword').value = '';
    document.getElementById('userPassword').placeholder = 'Min 8 characters';
    document.getElementById('userDepartment').value = '';
    document.getElementById('userRole').value = 'USER';
    document.getElementById('userModalTitle').textContent = 'Add User';
    document.getElementById('passwordGroup').style.display = 'block';
    openModal('userModal');
}

async function saveUser() {
    const id = document.getElementById('userId').value;
    const name = document.getElementById('userName').value.trim();
    const email = document.getElementById('userEmail').value.trim();
    const password = document.getElementById('userPassword').value;
    const departmentId = document.getElementById('userDepartment').value || null;
    const role = document.getElementById('userRole').value;

    if (!name || !email) {
        showToast('Please fill in required fields', 'error');
        return;
    }

    if (!id && (!password || password.length < 8)) {
        showToast('Password must be at least 8 characters', 'error');
        return;
    }

    const body = { name, email, password, departmentId: departmentId ? parseInt(departmentId) : null, role };
    const url = id ? '/api/v1/admin/users/' + id : '/api/v1/admin/users';
    const method = id ? 'PUT' : 'POST';

    try {
        const response = await apiFetch(url, { method, body: JSON.stringify(body) });
        const data = await response.json();

        if (!response.ok) throw new Error(data.message || 'Failed to save');

        showToast(id ? 'User updated' : 'User created', 'success');
        closeModal('userModal');
        loadUsers();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function editUser(id) {
    try {
        const response = await apiFetch('/api/v1/admin/users');
        const data = await response.json();
        const user = (data.data || []).find(u => u.id === id);
        if (!user) {
            showToast('User not found', 'error');
            return;
        }

        document.getElementById('userId').value = user.id;
        document.getElementById('userName').value = user.name;
        document.getElementById('userEmail').value = user.email;
        document.getElementById('userPassword').value = '';
        document.getElementById('userRole').value = user.role;
        document.getElementById('userModalTitle').textContent = 'Edit User';

        // Password is optional when editing
        document.getElementById('passwordGroup').style.display = 'block';
        document.getElementById('userPassword').placeholder = 'Leave empty to keep current';

        // Match department by name
        const deptSelect = document.getElementById('userDepartment');
        deptSelect.value = '';
        if (user.departmentName) {
            for (let i = 0; i < deptSelect.options.length; i++) {
                if (deptSelect.options[i].text === user.departmentName) {
                    deptSelect.value = deptSelect.options[i].value;
                    break;
                }
            }
        }

        openModal('userModal');
    } catch (error) {
        showToast('Failed to load user', 'error');
    }
}

async function deactivateUser(id) {
    if (!confirm('Are you sure you want to deactivate this user?')) return;

    try {
        const response = await apiFetch('/api/v1/admin/users/' + id, { method: 'DELETE' });
        if (!response.ok) throw new Error('Failed to deactivate');
        showToast('User deactivated', 'success');
        loadUsers();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function viewUserProjects(userId) {
    try {
        const response = await apiFetch('/api/v1/admin/users/' + userId + '/projects');
        const data = await response.json();
        const projects = data.data || [];
        const tbody = document.getElementById('userProjectsTable');
        tbody.innerHTML = '';

        if (projects.length === 0) {
            tbody.innerHTML = '<tr><td colspan="3" class="text-muted" style="text-align:center;">No projects</td></tr>';
        } else {
            projects.forEach(p => {
                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td class="fw-600">${p.name}</td>
                    <td><span class="badge badge-info">${p.projectType}</span></td>
                    <td><span class="badge badge-success">${p.status}</span></td>
                `;
                tbody.appendChild(tr);
            });
        }

        openModal('projectsModal');
    } catch (error) {
        showToast('Failed to load projects', 'error');
    }
}

function formatDate(dateStr) {
    if (!dateStr) return '-';
    return dateStr.substring(0, 10);
}
