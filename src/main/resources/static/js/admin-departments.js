// Admin Departments JS

function selectColor(el) {
    document.querySelectorAll('.color-option').forEach(o => o.classList.remove('selected'));
    el.classList.add('selected');
    document.getElementById('deptColor').value = el.dataset.color;
}

function editDepartment(id) {
    apiFetch('/api/v1/admin/departments/' + id)
        .then(r => r.json())
        .then(data => {
            const dept = data.data;
            document.getElementById('deptId').value = dept.id;
            document.getElementById('deptName').value = dept.name;
            document.getElementById('deptColor').value = dept.color || '#a78bfa';
            document.getElementById('deptModalTitle').textContent = 'Edit Department';

            document.querySelectorAll('.color-option').forEach(o => {
                o.classList.toggle('selected', o.dataset.color === dept.color);
            });

            openModal('deptModal');
        })
        .catch(() => showToast('Failed to load department', 'error'));
}

async function saveDepartment() {
    const id = document.getElementById('deptId').value;
    const name = document.getElementById('deptName').value.trim();
    const color = document.getElementById('deptColor').value;

    if (!name) {
        showToast('Please enter a department name', 'error');
        return;
    }

    const body = JSON.stringify({ name, color });
    const url = id ? '/api/v1/admin/departments/' + id : '/api/v1/admin/departments';
    const method = id ? 'PUT' : 'POST';

    try {
        const response = await apiFetch(url, { method, body });
        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || 'Failed to save');
        }

        showToast(id ? 'Department updated' : 'Department created', 'success');
        closeModal('deptModal');
        location.reload();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function deleteDepartment(id) {
    if (!confirm('Are you sure you want to delete this department?')) return;

    try {
        const response = await apiFetch('/api/v1/admin/departments/' + id, { method: 'DELETE' });
        if (!response.ok) throw new Error('Failed to delete');
        showToast('Department deleted', 'success');
        location.reload();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

// Reset modal when opening for new department
const origOpenModal = openModal;
openModal = function(modalId) {
    if (modalId === 'deptModal') {
        document.getElementById('deptId').value = '';
        document.getElementById('deptName').value = '';
        document.getElementById('deptColor').value = '#a78bfa';
        document.getElementById('deptModalTitle').textContent = 'Add Department';
        document.querySelectorAll('.color-option').forEach((o, i) => {
            o.classList.toggle('selected', i === 0);
        });
    }
    origOpenModal(modalId);
};
