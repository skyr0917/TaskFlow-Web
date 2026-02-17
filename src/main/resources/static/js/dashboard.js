// Dashboard JS

async function toggleFavorite(btn) {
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
