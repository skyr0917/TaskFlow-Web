// Sidebar JS - Favorites drag & drop reorder

document.addEventListener('DOMContentLoaded', function() {
    const favoritesList = document.getElementById('favoritesList');
    if (!favoritesList) return;

    let draggedItem = null;

    favoritesList.addEventListener('dragstart', function(e) {
        if (e.target.tagName === 'LI') {
            draggedItem = e.target;
            e.target.style.opacity = '0.5';
        }
    });

    favoritesList.addEventListener('dragend', function(e) {
        if (e.target.tagName === 'LI') {
            e.target.style.opacity = '1';
            draggedItem = null;
        }
    });

    favoritesList.addEventListener('dragover', function(e) {
        e.preventDefault();
        const target = e.target.closest('li');
        if (target && target !== draggedItem) {
            const rect = target.getBoundingClientRect();
            const mid = rect.top + rect.height / 2;
            if (e.clientY < mid) {
                favoritesList.insertBefore(draggedItem, target);
            } else {
                favoritesList.insertBefore(draggedItem, target.nextSibling);
            }
        }
    });

    favoritesList.addEventListener('drop', function(e) {
        e.preventDefault();
        saveFavoritesOrder();
    });
});

function saveFavoritesOrder() {
    const items = document.querySelectorAll('#favoritesList li a');
    const projectIds = [];
    items.forEach(a => {
        const href = a.getAttribute('href');
        const match = href.match(/\/projects\/(\d+)/);
        if (match) projectIds.push(parseInt(match[1]));
    });

    if (projectIds.length > 0) {
        apiFetch('/api/v1/favorites/reorder', {
            method: 'PUT',
            body: JSON.stringify({ projectIds })
        }).catch(() => {});
    }
}
