// ============================================
// TaskFlow - Common JavaScript
// ============================================

// JWT Fetch Helper
async function apiFetch(url, options = {}) {
    const token = localStorage.getItem('accessToken');
    const headers = {
        'Content-Type': 'application/json',
        ...(options.headers || {})
    };

    if (token) {
        headers['Authorization'] = 'Bearer ' + token;
    }

    const response = await fetch(url, { ...options, headers });

    if (response.status === 401) {
        const refreshed = await refreshToken();
        if (refreshed) {
            headers['Authorization'] = 'Bearer ' + localStorage.getItem('accessToken');
            return fetch(url, { ...options, headers });
        } else {
            // Only redirect to login if this was an explicit user action (not a background call).
            // SSR pages are session-authenticated; don't force logout just because JWT expired.
            throw new Error('Authentication required');
        }
    }

    return response;
}

async function refreshToken() {
    const refreshToken = localStorage.getItem('refreshToken');
    if (!refreshToken) return false;

    try {
        const response = await fetch('/api/v1/auth/refresh', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ refreshToken })
        });

        if (response.ok) {
            const data = await response.json();
            localStorage.setItem('accessToken', data.data.accessToken);
            localStorage.setItem('refreshToken', data.data.refreshToken);
            return true;
        }
    } catch (e) {
        console.error('Token refresh failed', e);
    }

    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    return false;
}

function logout() {
    const refreshTokenVal = localStorage.getItem('refreshToken');
    if (refreshTokenVal) {
        apiFetch('/api/v1/auth/logout', {
            method: 'POST',
            body: JSON.stringify({ refreshToken: refreshTokenVal })
        }).catch(() => {});
    }
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    window.location.href = '/auth/login';
}

// Toast Notifications
function showToast(message, type = 'info') {
    let container = document.querySelector('.toast-container');
    if (!container) {
        container = document.createElement('div');
        container.className = 'toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.textContent = message;
    container.appendChild(toast);

    setTimeout(() => {
        toast.style.animation = 'toastOut 0.3s ease forwards';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

// Modal Helpers
function openModal(modalId) {
    document.getElementById(modalId).classList.add('active');
}

function closeModal(modalId) {
    document.getElementById(modalId).classList.remove('active');
}

// ==================== Notification Panel ====================

function toggleNotificationPanel() {
    const panel = document.getElementById('notificationPanel');
    if (!panel) return;
    const isOpen = panel.classList.contains('open');
    if (isOpen) {
        panel.classList.remove('open');
    } else {
        panel.classList.add('open');
        loadNotifications();
    }
}

async function loadNotifications() {
    try {
        const response = await apiFetch('/api/v1/notifications');
        const data = await response.json();
        const notifications = data.data || [];
        const list = document.getElementById('notificationList');
        if (!list) return;

        if (notifications.length === 0) {
            list.innerHTML = '<div class="empty-state" style="padding: 20px;"><div class="empty-text">No notifications</div></div>';
            return;
        }

        list.innerHTML = '';
        notifications.forEach(n => {
            const item = document.createElement('div');
            item.className = 'notification-item' + (n.read ? '' : ' unread');
            item.innerHTML = `
                <div class="notification-item-content">
                    <div class="notification-item-title">${escapeHtml(n.title)}</div>
                    <div class="notification-item-desc">${escapeHtml(n.content || '')}</div>
                    <div class="notification-item-time">${formatTimeAgo(n.createdAt)}</div>
                </div>
                ${!n.read ? '<button class="btn btn-ghost btn-sm notification-mark-btn" onclick="event.stopPropagation(); markAsRead(' + n.id + ', this)">Read</button>' : ''}
            `;
            list.appendChild(item);
        });
    } catch (error) {
        console.error('Failed to load notifications', error);
    }
}

async function markAsRead(id, btn) {
    try {
        await apiFetch('/api/v1/notifications/' + id + '/read', { method: 'PATCH' });
        if (btn) {
            const item = btn.closest('.notification-item');
            if (item) item.classList.remove('unread');
            btn.remove();
        }
        updateNotificationBadge();
    } catch (error) {
        showToast('Failed to mark as read', 'error');
    }
}

async function markAllAsRead() {
    try {
        await apiFetch('/api/v1/notifications/read-all', { method: 'PATCH' });
        updateNotificationBadge();
        loadNotifications();
        showToast('All notifications marked as read', 'success');
    } catch (error) {
        showToast('Failed to mark all as read', 'error');
    }
}

// Close notification panel when clicking outside
document.addEventListener('click', function(e) {
    const panel = document.getElementById('notificationPanel');
    const btn = document.getElementById('notificationBtn');
    if (panel && panel.classList.contains('open')) {
        if (!panel.contains(e.target) && !btn.contains(e.target)) {
            panel.classList.remove('open');
        }
    }
});

// ==================== SSE Notification Connection ====================

let eventSource = null;

function connectSSE() {
    if (eventSource) eventSource.close();

    // SSE uses session-based auth (web filter chain), no JWT needed
    eventSource = new EventSource('/api/v1/notifications/stream');

    eventSource.addEventListener('notification', function(event) {
        const notification = JSON.parse(event.data);
        showToast(notification.title, 'info');
        updateNotificationBadge();
        // Refresh notification panel if open
        const panel = document.getElementById('notificationPanel');
        if (panel && panel.classList.contains('open')) {
            loadNotifications();
        }
    });

    eventSource.addEventListener('connect', function(event) {
        console.log('SSE connected');
    });

    eventSource.onerror = function() {
        console.log('SSE connection error, reconnecting...');
        if (eventSource) eventSource.close();
        eventSource = null;
        setTimeout(connectSSE, 5000);
    };
}

function updateNotificationBadge() {
    apiFetch('/api/v1/notifications/unread-count')
        .then(r => r.json())
        .then(data => {
            const badge = document.getElementById('notificationCount');
            if (badge) {
                const count = data.data || 0;
                badge.textContent = count;
                badge.style.display = count > 0 ? 'flex' : 'none';
            }
        })
        .catch(() => {});
}

// Load Favorites in sidebar
function loadSidebarFavorites() {
    apiFetch('/api/v1/favorites')
        .then(r => r.json())
        .then(data => {
            const list = document.getElementById('favoritesList');
            if (!list || !data.data) return;
            list.innerHTML = '';
            data.data.forEach(fav => {
                const li = document.createElement('li');
                li.innerHTML = `<a href="/projects/${fav.projectId}">
                    <span class="nav-icon" style="color: var(--warning);">&#x2605;</span>
                    ${escapeHtml(fav.projectName)}
                </a>`;
                list.appendChild(li);
            });
        })
        .catch(() => {});
}

// ==================== Utility Functions ====================

function escapeHtml(text) {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function formatTimeAgo(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    const now = new Date();
    const diffMs = now - date;
    const diffMin = Math.floor(diffMs / 60000);
    if (diffMin < 1) return 'Just now';
    if (diffMin < 60) return diffMin + 'm ago';
    const diffHr = Math.floor(diffMin / 60);
    if (diffHr < 24) return diffHr + 'h ago';
    const diffDay = Math.floor(diffHr / 24);
    if (diffDay < 7) return diffDay + 'd ago';
    return dateStr.substring(0, 10);
}

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    if (localStorage.getItem('accessToken')) {
        updateNotificationBadge();
        loadSidebarFavorites();
        connectSSE();
    }
});
