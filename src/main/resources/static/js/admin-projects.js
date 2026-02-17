// Admin Projects JS

let cachedWorkspaces = [];

document.addEventListener('DOMContentLoaded', loadAllProjects);

async function loadAllProjects() {
    try {
        const wsResponse = await apiFetch('/api/v1/workspaces');
        const wsData = await wsResponse.json();
        cachedWorkspaces = wsData.data || [];

        const tbody = document.getElementById('projectTable');
        tbody.innerHTML = '';

        for (const ws of cachedWorkspaces) {
            const projResponse = await apiFetch('/api/v1/workspaces/' + ws.id + '/projects');
            const projData = await projResponse.json();
            const projects = projData.data || [];

            projects.forEach(p => {
                const typeBadge = getTypeBadge(p.projectType);
                const statusBadge = p.status === 'ACTIVE'
                    ? '<span class="badge badge-success">ACTIVE</span>'
                    : '<span class="badge badge-warning">' + p.status + '</span>';

                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td class="fw-600">${p.name}</td>
                    <td>${typeBadge}</td>
                    <td>${statusBadge}</td>
                    <td class="text-muted">${ws.name}</td>
                    <td class="text-muted text-sm">${formatDate(p.createdAt)}</td>
                    <td>
                        <button class="btn btn-ghost btn-sm" onclick="editProject(${p.id})">Edit</button>
                        <button class="btn btn-ghost btn-sm" style="color: var(--danger);" onclick="deleteProject(${p.id})">Delete</button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        }

        if (tbody.children.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" class="text-muted" style="text-align:center;">No projects found</td></tr>';
        }
    } catch (error) {
        showToast('Failed to load projects', 'error');
    }
}

function getTypeBadge(type) {
    const badges = {
        'GENERAL': '<span class="badge badge-info">GENERAL</span>',
        'TODO': '<span class="badge badge-primary">TODO</span>',
        'SCHEDULE': '<span class="badge badge-success">SCHEDULE</span>',
        'DAILY_REPORT': '<span class="badge badge-warning">DAILY</span>',
        'WEEKLY_REPORT': '<span class="badge badge-warning">WEEKLY</span>',
        'MONTHLY_REPORT': '<span class="badge badge-warning">MONTHLY</span>'
    };
    return badges[type] || '<span class="badge badge-info">' + type + '</span>';
}

function populateWorkspaceSelect() {
    const select = document.getElementById('projectWorkspace');
    select.innerHTML = '<option value="">-- Select --</option>';
    cachedWorkspaces.forEach(ws => {
        const option = document.createElement('option');
        option.value = ws.id;
        option.textContent = ws.name;
        select.appendChild(option);
    });
}

function openAddProjectModal() {
    document.getElementById('projectId').value = '';
    document.getElementById('projectName').value = '';
    document.getElementById('projectDescription').value = '';
    document.getElementById('projectWorkspace').value = '';
    document.getElementById('projectModalTitle').textContent = 'Add Project';
    document.getElementById('workspaceGroup').style.display = 'block';
    populateWorkspaceSelect();
    openModal('projectModal');
}

async function editProject(id) {
    try {
        const response = await apiFetch('/api/v1/projects/' + id);
        const data = await response.json();
        const project = data.data;

        if (!project) {
            showToast('Project not found', 'error');
            return;
        }

        document.getElementById('projectId').value = project.id;
        document.getElementById('projectName').value = project.name || '';
        document.getElementById('projectDescription').value = project.description || '';
        document.getElementById('projectModalTitle').textContent = 'Edit Project';
        document.getElementById('workspaceGroup').style.display = 'none';
        openModal('projectModal');
    } catch (error) {
        showToast('Failed to load project', 'error');
    }
}

async function saveProject() {
    const id = document.getElementById('projectId').value;
    const name = document.getElementById('projectName').value.trim();
    const description = document.getElementById('projectDescription').value.trim();

    if (!name) {
        showToast('Project name is required', 'error');
        return;
    }

    try {
        let url, method;
        if (id) {
            url = '/api/v1/projects/' + id;
            method = 'PUT';
        } else {
            const workspaceId = document.getElementById('projectWorkspace').value;
            if (!workspaceId) {
                showToast('Please select a workspace', 'error');
                return;
            }
            url = '/api/v1/workspaces/' + workspaceId + '/projects';
            method = 'POST';
        }

        const body = { name, description };
        const response = await apiFetch(url, { method, body: JSON.stringify(body) });
        const data = await response.json();

        if (!response.ok) throw new Error(data.message || 'Failed to save');

        showToast(id ? 'Project updated' : 'Project created', 'success');
        closeModal('projectModal');
        loadAllProjects();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function deleteProject(id) {
    if (!confirm('Are you sure you want to delete this project?')) return;

    try {
        const response = await apiFetch('/api/v1/projects/' + id, { method: 'DELETE' });
        if (!response.ok) throw new Error('Failed to delete');
        showToast('Project deleted', 'success');
        loadAllProjects();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

function formatDate(dateStr) {
    if (!dateStr) return '-';
    return dateStr.substring(0, 10);
}
