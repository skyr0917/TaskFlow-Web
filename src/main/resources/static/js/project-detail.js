// Project Detail JS

document.addEventListener('DOMContentLoaded', function() {
    if (PROJECT_TYPE === 'TODO') {
        loadTodos();
    } else if (PROJECT_TYPE === 'SCHEDULE') {
        loadSchedules();
    } else if (PROJECT_TYPE === 'GENERAL' || PROJECT_TYPE.includes('REPORT')) {
        loadProjectMembers();
    }
});

// ==================== TODO ====================

async function loadTodos() {
    try {
        const response = await apiFetch('/api/v1/todos?projectId=' + PROJECT_ID);
        const data = await response.json();
        const todos = data.data || [];

        ['COMPLETED', 'IN_PROGRESS', 'WAITING', 'ON_HOLD'].forEach(status => {
            document.getElementById('column-' + status).innerHTML = '';
        });

        const counts = { COMPLETED: 0, IN_PROGRESS: 0, WAITING: 0, ON_HOLD: 0 };

        todos.forEach(todo => {
            const column = document.getElementById('column-' + todo.status);
            if (column) {
                const card = createTodoCard(todo);
                column.appendChild(card);
                counts[todo.status]++;
            }
        });

        Object.keys(counts).forEach(status => {
            const el = document.getElementById('count-' + status);
            if (el) el.textContent = counts[status];
        });
    } catch (error) {
        showToast('Failed to load TODOs', 'error');
    }
}

function createTodoCard(todo) {
    const card = document.createElement('div');
    card.className = 'kanban-card';
    card.draggable = true;
    card.dataset.todoId = todo.id;
    card.innerHTML = `
        <div class="kanban-card-title">${escapeHtml(todo.title)}</div>
        <div class="kanban-card-desc">${escapeHtml(todo.description || '')}</div>
        <div class="flex justify-between items-center mt-8">
            <span class="text-xs text-muted">${formatDate(todo.createdAt)}</span>
            <div class="flex gap-8">
                <button class="btn btn-ghost btn-sm" style="padding: 2px 6px; font-size: 11px;"
                        onclick="event.stopPropagation(); editTodo(${todo.id})">&#x270E;</button>
                <button class="btn btn-ghost btn-sm" style="color: var(--danger); padding: 2px 6px; font-size: 11px;"
                        onclick="event.stopPropagation(); deleteTodo(${todo.id})">&#x2716;</button>
            </div>
        </div>
    `;

    card.addEventListener('dragstart', function(e) {
        e.dataTransfer.setData('text/plain', todo.id);
        card.classList.add('dragging');
    });
    card.addEventListener('dragend', function() {
        card.classList.remove('dragging');
    });

    return card;
}

function openAddTodoModal() {
    document.getElementById('todoId').value = '';
    document.getElementById('todoTitle').value = '';
    document.getElementById('todoDesc').value = '';
    document.getElementById('todoModalTitle').textContent = 'Add TODO';
    openModal('todoModal');
}

async function editTodo(id) {
    try {
        const response = await apiFetch('/api/v1/todos?projectId=' + PROJECT_ID);
        const data = await response.json();
        const todo = (data.data || []).find(t => t.id === id);
        if (!todo) {
            showToast('TODO not found', 'error');
            return;
        }
        document.getElementById('todoId').value = todo.id;
        document.getElementById('todoTitle').value = todo.title;
        document.getElementById('todoDesc').value = todo.description || '';
        document.getElementById('todoModalTitle').textContent = 'Edit TODO';
        openModal('todoModal');
    } catch (error) {
        showToast('Failed to load TODO', 'error');
    }
}

async function saveTodo() {
    const id = document.getElementById('todoId').value;
    const title = document.getElementById('todoTitle').value.trim();
    const description = document.getElementById('todoDesc').value.trim();

    if (!title) {
        showToast('Please enter a title', 'error');
        return;
    }

    try {
        let response;
        if (id) {
            response = await apiFetch('/api/v1/todos/' + id, {
                method: 'PUT',
                body: JSON.stringify({ title, description })
            });
        } else {
            response = await apiFetch('/api/v1/todos', {
                method: 'POST',
                body: JSON.stringify({ projectId: PROJECT_ID, title, description })
            });
        }
        if (!response.ok) throw new Error('Failed to save');
        showToast(id ? 'TODO updated' : 'TODO added', 'success');
        closeModal('todoModal');
        loadTodos();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function deleteTodo(id) {
    if (!confirm('Delete this TODO?')) return;
    try {
        await apiFetch('/api/v1/todos/' + id, { method: 'DELETE' });
        showToast('TODO deleted', 'success');
        loadTodos();
    } catch (error) {
        showToast('Failed to delete', 'error');
    }
}

function dropTodo(event, newStatus) {
    event.preventDefault();
    const todoId = event.dataTransfer.getData('text/plain');
    if (!todoId) return;

    apiFetch('/api/v1/todos/' + todoId + '/status', {
        method: 'PATCH',
        body: JSON.stringify({ status: newStatus })
    }).then(r => {
        if (r.ok) {
            loadTodos();
        } else {
            showToast('Failed to update status', 'error');
        }
    }).catch(() => showToast('Failed to update status', 'error'));
}

// ==================== SCHEDULE ====================

async function loadSchedules() {
    const listEl = document.getElementById('scheduleList');
    if (!listEl) return;

    try {
        const response = await apiFetch('/api/v1/schedules');
        const data = await response.json();
        const schedules = (data.data || []).filter(s => s.projectId === PROJECT_ID);

        if (schedules.length === 0) {
            listEl.innerHTML = '<div class="empty-state"><div class="empty-text">No schedules yet</div></div>';
            return;
        }

        listEl.innerHTML = '';
        schedules.forEach(s => {
            const startTime = s.startTime ? formatDateTime(s.startTime) : '';
            const div = document.createElement('div');
            div.className = 'schedule-item';
            div.dataset.id = s.id;
            div.innerHTML = `
                <div class="schedule-time">${startTime}</div>
                <div class="schedule-info">
                    <div class="schedule-title">${escapeHtml(s.title)}</div>
                    <div class="schedule-desc">${escapeHtml(s.description || '')}</div>
                </div>
                <div class="flex gap-8">
                    <button class="btn btn-ghost btn-sm" onclick="editSchedule(${s.id})">Edit</button>
                    <button class="btn btn-ghost btn-sm" style="color: var(--danger);" onclick="deleteSchedule(${s.id})">Delete</button>
                </div>
            `;
            listEl.appendChild(div);
        });
    } catch (error) {
        showToast('Failed to load schedules', 'error');
    }
}

function openAddScheduleModal() {
    document.getElementById('scheduleId').value = '';
    document.getElementById('schedTitle').value = '';
    document.getElementById('schedDesc').value = '';
    document.getElementById('schedStart').value = '';
    document.getElementById('schedEnd').value = '';
    document.getElementById('schedAllDay').checked = false;
    document.getElementById('schedNotify').value = '';
    document.getElementById('scheduleModalTitle').textContent = 'Add Schedule';
    openModal('scheduleModal');
}

async function editSchedule(id) {
    try {
        const response = await apiFetch('/api/v1/schedules/' + id);
        const data = await response.json();
        const schedule = data.data;
        if (!schedule) {
            showToast('Schedule not found', 'error');
            return;
        }

        document.getElementById('scheduleId').value = schedule.id;
        document.getElementById('schedTitle').value = schedule.title;
        document.getElementById('schedDesc').value = schedule.description || '';
        document.getElementById('schedStart').value = schedule.startTime ? schedule.startTime.substring(0, 16) : '';
        document.getElementById('schedEnd').value = schedule.endTime ? schedule.endTime.substring(0, 16) : '';
        document.getElementById('schedAllDay').checked = schedule.allDay || false;
        document.getElementById('schedNotify').value = schedule.notifyBefore || '';
        document.getElementById('scheduleModalTitle').textContent = 'Edit Schedule';
        openModal('scheduleModal');
    } catch (error) {
        showToast('Failed to load schedule', 'error');
    }
}

async function saveSchedule() {
    const id = document.getElementById('scheduleId').value;
    const title = document.getElementById('schedTitle').value.trim();
    const description = document.getElementById('schedDesc').value.trim();
    const startTime = document.getElementById('schedStart').value;
    const endTime = document.getElementById('schedEnd').value;
    const allDay = document.getElementById('schedAllDay').checked;
    const notifyBefore = document.getElementById('schedNotify').value || null;

    if (!title || !startTime || !endTime) {
        showToast('Please fill in required fields', 'error');
        return;
    }

    const body = {
        projectId: PROJECT_ID,
        title,
        description,
        startTime,
        endTime,
        allDay,
        notifyBefore: notifyBefore ? parseInt(notifyBefore) : null
    };

    try {
        let response;
        if (id) {
            response = await apiFetch('/api/v1/schedules/' + id, {
                method: 'PUT',
                body: JSON.stringify(body)
            });
        } else {
            response = await apiFetch('/api/v1/schedules', {
                method: 'POST',
                body: JSON.stringify(body)
            });
        }
        if (!response.ok) {
            const data = await response.json();
            throw new Error(data.message || 'Failed to save');
        }
        showToast(id ? 'Schedule updated' : 'Schedule added', 'success');
        closeModal('scheduleModal');
        loadSchedules();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function deleteSchedule(id) {
    if (!confirm('Delete this schedule?')) return;
    try {
        await apiFetch('/api/v1/schedules/' + id, { method: 'DELETE' });
        showToast('Schedule deleted', 'success');
        loadSchedules();
    } catch (error) {
        showToast('Failed to delete', 'error');
    }
}

// ==================== PROJECT SETTINGS ====================

function openProjectSettings() {
    document.getElementById('projName').value = PROJECT_NAME || '';
    document.getElementById('projDesc').value = PROJECT_DESC || '';
    openModal('projectSettingsModal');
}

async function saveProjectSettings() {
    const name = document.getElementById('projName').value.trim();
    const description = document.getElementById('projDesc').value.trim();

    if (!name) {
        showToast('Project name is required', 'error');
        return;
    }

    try {
        const response = await apiFetch('/api/v1/projects/' + PROJECT_ID, {
            method: 'PUT',
            body: JSON.stringify({ name, description })
        });
        if (!response.ok) throw new Error('Failed to update');
        showToast('Project updated', 'success');
        closeModal('projectSettingsModal');
        location.reload();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function deleteProject() {
    if (!confirm('Are you sure you want to delete this project? This action cannot be undone.')) return;
    try {
        const response = await apiFetch('/api/v1/projects/' + PROJECT_ID, { method: 'DELETE' });
        if (!response.ok) throw new Error('Failed to delete');
        showToast('Project deleted', 'success');
        window.location.href = '/dashboard';
    } catch (error) {
        showToast(error.message, 'error');
    }
}

// ==================== PROJECT MEMBERS (GENERAL/REPORT) ====================

async function loadProjectMembers() {
    const listEl = document.getElementById('projectMembersList');
    if (!listEl) return;

    try {
        const response = await apiFetch('/api/v1/projects/' + PROJECT_ID + '/members');
        const data = await response.json();
        const members = data.data || [];

        if (members.length === 0) {
            listEl.innerHTML = '<div class="empty-state"><div class="empty-text">No members</div></div>';
            return;
        }

        listEl.innerHTML = '';
        members.forEach(m => {
            const row = document.createElement('div');
            row.className = 'flex items-center gap-12';
            row.style.cssText = 'padding: 10px 0; border-bottom: 1px solid var(--glass-border-light);';
            row.innerHTML = `
                <div class="user-avatar" style="width:32px;height:32px;border-radius:50%;background:var(--sidebar-logo-gradient);display:flex;align-items:center;justify-content:center;font-weight:600;font-size:12px;color:#fff;flex-shrink:0;">
                    ${escapeHtml((m.userName || m.name || '?').substring(0, 1))}
                </div>
                <div style="flex:1;">
                    <div style="font-size:13px;font-weight:600;color:var(--text-primary);">${escapeHtml(m.userName || m.name || 'Unknown')}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${escapeHtml(m.userEmail || m.email || '')}</div>
                </div>
                <span class="badge badge-info">${escapeHtml(m.role || 'MEMBER')}</span>
            `;
            listEl.appendChild(row);
        });
    } catch (error) {
        if (listEl) listEl.innerHTML = '<div class="empty-state"><div class="empty-text">Failed to load members</div></div>';
    }
}

// ==================== FAVORITE ====================

async function toggleProjectFavorite(btn) {
    const projectId = btn.dataset.projectId;
    const isActive = btn.classList.contains('active');

    try {
        if (isActive) {
            await apiFetch('/api/v1/favorites/' + projectId, { method: 'DELETE' });
            btn.classList.remove('active');
            btn.innerHTML = '<span>&#x2606;</span>';
            showToast('Removed from favorites', 'info');
        } else {
            await apiFetch('/api/v1/favorites', {
                method: 'POST',
                body: JSON.stringify({ projectId: parseInt(projectId) })
            });
            btn.classList.add('active');
            btn.innerHTML = '<span>&#x2605;</span>';
            showToast('Added to favorites', 'success');
        }
        loadSidebarFavorites();
    } catch (error) {
        showToast('Failed to update favorite', 'error');
    }
}

// ==================== UTILS ====================

function formatDate(dateStr) {
    if (!dateStr) return '';
    return dateStr.substring(0, 10);
}

function formatDateTime(dateStr) {
    if (!dateStr) return '';
    return dateStr.substring(5, 16).replace('T', ' ');
}
